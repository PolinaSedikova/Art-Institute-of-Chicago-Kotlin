package org.aic.artworks.data.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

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
 * Клиент для загрузки изображений. AIC (IIIF) отдаёт 403 без `Referer: artic.edu`
 * или `AIC-User-Agent`. На Android/Desktop ставим заголовок, на Web — ничего:
 * там заголовок вызвал бы preflight, а нужный Referer браузер отправляет сам.
 */
fun createImageHttpClient(): HttpClient = createHttpClient().config {
    defaultRequest {
        imageRequestHeaders.forEach { (name, value) -> header(name, value) }
    }
}
