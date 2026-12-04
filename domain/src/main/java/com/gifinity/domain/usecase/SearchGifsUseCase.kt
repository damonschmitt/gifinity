package com.gifinity.domain.usecase

import com.gifinity.domain.model.GifPage
import com.gifinity.domain.repository.GifRepository
import javax.inject.Inject

class SearchGifsUseCase @Inject constructor(
    private val gifRepository: GifRepository,
) {
    suspend operator fun invoke(query: String, offset: Int = 0): Result<GifPage> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return Result.success(GifPage.EMPTY)
        return gifRepository.searchGifs(query = trimmed, offset = offset, limit = PAGE_SIZE)
    }

    companion object {
        const val PAGE_SIZE = 25
    }
}
