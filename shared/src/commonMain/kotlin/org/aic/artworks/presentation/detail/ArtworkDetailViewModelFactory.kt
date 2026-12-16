package org.aic.artworks.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import kotlin.reflect.KClass
import org.aic.artworks.data.storage.AppSettingsStore
import org.aic.artworks.domain.repository.ArtworkRepository
import org.aic.artworks.presentation.navigation.Navigator

class ArtworkDetailViewModelFactory(
    private val navigator: Navigator,
    private val repository: ArtworkRepository,
    private val settingsStore: AppSettingsStore,
) : ViewModelProvider.Factory {

    companion object {
        val ARTWORK_ID_KEY = object : CreationExtras.Key<Int> {}

        fun extrasFor(id: Int): CreationExtras =
            MutableCreationExtras().apply { set(ARTWORK_ID_KEY, id) }
    }

    override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T {
        val id = checkNotNull(extras[ARTWORK_ID_KEY]) {
            "Artwork ID was not provided in CreationExtras"
        }
        @Suppress("UNCHECKED_CAST")
        return ArtworkDetailViewModel(
            artworkId = id,
            navigator = navigator,
            repository = repository,
            settingsStore = settingsStore,
        ) as T
    }
}
