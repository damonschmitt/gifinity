package com.gifinity.domain.repository

import com.gifinity.domain.model.GifPage

interface GifRepository {
    suspend fun searchGifs(query: String, offset: Int, limit: Int): Result<GifPage>
}
