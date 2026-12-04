package com.gifinity.presentation.search

import com.gifinity.domain.model.Gif
import com.gifinity.domain.usecase.SearchGifsUseCase
import io.mockk.mockk

internal fun testGif(id: String) = Gif(
    id = id,
    title = "title",
    previewUrl = "https://preview/$id",
    originalUrl = "https://original/$id",
    width = 200,
    height = 200,
)

internal fun mockSearchGifsUseCase(): SearchGifsUseCase = mockk(relaxed = true)