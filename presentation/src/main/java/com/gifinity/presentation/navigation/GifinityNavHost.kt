package com.gifinity.presentation.navigation

import android.util.Base64
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.gifinity.domain.model.Gif
import com.gifinity.presentation.detail.GifDetailScreen
import com.gifinity.presentation.search.SearchRoute
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val NavJson = Json { ignoreUnknownKeys = true }

@Serializable
data object SearchDestination

@Serializable
data class GifDetailRoute(val gifPayload: String)

private fun Gif.encodeForNavigation(): GifDetailRoute {
    val json = NavJson.encodeToString(this)
    val encoded = Base64.encodeToString(json.toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP)
    return GifDetailRoute(encoded)
}

private fun GifDetailRoute.decodeGif(): Gif {
    val json = String(Base64.decode(gifPayload, Base64.URL_SAFE), Charsets.UTF_8)
    return NavJson.decodeFromString<Gif>(json)
}

@Composable
fun GifinityNavHost(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = SearchDestination,
        modifier = modifier,
    ) {
        composable<SearchDestination> {
            SearchRoute(
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onGifClick = { gif -> navController.navigate(gif.encodeForNavigation()) },
            )
        }
        composable<GifDetailRoute> { entry ->
            val route = entry.toRoute<GifDetailRoute>()
            GifDetailScreen(
                gif = route.decodeGif(),
                onBack = { navController.popBackStack() },
            )
        }
    }
}
