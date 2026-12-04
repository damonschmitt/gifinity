package com.gifinity.presentation.search

import com.gifinity.domain.model.GifError
import com.gifinity.domain.model.GifPage
import io.mockk.coEvery
import io.mockk.coVerify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.time.Duration.Companion.milliseconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelPaginationTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val searchGifs = mockSearchGifsUseCase()
    private val networkMonitor = FakeNetworkMonitor(online = true)

    @Test
    fun loadMore_appendsNextPage() = runTest(mainDispatcherRule.testDispatcher) {
        val first = testGif("1")
        val second = testGif("2")
        val page1 = GifPage(gifs = listOf(first), offset = 0, totalCount = 50)
        val page2 = GifPage(gifs = listOf(second), offset = 1, totalCount = 50)
        coEvery { searchGifs("cats", 0) } returns Result.success(page1)
        coEvery { searchGifs("cats", 1) } returns Result.success(page2)

        val viewModel = SearchViewModel(searchGifs, networkMonitor)
        advanceUntilIdle()
        viewModel.onQueryChange("cats")
        advanceTimeBy(400.milliseconds)
        advanceUntilIdle()

        assertEquals(listOf("1"), viewModel.uiState.value.gifs.map { it.id })
        assertTrue(viewModel.uiState.value.hasMore)

        viewModel.loadMore()
        advanceUntilIdle()

        assertEquals(listOf("1", "2"), viewModel.uiState.value.gifs.map { it.id })
    }

    @Test
    fun loadMore_doesNothingWhenNoNextPage() = runTest(mainDispatcherRule.testDispatcher) {
        val page = GifPage(gifs = listOf(testGif("1")), offset = 0, totalCount = 1)
        coEvery { searchGifs("cats", 0) } returns Result.success(page)

        val viewModel = SearchViewModel(searchGifs, networkMonitor)
        advanceUntilIdle()
        viewModel.onQueryChange("cats")
        advanceTimeBy(400.milliseconds)
        advanceUntilIdle()

        assertTrue(!viewModel.uiState.value.hasMore)

        viewModel.loadMore()
        advanceUntilIdle()

        coVerify(exactly = 1) { searchGifs(any(), any()) }
    }

    @Test
    fun loadMoreFailure_keepsExistingGifsAndSetsError() = runTest(mainDispatcherRule.testDispatcher) {
        val page1 = GifPage(gifs = listOf(testGif("1")), offset = 0, totalCount = 50)
        coEvery { searchGifs("cats", 0) } returns Result.success(page1)
        coEvery { searchGifs("cats", 1) } returns Result.failure(GifError.Api(500))

        val viewModel = SearchViewModel(searchGifs, networkMonitor)
        advanceUntilIdle()
        viewModel.onQueryChange("cats")
        advanceTimeBy(400.milliseconds)
        advanceUntilIdle()

        viewModel.loadMore()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.gifs.size)
        assertEquals("1", viewModel.uiState.value.gifs.first().id)
        assertNotNull(viewModel.uiState.value.error)
    }
}