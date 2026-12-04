package com.gifinity.data.remote.dto

import com.gifinity.domain.model.Gif

fun GifDto.toDomainOrNull(): Gif? {
    if (id.isBlank()) return null
    val preview = images.fixedWidth ?: images.original ?: return null
    val previewUrl = preview.url ?: return null
    val author = username?.trim()?.takeIf { it.isNotEmpty() }
    return Gif(
        id = id,
        title = title,
        previewUrl = previewUrl,
        originalUrl = images.original?.url ?: previewUrl,
        width = preview.width?.toIntOrNull() ?: 0,
        height = preview.height?.toIntOrNull() ?: 0,
        username = author,
    )
}
