package org.aic.artworks.data.storage

import java.io.File

/**
 * Файловое хранилище для Desktop JVM: один ключ — один UTF-8 файл.
 *
 * Имя файла — hex от ключа, чтобы ключ с любыми символами оставался валидным
 * именем и не давал коллизий в Windows/macOS/Linux.
 */
private class DesktopKeyValueStore(
    private val storageDir: File = File(System.getProperty("user.home"), ".artinstitute/storage")
) : KeyValueStore {

    private val lock = Any()

    override fun getString(key: String): String? = synchronized(lock) {
        try {
            val file = fileForKey(key)
            if (!file.exists()) return null
            file.readText(Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    override fun putString(key: String, value: String) = synchronized(lock) {
        try {
            if (!storageDir.exists()) {
                storageDir.mkdirs()
            }
            fileForKey(key).writeText(value, Charsets.UTF_8)
        } catch (_: Exception) {
            // Диск недоступен — приложение продолжает работать без персистентности.
        }
        Unit
    }

    override fun remove(key: String) = synchronized(lock) {
        try {
            val file = fileForKey(key)
            if (file.exists()) {
                file.delete()
            }
        } catch (_: Exception) {
        }
        Unit
    }

    private fun fileForKey(key: String): File {
        val hexKey = key.encodeToByteArray().joinToString("") { byte ->
            byte.toUByte().toString(16).padStart(2, '0')
        }
        return File(storageDir, "$hexKey.dat")
    }
}

actual fun createKeyValueStore(): KeyValueStore = DesktopKeyValueStore()
