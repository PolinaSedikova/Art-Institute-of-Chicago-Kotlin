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

    private val _uiState = MutableStateFlow(ArtworkListUiState())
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
            _uiState.update { it.copy(state = ArtworkListState.Loading) }
            try {
                val artworks = repository.getArtworks(filter, page = 0, pageSize = pageSize)
                _uiState.update {
                    it.copy(
                        state = ArtworkListState.Content(
                            artworks = artworks,
                            isLoadingMore = false,
                            canLoadMore = artworks.isNotEmpty()
                        )
                    )
                }
            } catch (e: CancellationException) {
                // Отмена — не ошибка: пробрасываем, иначе корутина не отменится.
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        state = ArtworkListState.Error(
                            e.message ?: "Failed to load artworks"
                        )
                    )
                }
            }
        }
    }

    private fun loadMore() {
        val currentState = _uiState.value
        val content = currentState.state as? ArtworkListState.Content ?: return
        if (content.isLoadingMore || !content.canLoadMore) {
            return
        }

        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            updateContent { it.copy(isLoadingMore = true) }
            val nextPage = currentPage + 1
            try {
                val newArtworks = repository.getArtworks(
                    currentState.query,
                    page = nextPage,
                    pageSize = pageSize
                )
                currentPage = nextPage
                updateContent { state ->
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
                updateContent { it.copy(isLoadingMore = false) }
            }
        }
    }

    private fun updateContent(
        transform: (ArtworkListState.Content) -> ArtworkListState.Content
    ) {
        _uiState.update { uiState ->
            val content = uiState.state
            if (content is ArtworkListState.Content) {
                uiState.copy(state = transform(content))
            } else {
                uiState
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
