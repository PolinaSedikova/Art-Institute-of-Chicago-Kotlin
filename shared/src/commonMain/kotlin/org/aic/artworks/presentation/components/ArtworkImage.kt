package org.aic.artworks.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import org.aic.artworks.data.network.iiifBaseUrl

/**
 * Изображение работы из IIIF-сервиса AIC. Пока картинка грузится или если её нет,
 * под ней остаётся цветная заглушка с первой буквой названия.
 *
 * Размер задаётся через [modifier]; для карточек это квадрат, для детали — широкий блок.
 */
@Composable
fun ArtworkImage(
    imageId: String,
    title: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    imageWidth: Int = 400,
    placeholderFontSize: Int = 22
) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(12.dp))
    ) {
        ArtworkLetterPlaceholder(
            title = title,
            modifier = Modifier.matchParentSize(),
            size = null,
            fontSize = placeholderFontSize
        )
        if (imageId.isNotBlank() && iiifBaseUrl.isNotBlank()) {
            AsyncImage(
                model = "$iiifBaseUrl/$imageId/full/$imageWidth,/0/default.jpg",
                contentDescription = title,
                contentScale = contentScale,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}
