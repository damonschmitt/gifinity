package com.gifinity.presentation.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.gifinity.domain.model.Gif
import com.gifinity.presentation.R
import com.gifinity.presentation.search.ShimmerBox
import com.gifinity.presentation.theme.GifinityTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GifDetailScreen(
    gif: Gif,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val link = remember(gif) { gif.shareLink() }
    val configuration = LocalConfiguration.current
    val decodeSizePx = remember(configuration.screenWidthDp) {
        (configuration.screenWidthDp * configuration.densityDpi / 160f).toInt().coerceAtLeast(1)
    }
    val imageModel = remember(gif.id, gif.originalUrl, decodeSizePx) {
        ImageRequest.Builder(context)
            .data(gif.originalUrl.ifBlank { gif.previewUrl })
            .size(Size(decodeSizePx, decodeSizePx))
            .build()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_back),
                            contentDescription = stringResource(R.string.back),
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                SubcomposeAsyncImage(
                    model = imageModel,
                    contentDescription = gif.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                    loading = {
                        ShimmerBox(modifier = Modifier.matchParentSize())
                    },
                    error = {
                        ShimmerBox(modifier = Modifier.matchParentSize())
                    },
                )
            }

            val displayTitle = gif.title.trim().ifEmpty {
                stringResource(R.string.gif_untitled)
            }
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
            )

            val authorLabel = gif.username?.let(::formatUsername)
                ?: stringResource(R.string.gif_unknown_user)
            Text(
                text = stringResource(R.string.gif_by, authorLabel),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = {
                        copyLinkToClipboard(context, link)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.link_copied),
                            )
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.copy_link))
                }
                OutlinedButton(
                    onClick = { shareLink(context, link, displayTitle) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.share))
                }
            }
        }
    }
}

internal fun Gif.shareLink(): String =
    originalUrl.takeIf { it.isNotBlank() } ?: "https://giphy.com/gifs/$id"

private fun formatUsername(username: String): String =
    if (username.startsWith("@")) username else "@$username"

private fun copyLinkToClipboard(context: Context, link: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard.setPrimaryClip(ClipData.newPlainText("gif_link", link))
}

private fun shareLink(context: Context, link: String, title: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, link)
        putExtra(Intent.EXTRA_TITLE, title)
    }
    context.startActivity(Intent.createChooser(intent, null))
}

@Preview(showBackground = true)
@Composable
private fun GifDetailScreenPreview() {
    GifinityTheme(darkTheme = false) {
        GifDetailScreen(
            gif = Gif(
                id = "preview",
                title = "Cat typing furiously",
                previewUrl = "",
                originalUrl = "",
                width = 480,
                height = 270,
                username = "giphy",
            ),
            onBack = {},
        )
    }
}
