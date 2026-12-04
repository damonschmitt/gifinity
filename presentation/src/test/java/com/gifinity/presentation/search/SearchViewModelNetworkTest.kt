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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelNetworkTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val searchGifs = mockSearchGifsUseCase()
    private val networkMonitor = FakeNetworkMonitor(online = false)

    @Test
    fun offlineSearch_doesNotCallGiphyAndShowsNoInternet() = runTest(mainDispatcherRule.testDispatcher) {
        coEvery { searchGifs(any(), any()) } returns Result.success(GifPage.EMPTY)
        val viewModel = SearchViewModel(searchGifs, networkMonitor)
        advanceUntilIdle()

        viewModel.onQueryChange("cats")
        advanceTimeBy(400.milliseconds)
        advanceUntilIdle()

        coVerify(exactly = 0) { searchGifs(any(), any()) }
        assertTrue(viewModel.uiState.value.error is GifError.NoInternet)
    }

    @Test
    fun offlineLoadMore_doesNotCallGiphyAndShowsNoInternet() = runTest(mainDispatcherRule.testDispatcher) {
        val onlineMonitor = FakeNetworkMonitor(online = true)
        val page1 = GifPage(gifs = listOf(testGif("1")), offset = 0, totalCount = 50)
        coEvery { searchGifs("cats", 0) } returns Result.success(page1)

        val viewModel = SearchViewModel(searchGifs, onlineMonitor)
        advanceUntilIdle()
        viewModel.onQueryChange("cats")
        advanceTimeBy(400.milliseconds)
        advanceUntilIdle()

        coVerify(exactly = 1) { searchGifs("cats", 0) }

        onlineMonitor.setOnline(false)
        advanceUntilIdle()

        viewModel.loadMore()
        advanceUntilIdle()

        coVerify(exactly = 1) { searchGifs(any(), any()) }
        assertTrue(viewModel.uiState.value.error is GifError.NoInternet)
        assertEquals(1, viewModel.uiState.value.gifs.size)
    }
}