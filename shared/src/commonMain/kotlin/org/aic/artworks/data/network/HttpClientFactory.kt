package org.aic.artworks.data.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

private const val AIC_USER_AGENT = "ArtInstituteChicagoKMP/1.0 (student project)"

fun createHttpClient(
    engine: HttpClientEngine = createHttpClientEngine()
): HttpClient = HttpClient(engine) {
    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true
                isLenient = true
                explicitNulls = false
            }
        )
    }
}

/**
 * Клиент для загрузки изображений: IIIF у AIC отдаёт 403 без `Referer: artic.edu`
 * или `AIC-User-Agent`. На Web Referer подставить нельзя, поэтому используем заголовок.
 */
fun createImageHttpClient(): HttpClient = createHttpClient().config {
    defaultRequest {
        header("AIC-User-Agent", AIC_USER_AGENT)
    }
}
