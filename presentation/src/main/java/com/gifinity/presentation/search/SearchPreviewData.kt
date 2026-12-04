package com.gifinity.presentation.search

import com.gifinity.domain.model.Gif

internal fun previewSearchGifs(): List<Gif> = listOf(
    Gif(id = "preview_1", title = "Preview one", previewUrl = "", originalUrl = "", width = 200, height = 200, username = "giphy"),
    Gif(id = "preview_2", title = "Preview two", previewUrl = "", originalUrl = "", width = 200, height = 150, username = "cats"),
    Gif(id = "preview_3", title = "Preview three", previewUrl = "", originalUrl = "", width = 200, height = 250),
)
