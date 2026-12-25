package org.aic.artworks.data.dto

import kotlinx.serialization.Serializable
import org.aic.artworks.domain.model.Artwork

/**
 * Модель офлайн-кэша, отдельная от модели ответа API и от домена.
 *
 * Домен не помечается `@Serializable`, чтобы формат хранения можно было менять
 * независимо от контракта API и от UI.
 */
@Serializable
data class CachedArtworkDto(
    val id: Int,
    val title: String,
    val artistDisplay: String,
    val artistId: Int? = null,
    val dateDisplay: String = "",
    val mediumDisplay: String = "",
    val imageId: String = "",
    val department: String = "",
    val placeOfOrigin: String = "",
    val style: String = "",
    val classification: String = "",
)

fun Artwork.toCachedDto(): CachedArtworkDto = CachedArtworkDto(
    id = id,
    title = title,
    artistDisplay = artistDisplay,
    artistId = artistId,
    dateDisplay = dateDisplay,
    mediumDisplay = mediumDisplay,
    imageId = imageId,
    department = department,
    placeOfOrigin = placeOfOrigin,
    style = style,
    classification = classification,
)

fun CachedArtworkDto.toDomain(): Artwork = Artwork(
    id = id,
    title = title,
    artistDisplay = artistDisplay,
    artistId = artistId,
    dateDisplay = dateDisplay,
    mediumDisplay = mediumDisplay,
    imageId = imageId,
    department = department,
    placeOfOrigin = placeOfOrigin,
    style = style,
    classification = classification,
)
