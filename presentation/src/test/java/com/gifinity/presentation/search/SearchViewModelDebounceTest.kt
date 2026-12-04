package com.gifinity.presentation.search

import com.gifinity.domain.model.GifPage
import io.mockk.coEvery
import io.mockk.coVerify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.time.Duration.Companion.milliseconds
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelDebounceTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val searchGifs = mockSearchGifsUseCase()
    private val networkMonitor = FakeNetworkMonitor(online = true)

    @Test
    fun typing_doesNotSearchImmediately() = runTest(mainDispatcherRule.testDispatcher) {
        coEvery { searchGifs(any(), any()) } returns Result.success(GifPage.EMPTY)
        val viewModel = SearchViewModel(searchGifs, networkMonitor)
        advanceUntilIdle()

        viewModel.onQueryChange("cats")
        advanceTimeBy(399.milliseconds)

        coVerify(exactly = 0) { searchGifs(any(), any()) }
    }

    @Test
    fun searchRunsOnceAfterDebounce() = runTest(mainDispatcherRule.testDispatcher) {
        coEvery { searchGifs(any(), any()) } returns Result.success(GifPage.EMPTY)
        val viewModel = SearchViewModel(searchGifs, networkMonitor)
        advanceUntilIdle()

        viewModel.onQueryChange("cats")
        advanceTimeBy(400.milliseconds)
        advanceUntilIdle()

        coVerify(exactly = 1) { searchGifs("cats", 0) }
    }
}