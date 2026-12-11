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
import org.aic.artworks.domain.repository.ArtworkRepository
import org.aic.artworks.presentation.navigation.Navigator
import org.aic.artworks.presentation.navigation.Screen

class ArtworkDetailViewModel(
    private val artworkId: Int,
    private val navigator: Navigator,
    private val repository: ArtworkRepository = ArtworkRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ArtworkDetailUiState(isLoading = true))
    val uiState: StateFlow<ArtworkDetailUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadDetails()
    }

    private fun loadDetails() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val artwork = repository.getArtwork(artworkId)
                val related = repository.getRelatedArtworks(artworkId)
                _uiState.update {
                    it.copy(
                        artwork = artwork,
                        relatedArtworks = related,
                        isLoading = false,
                        error = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Failed to load artwork details"
                    )
                }
            }
        }
    }

    fun onIntent(intent: ArtworkDetailIntent) {
        when (intent) {
            is ArtworkDetailIntent.RelatedArtworkClicked ->
                navigator.addToBackStack(Screen.Detail(intent.id))

            is ArtworkDetailIntent.Retry -> loadDetails()
        }
    }
}
