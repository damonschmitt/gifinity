package com.gifinity.data.repository

import com.gifinity.data.remote.GiphyApi
import com.gifinity.data.remote.dto.toDomainOrNull
import com.gifinity.domain.model.GifError
import com.gifinity.domain.model.GifPage
import com.gifinity.domain.repository.GifRepository
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

class GifRepositoryImpl @Inject constructor(
    private val api: GiphyApi,
) : GifRepository {

    override suspend fun searchGifs(query: String, offset: Int, limit: Int): Result<GifPage> =
        try {
            val response = api.search(query = query, limit = limit, offset = offset)
            val gifs = response.data
                .mapNotNull { it.toDomainOrNull() }
                .distinctBy { it.id }
            Result.success(
                GifPage(
                    gifs = gifs,
                    offset = response.pagination.offset,
                    totalCount = response.pagination.totalCount,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(GifError.NoInternet(e))
        } catch (e: HttpException) {
            Result.failure(GifError.Api(code = e.code(), cause = e))
        } catch (e: Exception) {
            Result.failure(GifError.Unknown(e))
        }
}
