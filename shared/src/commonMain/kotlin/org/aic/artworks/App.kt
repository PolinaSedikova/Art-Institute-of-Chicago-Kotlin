package org.aic.artworks

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade
import org.aic.artworks.data.network.createImageHttpClient
import org.aic.artworks.data.repository.ArtworkRepositoryImpl
import org.aic.artworks.domain.repository.ArtworkRepository
import org.aic.artworks.localization.AppLanguage
import org.aic.artworks.localization.ProvidePlatformLocalization
import org.aic.artworks.presentation.detail.ArtworkDetailViewModelFactory
import org.aic.artworks.presentation.list.ArtworkListViewModelFactory
import org.aic.artworks.presentation.navigation.AppNavDisplay
import org.aic.artworks.presentation.navigation.Navigator
import org.aic.artworks.presentation.theme.AppTheme

@Composable
fun App() {
    setSingletonImageLoaderFactory { context ->
        ImageLoader.Builder(context)
            .components {
                add(KtorNetworkFetcherFactory(httpClient = { createImageHttpClient() }))
            }
            .crossfade(true)
            .build()
    }

    val repository: ArtworkRepository = remember { ArtworkRepositoryImpl() }

    val initialDarkTheme = isSystemInDarkTheme()
    var isDarkTheme by remember { mutableStateOf(initialDarkTheme) }
    var currentLanguage by remember { mutableStateOf(AppLanguage.RU) }

    val navigator = remember { Navigator() }
    val listViewModelFactory = remember { ArtworkListViewModelFactory(navigator, repository) }
    val detailViewModelFactory = remember { ArtworkDetailViewModelFactory(navigator, repository) }

    ProvidePlatformLocalization(language = currentLanguage) {
        key(currentLanguage) {
            AppTheme(darkTheme = isDarkTheme) {
                AppNavDisplay(
                    navigator = navigator,
                    listViewModelFactory = listViewModelFactory,
                    detailViewModelFactory = detailViewModelFactory,
                    onToggleTheme = { isDarkTheme = !isDarkTheme },
                    onToggleLanguage = { currentLanguage = currentLanguage.next() }
                )
            }
        }
    }
}
