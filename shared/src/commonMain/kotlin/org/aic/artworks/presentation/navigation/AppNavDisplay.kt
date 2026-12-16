package org.aic.artworks.presentation.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import org.aic.artworks.generated.resources.Res
import org.aic.artworks.generated.resources.select_artwork_desc
import org.aic.artworks.generated.resources.select_artwork_title
import org.aic.artworks.presentation.detail.ArtworkDetailScreen
import org.aic.artworks.presentation.detail.ArtworkDetailViewModel
import org.aic.artworks.presentation.detail.ArtworkDetailViewModelFactory
import org.aic.artworks.presentation.list.ArtworkListScreen
import org.aic.artworks.presentation.list.ArtworkListViewModel
import org.aic.artworks.presentation.list.ArtworkListViewModelFactory
import org.jetbrains.compose.resources.stringResource

/** Порог «планшета»: с него каталог становится двухколоночным. */
private val MEDIUM_WIDTH_DP = 600.dp

/** Порог Master-Detail: слева каталог, справа деталь. */
private val EXPANDED_WIDTH_DP = 840.dp

@Composable
fun AppNavDisplay(
    navigator: Navigator,
    listViewModelFactory: ArtworkListViewModelFactory,
    detailViewModelFactory: ArtworkDetailViewModelFactory,
    snackbarHostState: SnackbarHostState,
    isExporting: Boolean,
    onExportFavorites: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backStack by navigator.navStack.collectAsStateWithLifecycle()

    // ViewModel и состояние списка живут выше NavDisplay: при переходе между
    // однопанельным и двухпанельным режимом не пересоздаются.
    val listViewModel: ArtworkListViewModel = viewModel(factory = listViewModelFactory)
    val listState by listViewModel.uiState.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoPane = maxWidth >= EXPANDED_WIDTH_DP
        val gridColumns = if (!isTwoPane && maxWidth >= MEDIUM_WIDTH_DP) 2 else 1

        if (isTwoPane) {
            val selected = backStack.lastOrNull() as? Screen.Detail
            Row(modifier = Modifier.fillMaxSize()) {
                ArtworkListScreen(
                    state = listState,
                    listState = gridState,
                    columns = 1,
                    onIntent = listViewModel::onIntent,
                    onToggleTheme = onToggleTheme,
                    onToggleLanguage = onToggleLanguage,
                    onExportFavorites = onExportFavorites,
                    isExporting = isExporting,
                    snackbarHostState = snackbarHostState,
                    modifier = Modifier
                        .weight(0.40f)
                        .fillMaxHeight()
                )
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(0.60f)
                        .fillMaxHeight()
                ) {
                    val detailColumns = if (maxWidth >= 540.dp) 2 else 1
                    if (selected != null) {
                        DetailPane(
                            artworkId = selected.artworkId,
                            detailViewModelFactory = detailViewModelFactory,
                            onBack = navigator::back,
                            onToggleTheme = onToggleTheme,
                            onToggleLanguage = onToggleLanguage,
                            columns = detailColumns,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        DetailPlaceholder(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        } else {
            NavDisplay(
                backStack = backStack,
                modifier = Modifier.fillMaxSize(),
                onBack = navigator::back,
                entryProvider = entryProvider {
                    entry<Screen.List> {
                        ArtworkListScreen(
                            state = listState,
                            listState = gridState,
                            columns = gridColumns,
                            onIntent = listViewModel::onIntent,
                            onToggleTheme = onToggleTheme,
                            onToggleLanguage = onToggleLanguage,
                            onExportFavorites = onExportFavorites,
                            isExporting = isExporting,
                            snackbarHostState = snackbarHostState
                        )
                    }

                    entry<Screen.Detail> { key ->
                        DetailPane(
                            artworkId = key.artworkId,
                            detailViewModelFactory = detailViewModelFactory,
                            onBack = navigator::back,
                            onToggleTheme = onToggleTheme,
                            onToggleLanguage = onToggleLanguage,
                            columns = gridColumns
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun DetailPane(
    artworkId: Int,
    detailViewModelFactory: ArtworkDetailViewModelFactory,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    columns: Int,
    modifier: Modifier = Modifier
) {
    val viewModel: ArtworkDetailViewModel = viewModel(
        key = "detail-$artworkId",
        factory = detailViewModelFactory,
        extras = ArtworkDetailViewModelFactory.extrasFor(artworkId)
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ArtworkDetailScreen(
        uiState = state,
        onBackClick = onBack,
        onIntent = viewModel::onIntent,
        onToggleTheme = onToggleTheme,
        onToggleLanguage = onToggleLanguage,
        modifier = modifier,
        columns = columns
    )
}

@Composable
private fun DetailPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(Res.string.select_artwork_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(Res.string.select_artwork_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
