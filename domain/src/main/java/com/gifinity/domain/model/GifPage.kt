package com.gifinity.domain.model

data class GifPage(
    val gifs: List<Gif>,
    val offset: Int,
    val totalCount: Int,
) {
    val nextOffset: Int get() = offset + gifs.size
    val hasMore: Boolean get() = gifs.isNotEmpty() && nextOffset < totalCount

    companion object {
        val EMPTY = GifPage(gifs = emptyList(), offset = 0, totalCount = 0)
    }
}
