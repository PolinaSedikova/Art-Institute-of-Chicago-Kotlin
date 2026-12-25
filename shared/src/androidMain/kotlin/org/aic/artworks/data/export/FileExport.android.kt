package org.aic.artworks.data.export

import android.os.Environment
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.aic.artworks.data.storage.AndroidStorageHolder

/**
 * Пишем в app-specific external Downloads: путь виден пользователю, а разрешения
 * на запись (READ/WRITE_EXTERNAL_STORAGE) не нужны начиная с Android 4.4.
 */
actual suspend fun exportTextFile(fileName: String, content: String): ExportResult =
    withContext(Dispatchers.IO) {
        try {
            val context = AndroidStorageHolder.contextOrNull()
                ?: return@withContext ExportResult.NotSupported

            val directory = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: context.filesDir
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
