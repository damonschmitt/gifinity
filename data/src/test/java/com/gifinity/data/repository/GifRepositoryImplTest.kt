package com.gifinity.data.repository

import com.gifinity.data.remote.GiphyApi
import com.gifinity.domain.model.GifError
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class GifRepositoryImplTest {

    private val api = mockk<GiphyApi>()
    private val repository = GifRepositoryImpl(api)

    @Test
    fun search_mapsValidGiphyResponseAndDropsBrokenEntries() = runTest {
        coEvery { api.search(query = "cats", limit = 25, offset = 0) } returns
            GiphyFixtures.searchResponse(validIds = listOf("a", "b"))

        val result = repository.searchGifs(query = "cats", offset = 0, limit = 25)

        assertTrue(result.isSuccess)
        val page = result.getOrThrow()
        assertEquals(listOf("a", "b"), page.gifs.map { it.id })
        assertEquals("https://media.giphy.com/preview/a.gif", page.gifs.first().previewUrl)
    }

    @Test
    fun search_connectionFailureIsNoInternet() = runTest {
        coEvery { api.search(any(), any(), any()) } throws IOException("offline")

        val result = repository.searchGifs(query = "cats", offset = 0, limit = 25)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is GifError.NoInternet)
    }

    @Test
    fun search_httpErrorIsApiErrorWithCode() = runTest {
        val body = "".toResponseBody("text/plain".toMediaType())
        coEvery { api.search(any(), any(), any()) } throws HttpException(Response.error<Any>(503, body))

        val result = repository.searchGifs(query = "cats", offset = 0, limit = 25)

        assertTrue(result.isFailure)
        val error = result.exceptionOrNull() as GifError.Api
        assertEquals(503, error.code)
    }
}