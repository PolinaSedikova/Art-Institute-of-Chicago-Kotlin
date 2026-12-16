package org.aic.artworks.data.network

internal const val AIC_USER_AGENT = "ArtInstituteChicagoKMP/1.0 (student project)"

/** Базовый URL IIIF-сервиса изображений (пустой — изображения отключены). */
expect val iiifBaseUrl: String

/** Заголовки, которые нужно добавить в запросы за изображениями на этой платформе. */
expect val imageRequestHeaders: Map<String, String>
