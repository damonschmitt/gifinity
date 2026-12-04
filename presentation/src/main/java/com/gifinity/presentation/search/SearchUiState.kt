package com.gifinity.presentation.search

import com.gifinity.domain.model.Gif
import com.gifinity.domain.model.GifError

data class SearchUiState(
    val query: String = "",
    val gifs: List<Gif> = emptyList(),
    val nextOffset: Int = 0,
    val isInitialLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val error: GifError? = null,
    val isOnline: Boolean = true,
)
