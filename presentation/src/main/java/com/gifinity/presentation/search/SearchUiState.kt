package com.gifinity.presentation.search

import com.gifinity.domain.model.Gif
import com.gifinity.domain.model.GifError

data class SearchUiState(
    val query: String = "",
    val isLoading: Boolean = false,
    val gifs: List<Gif> = emptyList(),
    val error: GifError? = null,
)
