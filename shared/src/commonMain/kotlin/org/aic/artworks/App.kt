package org.aic.artworks

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import org.aic.artworks.data.repository.MockArtworkRepository
import org.aic.artworks.localization.AppLanguage
import org.aic.artworks.localization.ProvidePlatformLocalization
import org.aic.artworks.presentation.detail.ArtworkDetailScreen
import org.aic.artworks.presentation.detail.ArtworkDetailViewModel
import org.aic.artworks.presentation.list.ArtworkListScreen
import org.aic.artworks.presentation.list.ArtworkListViewModel
import org.aic.artworks.presentation.navigation.Screen
import org.aic.artworks.presentation.theme.AppTheme

@Composable
fun App() {
    val repository = remember { MockArtworkRepository() }

    val initialDarkTheme = isSystemInDarkTheme()
    var isDarkTheme by remember { mutableStateOf(initialDarkTheme) }
    var currentLanguage by remember { mutableStateOf(AppLanguage.RU) }

    val backStack = remember { mutableStateListOf<Screen>(Screen.List) }

    val listViewModel = remember { ArtworkListViewModel(repository) }
    val listUiState by listViewModel.uiState.collectAsState()
    val listState = rememberLazyListState()

    val navigateBack = {
        if (backStack.size > 1) {
            backStack.removeLast()
        }
    }

    ProvidePlatformLocalization(language = currentLanguage) {
        key(currentLanguage) {
            AppTheme(darkTheme = isDarkTheme) {
                NavDisplay(
                    backStack = backStack,
                    onBack = navigateBack,
                    entryProvider = entryProvider {
                        entry<Screen.List> {
                            ArtworkListScreen(
                                uiState = listUiState,
                                listState = listState,
                                onQueryChanged = listViewModel::onQueryChanged,
                                onClearQuery = listViewModel::onClearQuery,
                                onArtworkClick = { id ->
                                    backStack.add(Screen.Detail(id))
                                },
                                onToggleTheme = {
                                    isDarkTheme = !isDarkTheme
                                },
                                onToggleLanguage = {
                                    currentLanguage = currentLanguage.next()
                                }
                            )
                        }

                        entry<Screen.Detail> { screen ->
                            val detailViewModel = remember(screen.artworkId) {
                                ArtworkDetailViewModel(
                                    artworkId = screen.artworkId,
                                    repository = repository
                                )
                            }
                            val detailUiState by detailViewModel.uiState.collectAsState()

                            ArtworkDetailScreen(
                                uiState = detailUiState,
                                onBackClick = navigateBack,
                                onRelatedArtworkClick = { relatedId ->
                                    backStack.add(Screen.Detail(relatedId))
                                },
                                onToggleTheme = {
                                    isDarkTheme = !isDarkTheme
                                },
                                onToggleLanguage = {
                                    currentLanguage = currentLanguage.next()
                                }
                            )
                        }
                    }
                )
            }
        }
    }
}
