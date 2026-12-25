package org.aic.artworks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import kotlin.reflect.KClass
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.aic.artworks.data.export.ExportResult
import org.aic.artworks.data.export.FAVORITES_FILE_NAME
import org.aic.artworks.data.export.buildFavoritesCsv
import org.aic.artworks.data.export.exportTextFile
import org.aic.artworks.data.repository.ArtworkRepositoryImpl
import org.aic.artworks.data.storage.AppSettingsStore
import org.aic.artworks.data.storage.createKeyValueStore
import org.aic.artworks.domain.repository.ArtworkRepository
import org.aic.artworks.localization.AppLanguage
import org.aic.artworks.presentation.detail.ArtworkDetailViewModelFactory
import org.aic.artworks.presentation.list.ArtworkListViewModelFactory
import org.aic.artworks.presentation.navigation.Navigator

/**
 * Сессия приложения: единственное место, где создаются хранилище, настройки,
 * репозиторий и навигатор.
 *
 * Репозиторий должен быть один на процесс, иначе кэш и избранное разъедутся
 * между экранами.
 */
class AppSessionViewModel : ViewModel() {

    val keyValueStore = createKeyValueStore()
    val settingsStore = AppSettingsStore(keyValueStore)
    val repository: ArtworkRepository = ArtworkRepositoryImpl(
        keyValueStore = keyValueStore,
        settingsStore = settingsStore,
    )
    val navigator = Navigator()

    val listViewModelFactory =
        ArtworkListViewModelFactory(navigator, repository, settingsStore)
    val detailViewModelFactory =
        ArtworkDetailViewModelFactory(navigator, repository, settingsStore)

    /** `null` — тема не выбрана, следуем системной. */
    private val _darkThemeOverride = MutableStateFlow(settingsStore.getDarkThemeOverride())
    val darkThemeOverride: StateFlow<Boolean?> = _darkThemeOverride.asStateFlow()

    private val _language = MutableStateFlow(settingsStore.getLanguage(AppLanguage.RU))
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _exportResult = MutableStateFlow<ExportResult?>(null)
    val exportResult: StateFlow<ExportResult?> = _exportResult.asStateFlow()

    fun toggleDarkTheme(currentlyDark: Boolean) {
        val next = !currentlyDark
        settingsStore.setDarkTheme(next)
        _darkThemeOverride.value = next
    }

    fun toggleLanguage() {
        val next = _language.value.next()
        settingsStore.setLanguage(next)
        _language.value = next
    }

    /**
     * Экспорт избранного в CSV. Платформенная часть (файл или скачивание)
     * спрятана за expect/actual, здесь остаётся только сценарий.
     */
    fun exportFavorites() {
        if (_isExporting.value) return
        _isExporting.value = true
        _exportResult.value = null

        viewModelScope.launch {
            try {
                val favoriteIds = settingsStore.favoriteIds.value
                if (favoriteIds.isEmpty()) {
                    _exportResult.value = ExportResult.NoData
                    return@launch
                }

                val artworks = repository
                    .getCachedArtworksByIds(favoriteIds)
                    .sortedBy { it.id }

                if (artworks.isEmpty()) {
                    _exportResult.value = ExportResult.NoData
                    return@launch
                }

                _exportResult.value = exportTextFile(
                    fileName = FAVORITES_FILE_NAME,
                    content = buildFavoritesCsv(artworks),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _exportResult.value = ExportResult.Failed(e.message ?: "unknown error")
            } finally {
                _isExporting.value = false
            }
        }
    }

    /** Показ результата одноразовый: после snackbar его нужно сбросить. */
    fun consumeExportResult() {
        _exportResult.value = null
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(
                modelClass: KClass<T>,
                extras: CreationExtras,
            ): T = AppSessionViewModel() as T
        }
    }
}
