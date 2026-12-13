package org.aic.artworks

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.aic.artworks.data.dto.ArtworkDto
import org.aic.artworks.data.dto.cleanArtistName
import org.aic.artworks.data.dto.toModel
import org.aic.artworks.data.mock.mockArtworks
import org.aic.artworks.data.network.createHttpClient
import org.aic.artworks.data.repository.ArtworkRepositoryImpl
import org.aic.artworks.presentation.navigation.Navigator
import org.aic.artworks.presentation.navigation.Screen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private const val TEST_API_URL = "https://example.test/api/v1"

private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

private const val ARTWORKS_JSON = """
{
  "pagination": { "total": 42, "total_pages": 3, "current_page": 2 },
  "data": [
    {
      "id": 16568,
      "title": "Water Lilies",
      "artist_display": "Claude Monet (French, 1840-1926)",
      "artist_id": 35809,
      "date_display": "1906",
      "medium_display": "Oil on canvas",
      "image_id": "3c27b499-af56-f0d5-93b5-a7f2e1adcb19",
      "department_title": "Painting and Sculpture of Europe",
      "place_of_origin": "France",
      "style_title": "Impressionism",
      "classification_title": "oil on canvas",
      "unknown_field": { "nested": true }
    }
  ]
}
"""

private const val DETAIL_JSON = """
{
  "data": {
    "id": 27992,
    "title": "A Sunday on La Grande Jatte",
    "artist_display": "Georges Seurat (French, 1859-1891)",
    "artist_id": 40810,
    "date_display": "1884/86",
    "medium_display": "Oil on canvas",
    "image_id": "2d484387-2509-5e8e-2c43-22f9981972eb",
    "department_title": "Painting and Sculpture of Europe",
    "place_of_origin": "France",
    "style_title": "Pointillism",
    "classification_title": "oil on canvas"
  }
}
"""

private const val RELATED_JSON = """
{
  "pagination": { "total": 13, "total_pages": 3, "current_page": 1 },
  "data": [
    { "id": 27992, "title": "A Sunday on La Grande Jatte", "artist_display": "Georges Seurat", "artist_id": 40810 },
    { "id": 61616, "title": "Oil Sketch for A Sunday on La Grande Jatte", "artist_display": "Georges Seurat", "artist_id": 40810 },
    { "id": 20199, "title": "Final Study for Bathers at Asnieres", "artist_display": "Georges Seurat", "artist_id": 40810 },
    { "id": 150773, "title": "Seated Woman with a Parasol", "artist_display": "Georges Seurat", "artist_id": 40810 },
    { "id": 154022, "title": "Trees", "artist_display": "Georges Seurat", "artist_id": 40810 },
    { "id": 150774, "title": "Woman Walking with a Parasol", "artist_display": "Georges Seurat", "artist_id": 40810 }
  ]
}
"""

class ArtworkRepositoryTest {

    private fun offlineRepository(): ArtworkRepositoryImpl =
        ArtworkRepositoryImpl(
            client = createHttpClient(
                MockEngine { respond("", HttpStatusCode.InternalServerError) }
            ),
            apiUrl = TEST_API_URL,
            mockFallback = mockArtworks,
        )

    @Test
    fun mockCatalogHasEnoughItems() {
        assertTrue(
            mockArtworks.size >= 20,
            "В моках должно быть не меньше 20 работ, сейчас: ${mockArtworks.size}"
        )
    }

    @Test
    fun mockCatalogHasValidFields() {
        for (artwork in mockArtworks) {
            assertTrue(artwork.id > 0, "id должен быть положительным")
            assertTrue(artwork.title.isNotBlank(), "title не должен быть пустым")
            assertTrue(artwork.artistDisplay.isNotBlank(), "artistDisplay не должен быть пустым")
        }
    }

    @Test
    fun networkPageParsesAndMapsToDomain() = runTest {
        val engine = MockEngine { request ->
            assertEquals("2", request.url.parameters["page"])
            respond(ARTWORKS_JSON, HttpStatusCode.OK, jsonHeaders)
        }
        val repository = ArtworkRepositoryImpl(createHttpClient(engine), TEST_API_URL)

        val items = repository.getArtworks(page = 1, pageSize = 20)

        assertEquals(1, items.size)
        val artwork = items.single()
        assertEquals(16568, artwork.id)
        assertEquals("Water Lilies", artwork.title)
        // "Claude Monet (French, 1840-1926)" -> "Claude Monet"
        assertEquals("Claude Monet", artwork.artistDisplay)
        assertEquals(35809, artwork.artistId)
        assertEquals("Impressionism", artwork.style)
        assertEquals("Painting and Sculpture of Europe", artwork.department)
    }

    @Test
    fun searchSendsElasticsearchParams() = runTest {
        var params: String? = null
        val engine = MockEngine { request ->
            params = request.url.parameters["params"]
            respond(ARTWORKS_JSON, HttpStatusCode.OK, jsonHeaders)
        }
        val repository = ArtworkRepositoryImpl(createHttpClient(engine), TEST_API_URL)

        repository.getArtworks(query = "monet", page = 0, pageSize = 20)

        val sentParams = assertNotNull(params)
        // q= в AIC не фильтрует, поэтому репозиторий обязан отправлять multi_match.
        assertTrue(sentParams.contains("multi_match"))
        assertTrue(sentParams.contains("monet"))
    }

    @Test
    fun offlineCatalogFallsBackToMocksAndPaginates() = runTest {
        val repository = offlineRepository()

        val firstPage = repository.getArtworks(page = 0)
        val secondPage = repository.getArtworks(page = 1)

        assertEquals(20, firstPage.size)
        assertEquals(mockArtworks.size - 20, secondPage.size)

        val firstIds = firstPage.map { it.id }.toSet()
        val secondIds = secondPage.map { it.id }.toSet()
        assertTrue(firstIds.intersect(secondIds).isEmpty(), "страницы не должны пересекаться")
    }

    @Test
    fun offlineSearchFiltersMocks() = runTest {
        val repository = offlineRepository()

        val byId = repository.getArtworks(query = "27992")
        assertEquals(1, byId.size)
        assertEquals(27992, byId.single().id)

        assertTrue(repository.getArtworks(query = "van gogh").isNotEmpty())
        assertTrue(repository.getArtworks(query = "zzzzzznotfound").isEmpty())
    }

    @Test
    fun offlineDetailsUseMocks() = runTest {
        val details = offlineRepository().getArtworkDetails(28067)

        assertEquals("The Bedroom", details.artwork.title)
        assertTrue(details.related.isNotEmpty())
        assertTrue(
            details.related.none { it.id == details.artwork.id },
            "работа не должна быть в своих связях"
        )
        assertTrue(details.related.all { it.artistDisplay == details.artwork.artistDisplay })
    }

    @Test
    fun detailMakesTwoRequestsAndUsesArtistFilter() = runTest {
        var requests = 0
        val engine = MockEngine { request ->
            requests++
            when (request.url.encodedPath) {
                "/api/v1/artworks/27992" -> respond(DETAIL_JSON, HttpStatusCode.OK, jsonHeaders)
                "/api/v1/artworks/search" -> {
                    assertEquals("40810", request.url.parameters["query[term][artist_id]"])
                    assertEquals("6", request.url.parameters["limit"])
                    respond(RELATED_JSON, HttpStatusCode.OK, jsonHeaders)
                }
                else -> error("Unexpected request: ${request.url}")
            }
        }
        val repository = ArtworkRepositoryImpl(createHttpClient(engine), TEST_API_URL)

        val details = repository.getArtworkDetails(27992)

        assertEquals(2, requests, "деталь должна стоить ровно 2 запроса")
        assertEquals(27992, details.artwork.id)
        assertEquals(40810, details.artwork.artistId)
        assertEquals(3, details.related.size)
        assertTrue(details.related.none { it.id == 27992 })
    }

    @Test
    fun relatedFailureDoesNotBreakDetail() = runTest {
        val engine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/api/v1/artworks/27992" -> respond(DETAIL_JSON, HttpStatusCode.OK, jsonHeaders)
                else -> respond("", HttpStatusCode.InternalServerError)
            }
        }
        val repository = ArtworkRepositoryImpl(createHttpClient(engine), TEST_API_URL)

        val details = repository.getArtworkDetails(27992)

        assertEquals(27992, details.artwork.id)
        assertTrue(details.related.isEmpty())
    }

    @Test
    fun dtoParsingIgnoresUnknownKeys() {
        val dto = Json { ignoreUnknownKeys = true }.decodeFromString<ArtworkDto>(
            """
            {
              "id": 16568,
              "title": "Water Lilies",
              "artist_display": "Claude Monet (French, 1840-1926)",
              "artist_id": 35809,
              "unknown_field": "unexpected_data",
              "nested_unknown": { "foo": "bar" }
            }
            """.trimIndent()
        )

        assertEquals(16568, dto.id)
        assertEquals("Water Lilies", dto.title)
        assertEquals(35809, dto.artistId)
        assertEquals("Claude Monet", dto.toModel().artistDisplay)
    }

    @Test
    fun mapperFillsDefaultsForMissingFields() {
        val artwork = ArtworkDto(id = 7).toModel()

        assertEquals(7, artwork.id)
        assertEquals("Untitled", artwork.title)
        assertEquals("Unknown artist", artwork.artistDisplay)
        assertEquals("", artwork.mediumDisplay)
        assertEquals(null, artwork.artistId)
    }

    @Test
    fun cleanArtistNameProducesReadableNames() {
        assertEquals("Claude Monet", cleanArtistName("Claude Monet (French, 1840-1926)"))
        assertEquals(
            "James McNeill Whistler",
            cleanArtistName("James McNeill Whistler\nAmerican, 1834-1903")
        )
        assertEquals("", cleanArtistName(null))
    }

    @Test
    fun navigatorBackStackBehavior() {
        val navigator = Navigator()
        assertEquals(listOf<Screen>(Screen.List), navigator.navStack.value)

        navigator.addToBackStack(Screen.Detail(16568))
        assertEquals(listOf<Screen>(Screen.List, Screen.Detail(16568)), navigator.navStack.value)

        navigator.back()
        assertEquals(listOf<Screen>(Screen.List), navigator.navStack.value)

        navigator.back()
        assertEquals(listOf<Screen>(Screen.List), navigator.navStack.value)
    }
}
