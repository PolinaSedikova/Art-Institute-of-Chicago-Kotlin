package org.aic.artworks.domain.model

import androidx.compose.runtime.Immutable

/**
 * Страница каталога вместе с признаком «данные из офлайн-кэша».
 *
 * Флаг нужен экрану, чтобы показать баннер и запретить бесконечную подгрузку,
 * которой в офлайне всё равно не будет.
 */
@Immutable
data class ArtworksPage(
    val items: List<Artwork>,
    val isFromCache: Boolean = false,
)
