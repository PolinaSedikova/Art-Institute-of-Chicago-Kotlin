package org.aic.artworks.data.export

import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Desktop JVM: кладём файл в домашнюю папку приложения и возвращаем путь,
 * чтобы экран мог показать его пользователю.
 */
actual suspend fun exportTextFile(fileName: String, content: String): ExportResult =
    withContext(Dispatchers.IO) {
        try {
            val directory = File(System.getProperty("user.home"), ".artinstitute/exports")
            if (!directory.exists()) {
                directory.mkdirs()
            }

            val file = File(directory, fileName)
            file.writeText(content, Charsets.UTF_8)
            ExportResult.SavedTo(file.absolutePath)
        } catch (e: Exception) {
            ExportResult.Failed(e.message ?: "unknown error")
        }
    }
