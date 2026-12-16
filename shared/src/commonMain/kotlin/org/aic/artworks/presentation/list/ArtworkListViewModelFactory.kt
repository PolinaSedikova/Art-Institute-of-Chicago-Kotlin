package org.aic.artworks.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import kotlin.reflect.KClass
import org.aic.artworks.data.storage.AppSettingsStore
import org.aic.artworks.domain.repository.ArtworkRepository
import org.aic.artworks.presentation.navigation.Navigator

class ArtworkListViewModelFactory(
    private val navigator: Navigator,
    private val repository: ArtworkRepository,
    private val settingsStore: AppSettingsStore,
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T {
        @Suppress("UNCHECKED_CAST")
        return ArtworkListViewModel(
            navigator = navigator,
            repository = repository,
            settingsStore = settingsStore,
        ) as T
    }
}
