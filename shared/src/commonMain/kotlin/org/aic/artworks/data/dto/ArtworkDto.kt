package org.aic.artworks.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ArtworkDto(
    val id: Int? = null,
    val title: String? = null,
    @SerialName("artist_display") val artistDisplay: String? = null,
    @SerialName("artist_id") val artistId: Int? = null,
    @SerialName("date_display") val dateDisplay: String? = null,
    @SerialName("medium_display") val mediumDisplay: String? = null,
    @SerialName("image_id") val imageId: String? = null,
    @SerialName("department_title") val department: String? = null,
    @SerialName("place_of_origin") val placeOfOrigin: String? = null,
    @SerialName("style_title") val style: String? = null,
    @SerialName("classification_title") val classification: String? = null,
)
