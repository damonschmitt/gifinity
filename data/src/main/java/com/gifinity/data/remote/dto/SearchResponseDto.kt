package com.gifinity.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SearchResponseDto(
    @SerialName("data") val data: List<GifDto> = emptyList(),
    @SerialName("pagination") val pagination: PaginationDto = PaginationDto(),
)

@Serializable
data class PaginationDto(
    @SerialName("total_count") val totalCount: Int = 0,
    @SerialName("count") val count: Int = 0,
    @SerialName("offset") val offset: Int = 0,
)

@Serializable
data class GifDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String = "",
    @SerialName("username") val username: String? = null,
    @SerialName("images") val images: ImagesDto = ImagesDto(),
)

@Serializable
data class ImagesDto(
    @SerialName("fixed_width") val fixedWidth: ImageDto? = null,
    @SerialName("original") val original: ImageDto? = null,
)

@Serializable
data class ImageDto(
    @SerialName("url") val url: String? = null,
    @SerialName("width") val width: String? = null,
    @SerialName("height") val height: String? = null,
)
