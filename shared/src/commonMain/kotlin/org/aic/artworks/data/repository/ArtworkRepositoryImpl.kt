package org.aic.artworks.data.repository

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import org.aic.artworks.BuildConfig
import org.aic.artworks.data.dto.ArtworkResponseDto
import org.aic.artworks.data.dto.ArtworksResponseDto
import org.aic.artworks.data.dto.CachedArtworkDto
import org.aic.artworks.data.dto.toCachedDto
import org.aic.artworks.data.dto.toDomain
import org.aic.artworks.data.dto.toModel
import org.aic.artworks.data.dto.toModelOrNull
import org.aic.artworks.data.network.createHttpClient
import org.aic.artworks.data.storage.AppSettingsStore
import org.aic.artworks.data.storage.InMemoryKeyValueStore
import org.aic.artworks.data.storage.KeyValueStore
import org.aic.artworks.domain.model.Artwork
import org.aic.artworks.domain.model.ArtworkDetails
import org.aic.artworks.domain.model.ArtworksPage
import org.aic.artworks.domain.repository.ArtworkRepository

private const val FIELDS =
    "id,title,artist_id,artist_display,date_display,medium_display,image_id," +
        "department_title,place_of_origin,style_title,classification_title"

private const val RELATED_LIMIT = 6
private const val RELATED_TAKE = 3

// Ограничение на размер кэша: не даём localStorage/файлам расти бесконечно.
private const val MAX_CACHED_NON_FAVORITES = 80

private const val KEY_CACHE_ARTWORKS = "cache_artworks_v1"
private const val KEY_CACHE_FEED_IDS = "cache_feed_ids_v1"

private val ARTWORK_ID_REGEX = Regex("^\\d+$")

// Подборка для главного экрана: конкретные работы AIC (так они стабильны по порядку).
private val DEFAULT_ARTWORK_IDS = listOf(
    27992, 111628, 6565, 16568, 28067, 27998, 87479, 14620, 26704, 25997, 28560, 117266,
    81539, 64818, 9483, 22939, 60548, 80607, 79200, 4272, 24645, 14572,
)

class ArtworkRepositoryImpl(
    private val client: HttpClient = createHttpClient(),
    private val apiUrl: String = BuildConfig.API_URL,
    private val keyValueStore: KeyValueStore = InMemoryKeyValueStore(),
    private val settingsStore: AppSettingsStore? = null,
    private val mockFallback: List<Artwork>? = null,
) : ArtworkRepository {

    private val storageJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val cache = mutableMapOf<Int, Artwork>()
    private var feedIds: List<Int> = emptyList()
    private var cacheLoaded = false
    private val mutex = Mutex()

    override suspend fun getArtworks(
        query: String?,
        page: Int,
        pageSize: Int,
    ): ArtworksPage = withContext(Dispatchers.Default) {
        val trimmed = query?.trim()
        ensureCacheLoaded()

        // Поиск по точному id: страниц больше одной не бывает.
        if (!trimmed.isNullOrBlank() && ARTWORK_ID_REGEX.matches(trimmed) && page > 0) {
            return@withContext ArtworksPage(emptyList(), isFromCache = false)
        }

        try {
            val artworks = fetchPage(trimmed, page, pageSize).data.map { it.toModel() }

            mutex.withLock {
                artworks.forEach { cache[it.id] = it }
                if (trimmed.isNullOrBlank() && page == 0) {
                    feedIds = artworks.map { it.id }
                    persistFeedIdsLocked(feedIds)
                }
                persistCacheLocked()
            }

            ArtworksPage(items = artworks, isFromCache = false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val fallback = mockFallback
            if (fallback != null) {
                ArtworksPage(
                    items = fallbackPage(fallback, trimmed, page, pageSize),
                    isFromCache = true,
                )
            } else {
                cachedPage(trimmed, page) ?: throw e
            }
        }
    }

    /**
     * Деталь работы. Если сеть пропала — отдаём сохранённую карточку и
     * «другие работы автора» из кэша (не из сети), чтобы экран не был пустым.
     */
    override suspend fun getArtworkDetails(id: Int): ArtworkDetails =
        withContext(Dispatchers.Default) {
            ensureCacheLoaded()

            try {
                val cachedArtwork = mutex.withLock { cache[id] }
                var relatedFromCache = false

                val artwork = cachedArtwork ?: fetchArtwork(id)

                val related = try {
                    fetchRelated(artwork)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    relatedFromCache = true
                    cachedRelated(artwork)
                }

                mutex.withLock {
                    cache[artwork.id] = artwork
                    related.forEach { cache[it.id] = it }
                    persistCacheLocked()
                }

                ArtworkDetails(
                    artwork = artwork,
                    related = related,
                    isFromCache = cachedArtwork != null && relatedFromCache,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fallback = mockFallback
                if (fallback != null) {
                    val artwork = fallback.firstOrNull { it.id == id } ?: throw e
                    val related = fallback
                        .filter {
                            it.id != id &&
                                it.artistDisplay.equals(artwork.artistDisplay, ignoreCase = true)
                        }
                        .take(RELATED_TAKE)
                    ArtworkDetails(artwork = artwork, related = related, isFromCache = true)
                } else {
                    val cached = mutex.withLock { cache[id] } ?: throw e
                    ArtworkDetails(
                        artwork = cached,
                        related = cachedRelated(cached),
                        isFromCache = true,
                    )
                }
            }
        }

    override suspend fun getCachedArtworksByIds(
        ids: Set<Int>,
        query: String?,
    ): List<Artwork> = withContext(Dispatchers.Default) {
        if (ids.isEmpty()) return@withContext emptyList()
        ensureCacheLoaded()

        val cachedList = mutex.withLock { ids.mapNotNull { cache[it] } }
        val missing = ids - cachedList.map { it.id }.toSet()

        // Недостающие пробуем догрузить, но в офлайне просто остаёмся с тем, что есть.
        val fetched = if (missing.isNotEmpty()) {
            coroutineScope {
                missing.map { id ->
                    async {
                        try {
                            fetchArtwork(id)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            null
                        }
                    }
                }.awaitAll().filterNotNull()
            }
        } else {
            emptyList()
        }

        if (fetched.isNotEmpty()) {
            mutex.withLock {
                fetched.forEach { cache[it.id] = it }
                persistCacheLocked()
            }
        }

        filterArtworks(cachedList + fetched, query?.trim())
    }

    private suspend fun cachedPage(query: String?, page: Int): ArtworksPage? =
        mutex.withLock {
            if (cache.isEmpty()) return@withLock null
            if (page > 0) return@withLock ArtworksPage(emptyList(), isFromCache = true)

            val ordered = if (query.isNullOrBlank()) {
                if (feedIds.isNotEmpty()) {
                    feedIds.mapNotNull { cache[it] }
                } else {
                    cache.values.toList()
                }
            } else {
                filterArtworks(cache.values, query)
            }

            ArtworksPage(items = ordered, isFromCache = true)
        }

    private suspend fun cachedRelated(artwork: Artwork): List<Artwork> {
        val artistId = artwork.artistId ?: return emptyList()
        return mutex.withLock {
            cache.values
                .filter { it.id != artwork.id && it.artistId == artistId }
                .take(RELATED_TAKE)
        }
    }

    private fun filterArtworks(source: Collection<Artwork>, query: String?): List<Artwork> {
        if (query.isNullOrBlank()) return source.toList()
        val q = query.lowercase()
        return source.filter { artwork ->
            artwork.id.toString() == q ||
                artwork.title.lowercase().contains(q) ||
                artwork.artistDisplay.lowercase().contains(q) ||
                artwork.mediumDisplay.lowercase().contains(q) ||
                artwork.dateDisplay.lowercase().contains(q)
        }
    }

    private suspend fun ensureCacheLoaded() {
        mutex.withLock {
            if (cacheLoaded) return
            cacheLoaded = true

            try {
                val rawArtworks = keyValueStore.getString(KEY_CACHE_ARTWORKS)
                if (!rawArtworks.isNullOrBlank()) {
                    val decoded = storageJson.decodeFromString<Map<String, CachedArtworkDto>>(rawArtworks)
                    decoded.forEach { (key, dto) ->
                        key.toIntOrNull()?.let { cache[it] = dto.toDomain() }
                    }
                }
            } catch (_: Exception) {
                // Повреждённый кэш считаем отсутствующим — приложение стартует.
            }

            try {
                val rawFeed = keyValueStore.getString(KEY_CACHE_FEED_IDS)
                if (!rawFeed.isNullOrBlank()) {
                    feedIds = storageJson.decodeFromString<List<Int>>(rawFeed)
                }
            } catch (_: Exception) {
                feedIds = emptyList()
            }
        }
    }

    private fun persistCacheLocked() {
        try {
            val favoriteIds = settingsStore?.favoriteIds?.value ?: emptySet()
            val feedSet = feedIds.toSet()

            val pinned = LinkedHashMap<Int, CachedArtworkDto>()
            val others = mutableListOf<Pair<Int, CachedArtworkDto>>()

            for ((id, artwork) in cache) {
                val dto = artwork.toCachedDto()
                if (id in favoriteIds || id in feedSet) {
                    pinned[id] = dto
                } else {
                    others += id to dto
                }
            }

            val retained = LinkedHashMap(pinned)
            for ((id, dto) in others.takeLast(MAX_CACHED_NON_FAVORITES)) {
                retained[id] = dto
            }

            keyValueStore.putString(KEY_CACHE_ARTWORKS, storageJson.encodeToString(retained))
        } catch (_: Exception) {
        }
    }

    private fun persistFeedIdsLocked(ids: List<Int>) {
        try {
            keyValueStore.putString(KEY_CACHE_FEED_IDS, storageJson.encodeToString(ids))
        } catch (_: Exception) {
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

    // q= в AIC не фильтрует по полнотексту, поэтому идём в Elasticsearch-подобный поиск.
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
