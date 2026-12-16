package org.aic.artworks.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class Artwork(
    val id: Int,
    val title: String,
    val artistDisplay: String,
    val dateDisplay: String,
    val mediumDisplay: String,
    val imageId: String,
    val artistId: Int? = null,
    val department: String = "",
    val placeOfOrigin: String = "",
    val style: String = "",
    val classification: String = "",
)
