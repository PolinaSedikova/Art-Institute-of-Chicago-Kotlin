package org.aic.artworks.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.aic.artworks.data.repository.ArtworkRepositoryImpl
import org.aic.artworks.data.storage.AppSettingsStore
import org.aic.artworks.data.storage.InMemoryKeyValueStore
import org.aic.artworks.domain.repository.ArtworkRepository
import org.aic.artworks.presentation.navigation.Navigator
import org.aic.artworks.presentation.navigation.Screen

class ArtworkListViewModel(
    private val navigator: Navigator,
    private val repository: ArtworkRepository = ArtworkRepositoryImpl(),
    private val settingsStore: AppSettingsStore = AppSettingsStore(InMemoryKeyValueStore()),
) : ViewModel() {

    private val initialQuery = settingsStore.getLastQuery()
    private val initialFavoritesOnly = settingsStore.isFavoritesOnly()

    private val _uiState = MutableStateFlow(
        ArtworkListUiState(
            query = initialQuery,
            favoritesOnly = initialFavoritesOnly,
            favoriteIds = settingsStore.favoriteIds.value,
            state = ArtworkListState.Loading,
        )
    )
    val uiState: StateFlow<ArtworkListUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null
    private var currentPage = 0
    private val pageSize = 20

    init {
        observeFavorites()
        loadInitialOrSearch(query = initialQuery, favoritesOnly = initialFavoritesOnly)
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            // Первое значение уже пришло в initialState: без drop(1) будет лишний запрос.
            settingsStore.favoriteIds.drop(1).collect { ids ->
                _uiState.update { it.copy(favoriteIds = ids) }
                if (_uiState.value.favoritesOnly) {
                    loadFavorites(_uiState.value.query)
                }
            }
        }
    }

    private fun loadInitialOrSearch(query: String?, favoritesOnly: Boolean) {
        if (favoritesOnly) {
            loadFavorites(query)
        } else {
            search(query)
        }
    }

    private fun loadFavorites(filter: String?) {
        searchJob?.cancel()
        loadMoreJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(state = ArtworkListState.Loading) }
            try {
                val favoriteIds = settingsStore.favoriteIds.value
                val artworks = repository.getCachedArtworksByIds(favoriteIds, filter)
                _uiState.update {
                    it.copy(
                        state = ArtworkListState.Content(
                            artworks = artworks,
                            isOffline = false,
                            isLoadingMore = false,
                            canLoadMore = false,
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        state = ArtworkListState.Error(
                            e.message ?: "Failed to load favorites"
                        )
                    )
                }
            }
        }
    }

    private fun search(filter: String?) {
        searchJob?.cancel()
        loadMoreJob?.cancel()
        currentPage = 0
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(state = ArtworkListState.Loading) }
            try {
                val page = repository.getArtworks(filter, page = 0, pageSize = pageSize)
                _uiState.update {
                    it.copy(
                        state = ArtworkListState.Content(
                            artworks = page.items,
                            isOffline = page.isFromCache,
                            isLoadingMore = false,
                            canLoadMore = !page.isFromCache && page.items.isNotEmpty(),
                        )
                    )
                }
            } catch (e: CancellationException) {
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
        if (currentState.favoritesOnly || content.isLoadingMore || !content.canLoadMore) {
            return
        }

        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            updateContent { it.copy(isLoadingMore = true) }
            val nextPage = currentPage + 1
            try {
                val page = repository.getArtworks(
                    currentState.query,
                    page = nextPage,
                    pageSize = pageSize,
                )
                currentPage = nextPage
                updateContent { state ->
                    val existingIds = state.artworks.map { it.id }.toSet()
                    state.copy(
                        artworks = state.artworks + page.items.filter { it.id !in existingIds },
                        isLoadingMore = false,
                        isOffline = page.isFromCache,
                        canLoadMore = !page.isFromCache && page.items.isNotEmpty(),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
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
                settingsStore.setLastQuery(intent.query)
                _uiState.update { it.copy(query = intent.query) }
                loadInitialOrSearch(
                    query = intent.query,
                    favoritesOnly = _uiState.value.favoritesOnly,
                )
            }

            is ArtworkListIntent.ToggleFavorite -> settingsStore.toggleFavorite(intent.id)

            is ArtworkListIntent.SetFavoritesOnly -> {
                if (_uiState.value.favoritesOnly != intent.enabled) {
                    settingsStore.setFavoritesOnly(intent.enabled)
                    _uiState.update { it.copy(favoritesOnly = intent.enabled) }
                    loadInitialOrSearch(
                        query = _uiState.value.query,
                        favoritesOnly = intent.enabled,
                    )
                }
            }

            is ArtworkListIntent.LoadMore -> loadMore()

            is ArtworkListIntent.Retry ->
                loadInitialOrSearch(
                    query = _uiState.value.query,
                    favoritesOnly = _uiState.value.favoritesOnly,
                )
        }
    }
}
