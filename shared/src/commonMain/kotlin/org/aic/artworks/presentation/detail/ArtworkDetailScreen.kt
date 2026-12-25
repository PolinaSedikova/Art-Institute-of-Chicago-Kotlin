package org.aic.artworks.presentation.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.aic.artworks.generated.resources.Res
import org.aic.artworks.generated.resources.action_add_favorite
import org.aic.artworks.generated.resources.action_remove_favorite
import org.aic.artworks.generated.resources.action_retry
import org.aic.artworks.generated.resources.artist_label
import org.aic.artworks.generated.resources.back
import org.aic.artworks.generated.resources.date_label
import org.aic.artworks.generated.resources.detail_title
import org.aic.artworks.generated.resources.error_loading_desc
import org.aic.artworks.generated.resources.error_loading_title
import org.aic.artworks.generated.resources.language_toggle
import org.aic.artworks.generated.resources.medium_label
import org.aic.artworks.generated.resources.other_works_by_artist
import org.aic.artworks.generated.resources.theme_toggle
import org.aic.artworks.localization.LocalAppLanguage
import org.aic.artworks.presentation.components.ArtworkCard
import org.aic.artworks.presentation.components.ArtworkImage
import org.aic.artworks.presentation.components.OfflineBanner
import org.aic.artworks.presentation.theme.LocalThemeIsDark
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtworkDetailScreen(
    uiState: ArtworkDetailUiState,
    onBackClick: () -> Unit,
    onIntent: (ArtworkDetailIntent) -> Unit,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 1
) {
    val isDark = LocalThemeIsDark.current
    val artwork = (uiState.state as? ArtworkDetailState.Content)?.artwork
    val isFavorite = artwork != null && artwork.id in uiState.favoriteIds

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.detail_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    if (artwork != null) {
                        IconButton(
                            onClick = {
                                onIntent(ArtworkDetailIntent.ToggleFavorite(artwork.id))
                            }
                        ) {
                            Icon(
                                imageVector = if (isFavorite) {
                                    Icons.Filled.Favorite
                                } else {
                                    Icons.Filled.FavoriteBorder
                                },
                                contentDescription = stringResource(
                                    if (isFavorite) {
                                        Res.string.action_remove_favorite
                                    } else {
                                        Res.string.action_add_favorite
                                    }
                                ),
                                tint = if (isFavorite) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                    TextButton(
                        onClick = onToggleLanguage,
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = stringResource(Res.string.language_toggle),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = LocalAppLanguage.current.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = stringResource(Res.string.theme_toggle),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        when (val screenState = uiState.state) {
            ArtworkDetailState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is ArtworkDetailState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(Res.string.error_loading_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(Res.string.error_loading_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { onIntent(ArtworkDetailIntent.Retry) }) {
                            Text(stringResource(Res.string.action_retry))
                        }
                    }
                }
            }

            is ArtworkDetailState.Content -> {
                val artwork = screenState.artwork
                val relatedArtworks = screenState.relatedArtworks
                val scrollState = rememberScrollState()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(scrollState)
                        .padding(16.dp)
                ) {
                    if (screenState.isOffline) {
                        OfflineBanner(onRefresh = { onIntent(ArtworkDetailIntent.Retry) })
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ArtworkImage(
                                imageId = artwork.imageId,
                                title = artwork.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(240.dp),
                                contentScale = ContentScale.Fit,
                                imageWidth = 843,
                                placeholderFontSize = 56
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = artwork.title,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            DetailAttributeRow(
                                label = stringResource(Res.string.artist_label),
                                value = artwork.artistDisplay
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            )
                            DetailAttributeRow(
                                label = stringResource(Res.string.date_label),
                                value = artwork.dateDisplay
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            )
                            DetailAttributeRow(
                                label = stringResource(Res.string.medium_label),
                                value = artwork.mediumDisplay
                            )
                        }
                    }

                    if (relatedArtworks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(24.dp))

                        Text(
                            text = stringResource(Res.string.other_works_by_artist),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        RelatedArtworks(
                            related = relatedArtworks,
                            columns = columns,
                            favoriteIds = uiState.favoriteIds,
                            onIntent = onIntent
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun RelatedArtworks(
    related: List<org.aic.artworks.domain.model.Artwork>,
    columns: Int,
    favoriteIds: Set<Int>,
    onIntent: (ArtworkDetailIntent) -> Unit
) {
    if (columns <= 1) {
        Column(modifier = Modifier.fillMaxWidth()) {
            for (artwork in related) {
                ArtworkCard(
                    artwork = artwork,
                    isFavorite = artwork.id in favoriteIds,
                    onToggleFavorite = {
                        onIntent(ArtworkDetailIntent.ToggleFavorite(artwork.id))
                    },
                    onClick = {
                        onIntent(ArtworkDetailIntent.RelatedArtworkClicked(artwork.id))
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        related.chunked(columns).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { artwork ->
                    ArtworkCard(
                        artwork = artwork,
                        isFavorite = artwork.id in favoriteIds,
                        onToggleFavorite = {
                            onIntent(ArtworkDetailIntent.ToggleFavorite(artwork.id))
                        },
                        onClick = {
                            onIntent(ArtworkDetailIntent.RelatedArtworkClicked(artwork.id))
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(columns - row.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DetailAttributeRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(100.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}
