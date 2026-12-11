package org.aic.artworks.presentation.navigation

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import org.aic.artworks.presentation.detail.ArtworkDetailScreen
import org.aic.artworks.presentation.detail.ArtworkDetailViewModel
import org.aic.artworks.presentation.detail.ArtworkDetailViewModelFactory
import org.aic.artworks.presentation.list.ArtworkListScreen
import org.aic.artworks.presentation.list.ArtworkListViewModel
import org.aic.artworks.presentation.list.ArtworkListViewModelFactory

@Composable
fun AppNavDisplay(
    navigator: Navigator,
    listViewModelFactory: ArtworkListViewModelFactory,
    detailViewModelFactory: ArtworkDetailViewModelFactory,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backStack by navigator.navStack.collectAsStateWithLifecycle()

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = navigator::back,
        entryProvider = entryProvider {
            entry<Screen.List> {
                val viewModel: ArtworkListViewModel = viewModel(factory = listViewModelFactory)
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                ArtworkListScreen(
                    state = state,
                    listState = rememberLazyListState(),
                    onIntent = viewModel::onIntent,
                    onToggleTheme = onToggleTheme,
                    onToggleLanguage = onToggleLanguage
                )
            }

            entry<Screen.Detail> { key ->
                val viewModel: ArtworkDetailViewModel = viewModel(
                    key = "detail-${key.artworkId}",
                    factory = detailViewModelFactory,
                    extras = ArtworkDetailViewModelFactory.extrasFor(key.artworkId)
                )
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                ArtworkDetailScreen(
                    uiState = state,
                    onBackClick = navigator::back,
                    onIntent = viewModel::onIntent,
                    onToggleTheme = onToggleTheme,
                    onToggleLanguage = onToggleLanguage
                )
            }
        }
    )
}
