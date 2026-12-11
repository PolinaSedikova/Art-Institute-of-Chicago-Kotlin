package org.aic.artworks.data.repository

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import org.aic.artworks.BuildConfig
import org.aic.artworks.data.dto.ArtworkResponseDto
import org.aic.artworks.data.dto.ArtworksResponseDto
import org.aic.artworks.data.dto.toModel
import org.aic.artworks.data.dto.toModelOrNull
import org.aic.artworks.data.network.createHttpClient
import org.aic.artworks.domain.model.Artwork
import org.aic.artworks.domain.repository.ArtworkRepository

private const val FIELDS =
    "id,title,artist_display,date_display,medium_display,image_id," +
        "department_title,place_of_origin,style_title,classification_title"

private val ARTWORK_ID_REGEX = Regex("^\\d+$")

// Кураторская подборка для первого экрана (те же работы, что в моках).
private val DEFAULT_ARTWORK_IDS = listOf(
    27992, 111628, 6565, 16568, 28067, 27998, 87479, 14620, 26704, 25997, 28560, 117266,
    81539, 64818, 9483, 22939, 60548, 80607, 79200, 4272, 24645, 14572,
)

class ArtworkRepositoryImpl(
    private val client: HttpClient = createHttpClient(),
    private val apiUrl: String = BuildConfig.API_URL,
    private val mockFallback: List<Artwork>? = null,
) : ArtworkRepository {

    private val cache = mutableMapOf<Int, Artwork>()
    private val mutex = Mutex()

    override suspend fun getArtworks(
        query: String?,
        page: Int,
        pageSize: Int,
    ): List<Artwork> = withContext(Dispatchers.Default) {
        val trimmed = query?.trim()

        // Поиск по числовому id отдаёт одну работу — дальше страниц нет.
        if (!trimmed.isNullOrBlank() && ARTWORK_ID_REGEX.matches(trimmed) && page > 0) {
            return@withContext emptyList()
        }

        try {
            fetchPage(trimmed, page, pageSize).data.map { it.toModel() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val fallback = mockFallback ?: throw e
            fallbackPage(fallback, trimmed, page, pageSize)
        }
    }

    override suspend fun getArtwork(id: Int): Artwork = withContext(Dispatchers.Default) {
        mutex.withLock { cache[id] }?.let { return@withContext it }

        try {
            val artwork = client.get("$apiUrl/artworks/$id") {
                parameter("fields", FIELDS)
            }
                .body<ArtworkResponseDto>()
                .data
                ?.toModel()
                ?: error("Artwork $id not found")

            mutex.withLock { cache[id] = artwork }
            artwork
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            mockFallback?.firstOrNull { it.id == id } ?: throw e
        }
    }

    override suspend fun getRelatedArtworks(id: Int): List<Artwork> =
        withContext(Dispatchers.Default) {
            val current = getArtwork(id)
            if (current.artistDisplay.isBlank() || current.artistDisplay == "Unknown artist") {
                return@withContext emptyList()
            }

            try {
                fetchPage(query = current.artistDisplay, page = 0, pageSize = 100).data
                    .mapNotNull { it.toModelOrNull() }
                    .filter {
                        it.id != id &&
                            it.artistDisplay.equals(current.artistDisplay, ignoreCase = true)
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fallback = mockFallback ?: throw e
                fallback.filter {
                    it.id != id &&
                        it.artistDisplay.equals(current.artistDisplay, ignoreCase = true)
                }
            }
        }

    private suspend fun fetchPage(
        query: String?,
        page: Int,
        pageSize: Int,
    ): ArtworksResponseDto = when {
        query.isNullOrBlank() && page == 0 -> client.get("$apiUrl/artworks") {
            parameter("ids", DEFAULT_ARTWORK_IDS.joinToString(","))
            parameter("fields", FIELDS)
        }.body()

        query.isNullOrBlank() -> client.get("$apiUrl/artworks") {
            parameter("page", page + 1)
            parameter("limit", pageSize)
            parameter("fields", FIELDS)
        }.body()

        ARTWORK_ID_REGEX.matches(query) -> client.get("$apiUrl/artworks") {
            parameter("ids", query)
            parameter("fields", FIELDS)
        }.body()

        else -> client.get("$apiUrl/artworks/search") {
            parameter("params", buildSearchParams(query))
            parameter("page", page + 1)
            parameter("limit", pageSize)
            parameter("fields", FIELDS)
        }.body()
    }

    // q= в AIC только сортирует по релевантности, но не фильтрует:
    // pagination.total остаётся размером всей коллекции. Поэтому передаём
    // Elasticsearch-запрос через params — тогда total и страницы корректны.
    private fun buildSearchParams(query: String): String = buildJsonObject {
        putJsonObject("query") {
            putJsonObject("multi_match") {
                put("query", query)
                putJsonArray("fields") {
                    add("title")
                    add("artist_title")
                    add("medium_display")
                }
            }
        }
    }.toString()

    private fun fallbackPage(
        all: List<Artwork>,
        query: String?,
        page: Int,
        pageSize: Int,
    ): List<Artwork> {
        val filtered = if (query.isNullOrBlank()) {
            all
        } else {
            all.filter {
                it.id.toString() == query ||
                    it.title.contains(query, ignoreCase = true) ||
                    it.artistDisplay.contains(query, ignoreCase = true) ||
                    it.mediumDisplay.contains(query, ignoreCase = true) ||
                    it.dateDisplay.contains(query, ignoreCase = true)
            }
        }
        return filtered.drop(page * pageSize).take(pageSize)
    }
}
