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
import org.aic.artworks.domain.model.ArtworkDetails
import org.aic.artworks.domain.repository.ArtworkRepository

private const val FIELDS =
    "id,title,artist_id,artist_display,date_display,medium_display,image_id," +
        "department_title,place_of_origin,style_title,classification_title"

private const val RELATED_LIMIT = 6
private const val RELATED_TAKE = 3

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

    /**
     * Деталь за два запроса: сама работа + до 6 работ того же автора по `artist_id`.
     * Ответ поиска уже содержит все поля, поэтому каждую связанную работу повторно не запрашиваем.
     */
    override suspend fun getArtworkDetails(id: Int): ArtworkDetails =
        withContext(Dispatchers.Default) {
            try {
                val artwork = fetchArtwork(id)
                val related = try {
                    fetchRelated(artwork)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Связи не должны ронять экран детали.
                    emptyList()
                }
                ArtworkDetails(artwork, related)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fallback = mockFallback ?: throw e
                val artwork = fallback.firstOrNull { it.id == id } ?: throw e
                val related = fallback
                    .filter {
                        it.id != id &&
                            it.artistDisplay.equals(artwork.artistDisplay, ignoreCase = true)
                    }
                    .take(RELATED_TAKE)
                ArtworkDetails(artwork, related)
            }
        }

    private suspend fun fetchArtwork(id: Int): Artwork {
        mutex.withLock { cache[id] }?.let { return it }

        val artwork = client.get("$apiUrl/artworks/$id") {
            parameter("fields", FIELDS)
        }
            .body<ArtworkResponseDto>()
            .data
            ?.toModel()
            ?: error("Artwork $id not found")

        mutex.withLock { cache[id] = artwork }
        return artwork
    }

    private suspend fun fetchRelated(artwork: Artwork): List<Artwork> {
        val artistId = artwork.artistId ?: return emptyList()

        return client.get("$apiUrl/artworks/search") {
            parameter("query[term][artist_id]", artistId)
            parameter("limit", RELATED_LIMIT)
            parameter("fields", FIELDS)
        }
            .body<ArtworksResponseDto>()
            .data
            .mapNotNull { it.toModelOrNull() }
            .filter { it.id != artwork.id }
            .take(RELATED_TAKE)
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
