package org.aic.artworks.data.export

/** Имя файла, в который складывается избранное. */
const val FAVORITES_FILE_NAME = "art_institute_favorites.csv"

/**
 * Сохранить текстовый файл средствами платформы.
 *
 * actual у каждого таргета:
 * - Android — файл в app-specific Downloads (без разрешений);
 * - Desktop JVM — файл в `~/.artinstitute/exports`;
 * - Web/WasmJS — скачивание через Blob и `<a download>`.
 */
expect suspend fun exportTextFile(fileName: String, content: String): ExportResult
