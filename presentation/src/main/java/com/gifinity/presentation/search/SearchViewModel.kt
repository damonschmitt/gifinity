package com.gifinity.presentation.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gifinity.domain.model.Gif
import com.gifinity.domain.model.GifError
import com.gifinity.domain.usecase.SearchGifsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

@OptIn(FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchGifs: SearchGifsUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private val query = MutableStateFlow("")

    private val loadMoreMutex = Mutex()

    init {
        viewModelScope.launch {
            query
                .debounce(DEBOUNCE_MILLIS)
                .map { it.trim() }
                .distinctUntilChanged()
                .collectLatest { search(it) }
        }
    }

    fun onQueryChange(newQuery: String) {
        _uiState.update { it.copy(query = newQuery) }
        query.value = newQuery
    }

    fun loadMore() {
        val state = _uiState.value
        if (!state.hasMore || state.isLoadingMore || state.isInitialLoading) return
        val queryText = state.query.trim()
        if (queryText.isEmpty() || state.gifs.isEmpty()) return

        val offsetAtRequest = state.nextOffset
        val activeQuery = queryText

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
                                gifs = uniqueGifs(mergeGifs(it.gifs, page.gifs)),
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

    private suspend fun search(query: String) {
        if (query.isEmpty()) {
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

        searchGifs(query)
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

    private fun mergeGifs(existing: List<Gif>, newPage: List<Gif>): List<Gif> =
        existing + newPage

    private fun uniqueGifs(gifs: List<Gif>): List<Gif> =
        gifs.distinctBy { it.id }

    private companion object {
        const val DEBOUNCE_MILLIS = 400L
    }
}
