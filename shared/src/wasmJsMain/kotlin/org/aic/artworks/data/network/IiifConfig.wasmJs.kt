package org.aic.artworks.data.network

import kotlinx.browser.window
import org.aic.artworks.BuildConfig

private fun isLocalhost(): Boolean =
    window.location.hostname in setOf("localhost", "127.0.0.1", "::1", "[::1]")

// На localhost браузер присылает Referer: localhost, и AIC отдаёт 403.
// На 127.0.0.2 / LAN / домене Referer непустой и не localhost — картинки работают.
actual val iiifBaseUrl: String
    get() = if (isLocalhost()) "" else BuildConfig.IIIF_URL

// В браузере нельзя ставить AIC-User-Agent: он не входит в CORS-список и вызывает
// заблокированный preflight. Там достаточно обычного Referer.
actual val imageRequestHeaders: Map<String, String> = emptyMap()
