package com.gifinity.presentation.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gifinity.domain.model.Gif
import com.gifinity.domain.model.GifError
import com.gifinity.domain.repository.NetworkMonitor
import com.gifinity.domain.usecase.SearchGifsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.milliseconds
import javax.inject.Inject

private val SearchDebounce = 400.milliseconds

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchGifs: SearchGifsUseCase,
    private val networkMonitor: NetworkMonitor,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState = _uiState.asStateFlow()

    private val query = MutableStateFlow("")

    private val loadMoreMutex = Mutex()

    init {
        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                _uiState.update { state -> applyConnectivityChange(state, online) }
            }
        }
        viewModelScope.launch {
            query
                .debounce(SearchDebounce)
                .map(String::trim)
                .distinctUntilChanged()
                .collectLatest(::search)
        }
    }

    fun onQueryChange(newQuery: String) {
        _uiState.update { it.copy(query = newQuery) }
        query.value = newQuery
    }

    fun clearLoadMoreError() {
        _uiState.update { state ->
            if (state.error == null || state.gifs.isEmpty()) state else state.copy(error = null)
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (!state.hasMore || state.isLoadingMore || state.isInitialLoading) return
        val offsetAtRequest = state.nextOffset
        val activeQuery = state.query.trim()
        if (activeQuery.isEmpty() || state.gifs.isEmpty()) return
        if (!networkMonitor.isOnline.value) {
            _uiState.update { it.copy(isLoadingMore = false, error = GifError.NoInternet()) }
            return
        }

        _uiState.update { it.copy(isLoadingMore = true, error = null) }

        viewModelScope.launch {
            loadMoreMutex.withLock {
                val current = _uiState.value
                if (
                    current.query.trim() != activeQuery ||
                    current.nextOffset != offsetAtRequest ||
                    !current.hasMore ||
                    current.isInitialLoading
                ) {
                    if (current.isLoadingMore) {
                        _uiState.update { it.copy(isLoadingMore = false) }
                    }
                    return@withLock
                }

                searchGifs(activeQuery, offset = offsetAtRequest)
                    .onSuccess { page ->
                        _uiState.update {
                            it.copy(
                                isLoadingMore = false,
                                gifs = uniqueGifs(it.gifs + page.gifs),
                                nextOffset = page.nextOffset,
                                hasMore = page.hasMore,
                                error = null,
                            )
                        }
                    }
                    .onFailure { throwable ->
                        val error = throwable as? GifError ?: GifError.Unknown(throwable)
                        _uiState.update { it.copy(isLoadingMore = false, error = error) }
                    }
            }
        }
    }

    private suspend fun search(searchQuery: String) {
        if (searchQuery.isEmpty()) {
            _uiState.update {
                it.copy(
                    isInitialLoading = false,
                    isLoadingMore = false,
                    gifs = emptyList(),
                    nextOffset = 0,
                    hasMore = false,
                    error = null,
                )
            }
            return
        }

        if (!networkMonitor.isOnline.value) {
            _uiState.update {
                it.copy(
                    isInitialLoading = false,
                    isLoadingMore = false,
                    gifs = emptyList(),
                    nextOffset = 0,
                    hasMore = false,
                    error = GifError.NoInternet(),
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isInitialLoading = true,
                isLoadingMore = false,
                gifs = emptyList(),
                nextOffset = 0,
                hasMore = false,
                error = null,
            )
        }

        searchGifs(searchQuery)
            .onSuccess { page ->
                _uiState.update {
                    it.copy(
                        isInitialLoading = false,
                        gifs = uniqueGifs(page.gifs),
                        nextOffset = page.nextOffset,
                        hasMore = page.hasMore,
                        error = null,
                    )
                }
            }
            .onFailure { throwable ->
                val error = throwable as? GifError ?: GifError.Unknown(throwable)
                _uiState.update {
                    it.copy(
                        isInitialLoading = false,
                        gifs = emptyList(),
                        nextOffset = 0,
                        hasMore = false,
                        error = error,
                    )
                }
            }
    }

    private fun uniqueGifs(gifs: List<Gif>) = gifs.distinctBy { it.id }

    private fun applyConnectivityChange(state: SearchUiState, online: Boolean): SearchUiState {
        var next = state.copy(isOnline = online)
        if (!online) {
            next = next.copy(isInitialLoading = false, isLoadingMore = false)
            if (next.gifs.isEmpty() && next.query.trim().isNotEmpty()) {
                next = next.copy(error = GifError.NoInternet())
            }
        } else if (next.error is GifError.NoInternet) {
            next = next.copy(error = null)
        }
        return next
    }
}