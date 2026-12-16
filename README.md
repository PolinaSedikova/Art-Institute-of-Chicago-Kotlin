# Art Institute of Chicago (Compose Multiplatform)

Учебный проект каталога экспонатов Чикагского института искусств: **ЛР-1 (Веха В1 «Каркас»)** и **ЛР-4 (Веха В2 «Сеть»)** — реальные данные из открытого API [Art Institute of Chicago](https://api.artic.edu/docs/).

## Архитектура проекта

Проект построен на **Kotlin Multiplatform (Compose Multiplatform 1.11)** с модульным разделением:

- **`:shared`** — основная мультиплатформенная библиотека:
  - `domain` — доменная модель (`Artwork`) и интерфейс репозитория (`ArtworkRepository`);
  - `data/network` — `expect`/`actual` движки Ktor и фабрика `HttpClient`;
  - `data/dto` — DTO ответов API, мапперы и очистка имени автора;
  - `data/repository` — `ArtworkRepositoryImpl` (сеть, пагинация, поиск, кэш) и мок-каталог как офлайн-фолбэк и фикстура для тестов;
  - `presentation` — экраны каталога (`list`) и деталей (`detail`), MVI-архитектура (`State`, `Intent`, `ViewModel`), `Navigator` + ViewModel-фабрики на Compose Navigation 3 (`NavDisplay`, `NavKey`), компоненты и темы оформления;
  - `composeResources` — официальные ресурсы локализации на русском (`values-ru`) и английском (`values`);
  - `commonTest` — тесты репозитория, мапперов и навигации на Ktor `MockEngine`.
- **`:desktopApp`** — модуль запуска десктопного приложения (JVM/Windows);
- **`:androidApp`** — модуль Android-приложения (`MainActivity`, манифест с `INTERNET`);
- **`:webApp`** — модуль WebAssembly / JS (`wasmJs`);
- **`tools/check-strings.py`** — скрипт автоматической проверки паритета ключей локализации между языками.

## Реализованные сценарии

1. **Список экспонатов:** первая страница — кураторская подборка, далее бесконечная подгрузка по 20 работ с дедупликацией по `id`. При смене поискового запроса список сбрасывается на первую страницу.
2. **Серверный поиск:** запросы к `/artworks/search` с отменой предыдущего запроса (защита от Race Condition). Кнопка очистки сбрасывает поле ввода и возвращает каталог.
3. **Состояния загрузки и ошибок:** индикатор первой загрузки, индикатор подгрузки страницы, экран ошибки с кнопкой «Повторить»; ошибка сети не превращается в «Ничего не найдено».
4. **Сохранение состояния:** при переходе на экран деталей и возврате обратно позиция скролла и поисковый запрос сохраняются.
5. **Деталь и связанные работы:** деталь стоит два запроса — сама работа (`/artworks/{id}`) и до 6 работ того же автора по `artist_id`, из них показываются 3. Ответ поиска уже содержит все поля, поэтому каждая связанная работа повторно не запрашивается. Переход по связанным картинам формирует стек; «Назад» возвращает строго по одному экрану.
6. **Темы оформления:** светлая и тёмная темы Material 3 с высокой контрастностью.
7. **Локализация:** русский и английский языки в рантайме, без захардкоженных строк в коде.

## Сеть и данные (ЛР-4)

**Стек:** Ktor Client 3.1.1, `kotlinx.serialization` 1.8.0, `kotlinx.coroutines`, Coil 3 (изображения).

**Движки Ktor (`expect`/`actual`):**

| Платформа | Движок |
|---|---|
| Android | `OkHttp` |
| Desktop (JVM) | `OkHttp` |
| Web (WasmJS / JS) | `Js` |

**Эндпоинты API:**

| Назначение | Запрос |
|---|---|
| Первая страница каталога | `GET /artworks?ids=<кураторские id>&fields=...` |
| Следующие страницы | `GET /artworks?page=N&limit=20&fields=...` |
| Поиск | `GET /artworks/search?params=<ES-запрос>&page=N&limit=20&fields=...` |
| Детали | `GET /artworks/{id}?fields=...` |
| Связанные работы | `GET /artworks/search?query[term][artist_id]={artistId}&limit=6&fields=...` |

**Особенности AIC API, учтённые в коде:**

- `q=` **сортирует по релевантности, но не фильтрует**: `pagination.total` при `q=monet` остаётся размером всей коллекции. Поэтому поиск отправляет Elasticsearch-запрос через `params` (`multi_match` по `title`, `artist_title`, `medium_display`) — только так `total` и страницы корректны.
- `fields=` обязателен: без него ответ содержит десятки лишних полей на каждый элемент.
- `limit ≤ 100`; поиск отдаёт не больше 1000 результатов, поэтому глубокая пагинация недоступна.
- `artist_display` содержит гражданство и годы жизни (`"Claude Monet (French, 1840-1926)"`) — маппер `cleanArtistName` оставляет только имя.
- Связанные работы ищутся точным фильтром `query[term][artist_id]`, а не текстом по имени: однофамильцы не попадут, ответ маленький (`limit=6`), а каждая работа не требует отдельного запроса по id.
- Анонимный лимит — 60 запросов в минуту.

**Конфигурация URL** вынесена в `gradle.properties` и попадает в сгенерированный `BuildConfig`:

```properties
aic.api.url=https://api.artic.edu/api/v1
aic.iiif.url=https://www.artic.edu/iiif/2
```

**Устойчивость:** `ArtworkRepositoryImpl` кэширует детали под `Mutex`, пробрасывает `CancellationException` (отмена запроса не выглядит как ошибка сети) и поддерживает `mockFallback` — офлайн-каталог для тестов и демонстрации без сети (в приложении не включается). Ошибка загрузки связанных работ не роняет экран детали: работа показывается без блока «Другие работы этого автора».

**Изображения:** карточки и экран деталей грузят работу из IIIF (`{IIIF_URL}/{image_id}/full/{width},/0/default.jpg`) через Coil 3 + Ktor. Пока картинка грузится или если её нет, остаётся буквенная заглушка. IIIF-сервер AIC отдаёт 403 без `Referer: artic.edu` или `AIC-User-Agent`, поэтому на Android/Desktop клиент изображений отправляет `AIC-User-Agent`, а на Web работает обычный `Referer` (если страница открыта не с `localhost`).

## Запуск проекта

### Desktop (Windows / macOS / Linux)
```bash
./gradlew :desktopApp:run
```

### Web (Браузер / Wasm)

Dev-режим (на `localhost` картинки будут заглушками):
```bash
./gradlew :webApp:wasmJsBrowserDevelopmentRun
```
открыть `http://localhost:8080`.

Чтобы увидеть картинки, запусти сборку не с `localhost`:
```bash
./gradlew :webApp:wasmJsBrowserDistribution
python -m http.server 8765 --bind 127.0.0.2 --directory webApp/build/dist/wasmJs/productionExecutable
```
и открой `http://127.0.0.2:8765`.

### Почему на `localhost` нет картинок

AIC (Cloudflare) проверяет `Referer`:

| Адрес страницы | API | Картинки |
|---|:---:|:---:|
| `localhost`, `127.0.0.1` | 200 только без Referer | 403 |
| `127.0.0.2`, LAN-IP, домен | 200 | 200 |

На `localhost` условия несовместимы: для API нужен пустой Referer, а для картинок — непустой и не localhost. Поэтому `no-referrer` включается только на localhost (`index.html`), а на остальных адресах Referer остаётся и работают и данные, и изображения.

### Android
Запуск конфигурации `androidApp` в Android Studio на эмуляторе или подключенном устройстве.

### Тесты
```bash
./gradlew :shared:desktopTest
```

### Проверка паритета строк
```bash
python tools/check-strings.py
```

## Ограничения

- iOS-таргет не подключён: проект собирается под Android, Desktop и Web.
- Картинки на Web зависят от `Referer`: на `localhost` AIC отдаёт **403** (браузер шлёт `Referer: localhost`), поэтому там показываются буквенные заглушки. На `127.0.0.2`, LAN-IP или домене `Referer` непустой и не localhost — картинки грузятся. В `index.html` `no-referrer` включается только для localhost.
- Для API на localhost AIC тоже отдаёт **403** на `Referer: localhost`, поэтому Referer отключается только там; на остальных адресах он нужен для картинок. Сам CORS при этом разрешён (`Access-Control-Allow-Origin: *`).
- Анонимный лимит API — 60 запросов в минуту; глубокий поиск ограничен 1000 результатами.

## Скриншоты

### Android
| Тёмная тема | Светлая тема | Поиск и фильтрация |
|:---:|:---:|:---:|
| <img src="docs/screenshots/android_list_dark.png" width="220" /> | <img src="docs/screenshots/android_list_light.png" width="220" /> | <img src="docs/screenshots/android_search_filter.png" width="220" /> |

| Экран деталей | Связанные работы | Ничего не найдено |
|:---:|:---:|:---:|
| <img src="docs/screenshots/android_detail.png" width="220" /> | <img src="docs/screenshots/android_detail_related.png" width="220" /> | <img src="docs/screenshots/android_search_empty.png" width="220" /> |

### Web (WebAssembly)
| Каталог (RU, тёмная) | Каталог (EN, тёмная) | Каталог (EN, светлая) |
|:---:|:---:|:---:|
| <img src="docs/screenshots/web_dark_ru.png" width="280" /> | <img src="docs/screenshots/web_dark_en.png" width="280" /> | <img src="docs/screenshots/web_light_en.png" width="280" /> |

| Поиск и фильтрация | Экран деталей | Ничего не найдено |
|:---:|:---:|:---:|
| <img src="docs/screenshots/web_search_filter.png" width="280" /> | <img src="docs/screenshots/web_detail_light_en.png" width="280" /> | <img src="docs/screenshots/web_search_empty.png" width="280" /> |

### Desktop
| Поиск и фильтрация | Ничего не найдено |
|:---:|:---:|
| <img src="docs/screenshots/desktop_search_filter.png" width="340" /> | <img src="docs/screenshots/desktop_search_empty.png" width="340" /> |
