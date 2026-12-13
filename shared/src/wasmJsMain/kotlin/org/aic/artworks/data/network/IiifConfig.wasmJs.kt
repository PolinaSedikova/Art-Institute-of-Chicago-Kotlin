package org.aic.artworks.data.network

// На Web картинки AIC недоступны: www.artic.edu закрыт Cloudflare и блокирует
// и Referer: localhost, и CORS-preflight на AIC-User-Agent. Поэтому в браузере
// показываем буквенные заглушки, а на Android/Desktop грузим изображения.
actual val iiifBaseUrl: String = ""
