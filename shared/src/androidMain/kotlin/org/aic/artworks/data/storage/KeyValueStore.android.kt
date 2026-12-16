package org.aic.artworks.data.storage

import android.content.Context
import android.content.SharedPreferences

/**
 * Мостик между Android-контекстом и `expect`-фабрикой.
 *
 * `createKeyValueStore()` вызывается из common-кода, где контекста нет, поэтому
 * `ApplicationContext` кладётся сюда в `MainActivity.onCreate` до первого кадра.
 * Если контекст так и не пришёл (Preview, unit-тесты) — работаем в памяти.
 */
object AndroidStorageHolder {
    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    internal fun contextOrNull(): Context? = appContext
}

private class AndroidKeyValueStore(
    private val prefs: SharedPreferences
) : KeyValueStore {

    override fun getString(key: String): String? = try {
        prefs.getString(key, null)
    } catch (_: Exception) {
        null
    }

    override fun putString(key: String, value: String) {
        try {
            prefs.edit().putString(key, value).apply()
        } catch (_: Exception) {
            // Хранилище недоступно — данные просто не переживут перезапуск.
        }
    }

    override fun remove(key: String) {
        try {
            prefs.edit().remove(key).apply()
        } catch (_: Exception) {
        }
    }
}

private const val PREFS_NAME = "art_institute_prefs"

actual fun createKeyValueStore(): KeyValueStore {
    val context = AndroidStorageHolder.contextOrNull() ?: return InMemoryKeyValueStore()
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return AndroidKeyValueStore(prefs)
}
