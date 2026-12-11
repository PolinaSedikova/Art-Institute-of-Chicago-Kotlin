package org.aic.artworks.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.aic.artworks.domain.repository.ArtworkRepository

class ArtworkDetailViewModel(
    private val artworkId: Int,
    private val repository: ArtworkRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ArtworkDetailUiState(isLoading = true))
    val uiState: StateFlow<ArtworkDetailUiState> = _uiState.asStateFlow()

    init {
        loadArtworkDetails()
    }

    fun loadArtworkDetails() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                val item = repository.getArtwork(artworkId)
                val related = repository.getRelatedArtworks(artworkId)
                _uiState.update {
                    it.copy(
                        artwork = item,
                        relatedArtworks = related,
                        isLoading = false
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
}
