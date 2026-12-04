package com.gifinity.presentation.search

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.gifinity.domain.model.Gif

internal val GifGridCellShape = RoundedCornerShape(20.dp)
internal const val GifGridCellAspectRatio = 1f

private const val DECODE_SIZE_PX = 400

@Composable
fun GifGridItem(
    gif: Gif,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val model = remember(gif.id, gif.previewUrl) {
        ImageRequest.Builder(context)
            .data(gif.previewUrl)
            .size(Size(DECODE_SIZE_PX, DECODE_SIZE_PX))
            .build()
    }

    SubcomposeAsyncImage(
        model = model,
        contentDescription = gif.title,
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(GifGridCellAspectRatio)
            .clip(GifGridCellShape),
        contentScale = ContentScale.Crop,
        loading = {
            ShimmerBox(modifier = Modifier.matchParentSize(), cornerRadius = 20.dp)
        },
        error = {
            ShimmerBox(modifier = Modifier.matchParentSize(), cornerRadius = 20.dp)
        },
    )
}
