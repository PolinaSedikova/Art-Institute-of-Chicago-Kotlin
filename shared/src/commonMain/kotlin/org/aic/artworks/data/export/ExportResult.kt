package org.aic.artworks.data.export

/**
 * Результат экспорта файла.
 *
 * Платформы отличаются не только способом записи, но и тем, что можно показать
 * пользователю: на Desktop/Android есть путь к файлу, в браузере — только факт
 * скачивания.
 */
sealed interface ExportResult {
    /** Файл сохранён по пути [path]. */
    data class SavedTo(val path: String) : ExportResult

    /** Файл отдан браузеру на скачивание. */
    data object Downloaded : ExportResult

    /** На платформе нет способа сохранить файл. */
    data object NotSupported : ExportResult

    /** Экспортировать нечего: список избранного пуст. */
    data object NoData : ExportResult

    /** Запись не удалась: нет доступа, нет места и т.п. */
    data class Failed(val reason: String) : ExportResult
}
