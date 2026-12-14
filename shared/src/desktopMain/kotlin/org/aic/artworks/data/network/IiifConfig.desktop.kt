package org.aic.artworks.data.network

import org.aic.artworks.BuildConfig

actual val iiifBaseUrl: String = BuildConfig.IIIF_URL

actual val imageRequestHeaders: Map<String, String> =
    mapOf("AIC-User-Agent" to AIC_USER_AGENT)
