package com.gifinity.data.repository

import com.gifinity.data.remote.dto.GifDto
import com.gifinity.data.remote.dto.ImageDto
import com.gifinity.data.remote.dto.ImagesDto
import com.gifinity.data.remote.dto.PaginationDto
import com.gifinity.data.remote.dto.SearchResponseDto

object GiphyFixtures {

    fun gifDto(
        id: String,
        previewUrl: String = "https://media.giphy.com/preview/$id.gif",
        originalUrl: String = "https://media.giphy.com/original/$id.gif",
    ) = GifDto(
        id = id,
        title = "Gif $id",
        images = ImagesDto(
            fixedWidth = ImageDto(url = previewUrl, width = "200", height = "200"),
            original = ImageDto(url = originalUrl, width = "400", height = "400"),
        ),
    )

    fun searchResponse(
        validIds: List<String>,
        includeBrokenEntry: Boolean = true,
        offset: Int = 0,
        totalCount: Int = 100,
    ): SearchResponseDto {
        val valid = validIds.map { gifDto(it) }
        val broken = if (includeBrokenEntry) {
            listOf(GifDto(id = "", images = ImagesDto()))
        } else {
            emptyList()
        }
        return SearchResponseDto(
            data = valid + broken,
            pagination = PaginationDto(
                totalCount = totalCount,
                count = valid.size,
                offset = offset,
            ),
        )
    }
}