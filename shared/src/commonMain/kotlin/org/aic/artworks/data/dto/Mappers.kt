package org.aic.artworks.data.dto

import org.aic.artworks.domain.model.Artwork

// В API художник часто приходит как "Georgia O'Keeffe (American, 1887–1986)"
// или "James McNeill Whistler\nAmerican, 1834-1903" — оставляем только имя.
private val ARTIST_PARENS = Regex("\\s*\\([^)]*\\)\\s*$")

fun cleanArtistName(raw: String?): String =
    raw.orEmpty()
        .substringBefore('\n')
        .replace(ARTIST_PARENS, "")
        .trim()

fun ArtworkDto.toModel(): Artwork = Artwork(
    id = requireNotNull(id) { "Artwork id is missing in API response" },
    title = title?.takeIf { it.isNotBlank() } ?: "Untitled",
    artistDisplay = cleanArtistName(artistDisplay).ifBlank { "Unknown artist" },
    artistId = artistId,
    dateDisplay = dateDisplay.orEmpty(),
    mediumDisplay = mediumDisplay.orEmpty(),
    imageId = imageId.orEmpty(),
    department = department.orEmpty(),
    placeOfOrigin = placeOfOrigin.orEmpty(),
    style = style.orEmpty(),
    classification = classification.orEmpty(),
)

fun ArtworkDto.toModelOrNull(): Artwork? = runCatching { toModel() }.getOrNull()
