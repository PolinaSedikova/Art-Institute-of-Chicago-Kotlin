package org.aic.artworks

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade
import org.aic.artworks.data.export.ExportResult
import org.aic.artworks.data.network.createImageHttpClient
import org.aic.artworks.generated.resources.Res
import org.aic.artworks.generated.resources.export_downloaded
import org.aic.artworks.generated.resources.export_failed
import org.aic.artworks.generated.resources.export_no_data
import org.aic.artworks.generated.resources.export_not_supported
import org.aic.artworks.generated.resources.export_saved_to
import org.aic.artworks.localization.ProvidePlatformLocalization
import org.aic.artworks.presentation.navigation.AppNavDisplay
import org.aic.artworks.presentation.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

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

    val session: AppSessionViewModel = viewModel(factory = AppSessionViewModel.Factory)
    val themeOverride by session.darkThemeOverride.collectAsStateWithLifecycle()
    val language by session.language.collectAsStateWithLifecycle()
    val isExporting by session.isExporting.collectAsStateWithLifecycle()
    val exportResult by session.exportResult.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Тема хранится как «выбор пользователя или null»: пока выбора нет, следуем системе.
    val isDarkTheme = themeOverride ?: isSystemInDarkTheme()

    ProvidePlatformLocalization(language = language) {
        key(language) {
            AppTheme(darkTheme = isDarkTheme) {
                ExportMessageEffect(
                    exportResult = exportResult,
                    snackbarHostState = snackbarHostState,
                    onMessageShown = session::consumeExportResult
                )

                AppNavDisplay(
                    navigator = session.navigator,
                    listViewModelFactory = session.listViewModelFactory,
                    detailViewModelFactory = session.detailViewModelFactory,
                    snackbarHostState = snackbarHostState,
                    isExporting = isExporting,
                    onExportFavorites = session::exportFavorites,
                    onToggleTheme = { session.toggleDarkTheme(isDarkTheme) },
                    onToggleLanguage = session::toggleLanguage
                )
            }
        }
    }
}

/**
 * Показ результата экспорта одноразовый: сообщение уходит в snackbar и сразу
 * сбрасывается в сессии, чтобы не показываться повторно при рекомпозиции.
 */
@Composable
private fun ExportMessageEffect(
    exportResult: ExportResult?,
    snackbarHostState: SnackbarHostState,
    onMessageShown: () -> Unit
) {
    val message = when (val result = exportResult) {
        null -> null
        is ExportResult.SavedTo -> stringResource(Res.string.export_saved_to, result.path)
        ExportResult.Downloaded -> stringResource(Res.string.export_downloaded)
        ExportResult.NotSupported -> stringResource(Res.string.export_not_supported)
        ExportResult.NoData -> stringResource(Res.string.export_no_data)
        is ExportResult.Failed -> stringResource(Res.string.export_failed, result.reason)
    }

    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onMessageShown()
        }
    }
}
