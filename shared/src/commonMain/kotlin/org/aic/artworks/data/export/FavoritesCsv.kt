package org.aic.artworks.data.export

import org.aic.artworks.domain.model.Artwork

/**
 * CSV с избранными работами.
 *
 * Берём понятные поля домена (не сырой ответ API), чтобы файл открывался
 * в таблицах без лишних служебных колонок.
 */
fun buildFavoritesCsv(artworks: List<Artwork>): String {
    val header = listOf(
        "id",
        "title",
        "artist",
        "date",
        "medium",
        "department",
        "place_of_origin",
        "style",
        "classification",
    )

    return buildString {
        appendLine(header.joinToString(","))
        for (artwork in artworks) {
            appendLine(
                listOf(
                    artwork.id.toString(),
                    artwork.title,
                    artwork.artistDisplay,
                    artwork.dateDisplay,
                    artwork.mediumDisplay,
                    artwork.department,
                    artwork.placeOfOrigin,
                    artwork.style,
                    artwork.classification,
                ).joinToString(",") { escapeCsv(it) }
            )
        }
    }
}

private fun escapeCsv(value: String): String {
    val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
    if (!needsQuotes) return value

    return buildString {
        append('"')
        for (ch in value) {
            if (ch == '"') append('"')
            append(ch)
        }
        append('"')
    }
}
