package org.aic.artworks.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.aic.artworks.data.repository.ArtworkRepositoryImpl
import org.aic.artworks.data.storage.AppSettingsStore
import org.aic.artworks.data.storage.InMemoryKeyValueStore
import org.aic.artworks.domain.repository.ArtworkRepository
import org.aic.artworks.presentation.navigation.Navigator
import org.aic.artworks.presentation.navigation.Screen

class ArtworkDetailViewModel(
    private val artworkId: Int,
    private val navigator: Navigator,
    private val repository: ArtworkRepository = ArtworkRepositoryImpl(),
    private val settingsStore: AppSettingsStore = AppSettingsStore(InMemoryKeyValueStore()),
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ArtworkDetailUiState(
            favoriteIds = settingsStore.favoriteIds.value,
            state = ArtworkDetailState.Loading,
        )
    )
    val uiState: StateFlow<ArtworkDetailUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        observeFavorites()
        loadDetails()
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            settingsStore.favoriteIds.collect { ids ->
                _uiState.update { it.copy(favoriteIds = ids) }
            }
        }
    }

    private fun loadDetails() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(state = ArtworkDetailState.Loading) }
            try {
                val details = repository.getArtworkDetails(artworkId)
                _uiState.update {
                    it.copy(
                        state = ArtworkDetailState.Content(
                            artwork = details.artwork,
                            relatedArtworks = details.related,
                            isOffline = details.isFromCache,
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        state = ArtworkDetailState.Error(
                            e.message ?: "Failed to load artwork details"
                        )
                    )
                }
            }
        }
    }

    fun onIntent(intent: ArtworkDetailIntent) {
        when (intent) {
            is ArtworkDetailIntent.RelatedArtworkClicked ->
                navigator.addToBackStack(Screen.Detail(intent.id))

            is ArtworkDetailIntent.ToggleFavorite -> settingsStore.toggleFavorite(intent.id)

            is ArtworkDetailIntent.Retry -> loadDetails()
        }
    }
}
