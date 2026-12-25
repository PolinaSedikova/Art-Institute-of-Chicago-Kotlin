package org.aic.artworks.data.storage

/**
 * Собственное key-value хранилище приложения.
 *
 * Требование вехи В3: никаких SQLDelight и БД. Нужны только ключ -> строка, поэтому
 * интерфейс держится минимальным, а платформенная разница уходит в `expect`/`actual`.
 */
interface KeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}

/**
 * Хранилище в памяти. Используется в тестах, в Preview и как безопасный fallback,
 * когда платформенное хранилище ещё/уже недоступно.
 */
class InMemoryKeyValueStore : KeyValueStore {
    private val values = mutableMapOf<String, String>()

    override fun getString(key: String): String? = values[key]

    override fun putString(key: String, value: String) {
        values[key] = value
    }

    override fun remove(key: String) {
        values.remove(key)
    }
}

/**
 * Фабрика платформенного хранилища.
 *
 * actual есть у каждого объявленного таргета: Android (SharedPreferences),
 * Desktop JVM (файлы на диске) и Web/WasmJS (localStorage).
 */
expect fun createKeyValueStore(): KeyValueStore
