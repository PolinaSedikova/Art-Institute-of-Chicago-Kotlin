package org.aic.artworks.presentation.navigation

import androidx.navigation3.runtime.NavKey

sealed interface Screen : NavKey {
    data object List : Screen
    data class Detail(val artworkId: Int) : Screen
}
