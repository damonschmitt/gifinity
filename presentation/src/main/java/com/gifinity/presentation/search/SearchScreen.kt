package com.gifinity.presentation.search

import android.content.res.Configuration
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gifinity.domain.model.Gif
import com.gifinity.domain.model.GifError
import com.gifinity.presentation.R
import com.gifinity.presentation.theme.GifinitySnackbarHost
import com.gifinity.presentation.theme.GifinityTheme
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun SearchRoute(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onGifClick: (Gif) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SearchScreen(
        uiState = uiState,
        onQueryChange = viewModel::onQueryChange,
        isDarkTheme = isDarkTheme,
        onToggleTheme = onToggleTheme,
        onLoadMore = viewModel::loadMore,
        onClearLoadMoreError = viewModel::clearLoadMoreError,
        onGifClick = onGifClick,
        modifier = modifier,
    )
}

private const val INITIAL_SHIMMER_COUNT = 8
private const val PAGINATION_SHIMMER_COUNT = 4
private const val LOAD_MORE_THRESHOLD = 6
private const val CHROME_TOP_PADDING = 8
private const val CHROME_MOTION_MS = 300

private fun SearchUiState.isDiscoverCentered(): Boolean =
    query.isBlank() && gifs.isEmpty() && !isInitialLoading

@Composable
fun SearchScreen(
    uiState: SearchUiState,
    onQueryChange: (String) -> Unit,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onLoadMore: () -> Unit,
    onGifClick: (Gif) -> Unit,
    modifier: Modifier = Modifier,
    onClearLoadMoreError: () -> Unit = {},
) {
    val systemBars = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical).asPaddingValues()
    val focusManager = LocalFocusManager.current
    val gridState = rememberSaveable(saver = LazyGridState.Saver) { LazyGridState() }
    val snackbarHostState = remember { SnackbarHostState() }
    val displayGifs = uiState.gifs
    val loadMoreMessage = stringResource(R.string.error_load_more)
    val isDiscoverCentered = uiState.isDiscoverCentered()
    val density = LocalDensity.current
    var chromeHeightPx by remember { mutableIntStateOf(0) }
    val chromeBlockHeight = with(density) { chromeHeightPx.toDp() }
    val chromeMotionDp = tween<Dp>(durationMillis = CHROME_MOTION_MS)

    LaunchedEffect(isDiscoverCentered) {
        gridState.scrollToItem(0)
    }

    LaunchedEffect(uiState.isLoadingMore, uiState.error) {
        if (!uiState.isLoadingMore && uiState.error != null && uiState.gifs.isNotEmpty()) {
            snackbarHostState.showSnackbar(
                message = loadMoreMessage,
                duration = SnackbarDuration.Short,
            )
        }
    }

    LaunchedEffect(
        isDiscoverCentered,
        gridState,
        uiState.hasMore,
        uiState.isLoadingMore,
        uiState.isInitialLoading,
        uiState.error,
    ) {
        if (isDiscoverCentered) return@LaunchedEffect
        snapshotFlow {
            val layoutInfo = gridState.layoutInfo
            val total = layoutInfo.totalItemsCount
            if (total == 0) return@snapshotFlow -1
            layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
        }
            .distinctUntilChanged()
            .collect { lastVisible ->
                if (lastVisible < 0) return@collect
                val total = gridState.layoutInfo.totalItemsCount
                val nearEnd = lastVisible >= total - LOAD_MORE_THRESHOLD
                if (!nearEnd) {
                    if (uiState.error != null && uiState.gifs.isNotEmpty()) onClearLoadMoreError()
                    return@collect
                }
                if (uiState.hasMore &&
                    uiState.isOnline &&
                    !uiState.isLoadingMore &&
                    !uiState.isInitialLoading &&
                    uiState.error == null
                ) {
                    onLoadMore()
                }
            }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } }
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val layoutInsets = WindowInsets.safeDrawing
                .only(WindowInsetsSides.Vertical)
                .union(WindowInsets.ime)
                .asPaddingValues()
            val layoutTop = layoutInsets.calculateTopPadding()
            val layoutBottom = layoutInsets.calculateBottomPadding()
            val contentHeight = (maxHeight - layoutTop - layoutBottom).coerceAtLeast(0.dp)
            val activeTopPadding = systemBars.calculateTopPadding() + CHROME_TOP_PADDING.dp
            val centeredTopPadding = layoutTop + (contentHeight - chromeBlockHeight).coerceAtLeast(0.dp) / 2

            val gridTopPadding by animateDpAsState(
                targetValue = if (isDiscoverCentered) centeredTopPadding else activeTopPadding,
                animationSpec = chromeMotionDp,
                label = "searchGridTopPadding",
            )

            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(minSize = 148.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = gridTopPadding,
                    bottom = systemBars.calculateBottomPadding() + CHROME_TOP_PADDING.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "search_chrome", span = { GridItemSpan(maxLineSpan) }) {
                    SearchChrome(
                        query = uiState.query,
                        onQueryChange = onQueryChange,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = onToggleTheme,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { chromeHeightPx = it.height },
                    )
                }

                if (uiState.isInitialLoading && uiState.gifs.isEmpty()) {
                    items(
                        count = INITIAL_SHIMMER_COUNT,
                        key = { "initial_shimmer_$it" },
                    ) {
                        ShimmerBox(
                            modifier = Modifier
                                .padding(2.dp)
                                .fillMaxWidth()
                                .aspectRatio(GifGridCellAspectRatio),
                        )
                    }
                }

                items(
                    items = displayGifs,
                    key = { it.id },
                ) { gif ->
                    GifGridItem(
                        gif = gif,
                        onClick = { onGifClick(gif) },
                        modifier = Modifier.padding(2.dp),
                    )
                }

                if (uiState.isLoadingMore) {
                    items(
                        count = PAGINATION_SHIMMER_COUNT,
                        key = { "pagination_shimmer_$it" },
                    ) {
                        ShimmerBox(
                            modifier = Modifier
                                .padding(2.dp)
                                .fillMaxWidth()
                                .aspectRatio(GifGridCellAspectRatio),
                        )
                    }
                }
            }
        }

        if (uiState.gifs.isEmpty() &&
            (uiState.error != null || (!uiState.isOnline && uiState.query.isNotBlank()))
        ) {
            val message = when {
                uiState.error != null -> uiState.error.toMessage()
                else -> stringResource(R.string.error_no_internet)
            }
            ErrorState(
                message = message,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp),
            )
        }

        GifinitySnackbarHost(
            hostState = snackbarHostState,
            isError = true,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = systemBars.calculateBottomPadding()),
        )
    }
}

@Composable
private fun SearchChrome(
    query: String,
    onQueryChange: (String) -> Unit,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SearchHeader(isDarkTheme = isDarkTheme, onToggleTheme = onToggleTheme)
        SearchBar(query = query, onQueryChange = onQueryChange)
    }
}

@Composable
private fun SearchHeader(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.search_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        IconButton(onClick = onToggleTheme) {
            Icon(
                painter = painterResource(
                    if (isDarkTheme) R.drawable.ic_light_mode else R.drawable.ic_dark_mode,
                ),
                contentDescription = stringResource(
                    if (isDarkTheme) R.string.switch_to_light_theme else R.string.switch_to_dark_theme,
                ),
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme

    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        textStyle = MaterialTheme.typography.bodyLarge,
        placeholder = {
            Text(
                text = stringResource(R.string.search_placeholder),
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        leadingIcon = {
            Icon(painter = painterResource(R.drawable.ic_search), contentDescription = null)
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = {
                        onQueryChange("")
                        focusManager.clearFocus()
                    },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_clear),
                        contentDescription = stringResource(R.string.clear_search),
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(percent = 50),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceVariant,
            unfocusedContainerColor = colors.surfaceVariant,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedTextColor = colors.onSurface,
            unfocusedTextColor = colors.onSurface,
            cursorColor = colors.onSurface,
            focusedLeadingIconColor = colors.onSurfaceVariant,
            unfocusedLeadingIconColor = colors.onSurfaceVariant,
            focusedTrailingIconColor = colors.onSurfaceVariant,
            unfocusedTrailingIconColor = colors.onSurfaceVariant,
            focusedPlaceholderColor = colors.onSurfaceVariant,
            unfocusedPlaceholderColor = colors.onSurfaceVariant,
        ),
    )
}

@Composable
private fun ErrorState(
    message: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "!",
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 48.sp, lineHeight = 56.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun GifError.toMessage(): String = when (this) {
    is GifError.NoInternet -> stringResource(R.string.error_no_internet)
    is GifError.Api -> stringResource(R.string.error_api, code)
    is GifError.Unknown -> stringResource(R.string.error_unknown)
}

@Preview(name = "Discover - Light", showBackground = true)
@Composable
private fun SearchScreenLightPreview() {
    GifinityTheme(darkTheme = false) {
        SearchScreen(uiState = SearchUiState(), onQueryChange = {}, isDarkTheme = false, onToggleTheme = {}, onLoadMore = {}, onGifClick = {})
    }
}

@Preview(name = "Discover - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SearchScreenDarkPreview() {
    GifinityTheme(darkTheme = true) {
        SearchScreen(uiState = SearchUiState(), onQueryChange = {}, isDarkTheme = true, onToggleTheme = {}, onLoadMore = {}, onGifClick = {})
    }
}

@Preview(name = "Error - Light", showBackground = true)
@Composable
private fun SearchScreenErrorLightPreview() {
    GifinityTheme(darkTheme = false) {
        SearchScreen(
            uiState = SearchUiState(query = "cats", error = GifError.NoInternet()),
            onQueryChange = {},
            isDarkTheme = false,
            onToggleTheme = {},
            onLoadMore = {},
            onGifClick = {},
        )
    }
}

@Preview(name = "Error - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SearchScreenErrorDarkPreview() {
    GifinityTheme(darkTheme = true) {
        SearchScreen(
            uiState = SearchUiState(query = "cats", error = GifError.NoInternet()),
            onQueryChange = {},
            isDarkTheme = true,
            onToggleTheme = {},
            onLoadMore = {},
            onGifClick = {},
        )
    }
}

@Preview(name = "Loading - Light", showBackground = true)
@Composable
private fun SearchScreenLoadingLightPreview() {
    GifinityTheme(darkTheme = false) {
        SearchScreen(
            uiState = SearchUiState(query = "cats", isInitialLoading = true),
            onQueryChange = {},
            isDarkTheme = false,
            onToggleTheme = {},
            onLoadMore = {},
            onGifClick = {},
        )
    }
}
