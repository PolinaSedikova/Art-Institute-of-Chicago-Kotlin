package org.aic.artworks.presentation.list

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

class ArtworkListViewModel(
    private val navigator: Navigator,
    private val repository: ArtworkRepository = ArtworkRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ArtworkListUiState(isLoading = true))
    val uiState: StateFlow<ArtworkListUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null
    private var currentPage = 0
    private val pageSize = 20

    init {
        search(filter = null)
    }

    private fun search(filter: String?) {
        searchJob?.cancel()
        loadMoreJob?.cancel()
        currentPage = 0
        searchJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    isLoadingMore = false,
                    errorMessage = null,
                    canLoadMore = true
                )
            }
            try {
                val artworks = repository.getArtworks(filter, page = 0, pageSize = pageSize)
                _uiState.update {
                    it.copy(
                        artworks = artworks,
                        isLoading = false,
                        errorMessage = null,
                        canLoadMore = artworks.isNotEmpty()
                    )
                }
            } catch (e: CancellationException) {
                // Отмена — не ошибка: пробрасываем, иначе корутина не отменится.
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Failed to load artworks",
                        canLoadMore = false
                    )
                }
            }
        }
    }

    private fun loadMore() {
        val currentState = _uiState.value
        if (currentState.isLoading || currentState.isLoadingMore || !currentState.canLoadMore) {
            return
        }

        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val nextPage = currentPage + 1
            try {
                val newArtworks = repository.getArtworks(
                    currentState.query,
                    page = nextPage,
                    pageSize = pageSize
                )
                currentPage = nextPage
                _uiState.update { state ->
                    val existingIds = state.artworks.map { it.id }.toSet()
                    state.copy(
                        artworks = state.artworks + newArtworks.filter { it.id !in existingIds },
                        isLoadingMore = false,
                        canLoadMore = newArtworks.isNotEmpty()
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoadingMore = false) }
            }
        }
    }

    fun onIntent(intent: ArtworkListIntent) {
        when (intent) {
            is ArtworkListIntent.CardClicked ->
                navigator.addToBackStack(Screen.Detail(intent.id))

            is ArtworkListIntent.QueryChanged -> {
                _uiState.update { it.copy(query = intent.query) }
                search(filter = intent.query)
            }

            is ArtworkListIntent.LoadMore -> loadMore()

            is ArtworkListIntent.Retry -> search(filter = _uiState.value.query)
        }
    }
}
