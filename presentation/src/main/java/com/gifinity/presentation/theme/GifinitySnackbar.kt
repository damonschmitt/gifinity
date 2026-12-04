package com.gifinity.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

private val SnackbarError = Color(0xFFB3261E)
private val SnackbarOnError = Color(0xFFFFFFFF)

@Composable
fun GifinitySnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Snackbar(
            snackbarData = data,
            containerColor = if (isError) SnackbarError else colors.inverseSurface,
            contentColor = if (isError) SnackbarOnError else colors.inverseOnSurface,
            actionColor = if (isError) SnackbarOnError else colors.inversePrimary,
        )
    }
}
