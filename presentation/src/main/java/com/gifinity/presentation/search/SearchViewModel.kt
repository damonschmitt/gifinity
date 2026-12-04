package com.gifinity.presentation.search

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import javax.inject.Inject

@OptIn(FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchGifs: SearchGifsUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private val query = MutableStateFlow("")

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

    private suspend fun search(query: String) {
        if (query.isEmpty()) {
            _uiState.update { it.copy(isLoading = false, gifs = emptyList(), error = null) }
            return
        }

        Log.d(TAG, "Searching '$query'")
        _uiState.update { it.copy(isLoading = true, error = null) }

        searchGifs(query)
            .onSuccess { page ->
                Log.d(
                    TAG,
                    "'$query' -> ${page.gifs.size} of ${page.totalCount}, " +
                        "hasMore=${page.hasMore}, first=${page.gifs.firstOrNull()?.previewUrl}",
                )
                _uiState.update { it.copy(isLoading = false, gifs = page.gifs) }
            }
            .onFailure { throwable ->
                val error = throwable as? GifError ?: GifError.Unknown(throwable)
                Log.w(TAG, "'$query' failed: ${error::class.simpleName}", throwable)
                _uiState.update { it.copy(isLoading = false, gifs = emptyList(), error = error) }
            }
    }

    private companion object {
        const val TAG = "GifSearch"
        const val DEBOUNCE_MILLIS = 400L
    }
}
