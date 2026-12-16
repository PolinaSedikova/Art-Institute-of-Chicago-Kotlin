package org.aic.artworks.data.storage

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.aic.artworks.localization.AppLanguage

/**
 * Все пользовательские настройки поверх [KeyValueStore].
 *
 * Правила вехи В3:
 * - никаких миграций формата: битое/чужое значение считается отсутствующим;
 * - любое чтение в `try/catch`, чтобы повреждённое хранилище не роняло старт.
 */
class AppSettingsStore(
    private val store: KeyValueStore
) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val _favoriteIds = MutableStateFlow(loadFavoriteIds())

    /** Избранные работы. `StateFlow`, чтобы UI и репозиторий видели изменения сразу. */
    val favoriteIds: StateFlow<Set<Int>> = _favoriteIds.asStateFlow()

    /** `null` — пользователь ещё не выбирал тему, следуем системной. */
    fun getDarkThemeOverride(): Boolean? = readBoolean(KEY_DARK_THEME)

    fun setDarkTheme(enabled: Boolean) {
        store.putString(KEY_DARK_THEME, enabled.toString())
    }

    fun getLanguage(default: AppLanguage): AppLanguage {
        val code = try {
            store.getString(KEY_LANGUAGE)
        } catch (_: Exception) {
            null
        }
        return AppLanguage.fromCode(code) ?: default
    }

    fun setLanguage(language: AppLanguage) {
        store.putString(KEY_LANGUAGE, language.code)
    }

    fun getLastQuery(): String = try {
        store.getString(KEY_LAST_QUERY).orEmpty()
    } catch (_: Exception) {
        ""
    }

    fun setLastQuery(query: String) {
        store.putString(KEY_LAST_QUERY, query)
    }

    fun isFavoritesOnly(): Boolean = readBoolean(KEY_FAVORITES_ONLY) ?: false

    fun setFavoritesOnly(enabled: Boolean) {
        store.putString(KEY_FAVORITES_ONLY, enabled.toString())
    }

    fun toggleFavorite(id: Int) {
        _favoriteIds.update { current ->
            val updated = if (id in current) current - id else current + id
            saveFavoriteIds(updated)
            updated
        }
    }

    fun isFavorite(id: Int): Boolean = id in _favoriteIds.value

    private fun readBoolean(key: String): Boolean? = try {
        store.getString(key)?.toBooleanStrictOrNull()
    } catch (_: Exception) {
        null
    }

    private fun loadFavoriteIds(): Set<Int> = try {
        val raw = store.getString(KEY_FAVORITE_IDS) ?: return emptySet()
        json.decodeFromString<List<Int>>(raw).toSet()
    } catch (_: Exception) {
        emptySet()
    }

    private fun saveFavoriteIds(ids: Set<Int>) {
        try {
            store.putString(KEY_FAVORITE_IDS, json.encodeToString(ids.toList()))
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val KEY_DARK_THEME = "pref_dark_theme"
        private const val KEY_LANGUAGE = "pref_language"
        private const val KEY_LAST_QUERY = "pref_last_query"
        private const val KEY_FAVORITES_ONLY = "pref_favorites_only"
        private const val KEY_FAVORITE_IDS = "pref_favorite_ids"
    }
}
