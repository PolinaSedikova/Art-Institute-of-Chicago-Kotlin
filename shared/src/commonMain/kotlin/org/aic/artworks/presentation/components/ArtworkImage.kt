package org.aic.artworks.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import org.aic.artworks.data.network.iiifBaseUrl

/**
 * Изображение работы из IIIF-сервиса AIC. Пока картинка грузится или если её нет,
 * показываем цветную заглушку с первой буквой названия. После успешной загрузки
 * заглушка убирается, чтобы за изображением не было цветного фона.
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
    var isLoaded by remember(imageId) { mutableStateOf(false) }

    Box(
        modifier = modifier.clip(RoundedCornerShape(12.dp))
    ) {
        if (!isLoaded) {
            ArtworkLetterPlaceholder(
                title = title,
                modifier = Modifier.matchParentSize(),
                size = null,
                fontSize = placeholderFontSize
            )
        }
        if (imageId.isNotBlank() && iiifBaseUrl.isNotBlank()) {
            AsyncImage(
                model = "$iiifBaseUrl/$imageId/full/$imageWidth,/0/default.jpg",
                contentDescription = title,
                contentScale = contentScale,
                onState = { state ->
                    if (state is AsyncImagePainter.State.Success) {
                        isLoaded = true
                    }
                },
                modifier = Modifier.matchParentSize()
            )
        }
    }
}
