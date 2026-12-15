# FrontierPass · Android
Первый прототип независимого анализа отзывов о заведениях.

## 0.5.0 — free local-first mode
- OpenStreetMap and Mangrove remain available; paid gateway is no longer exposed in the standard UI.
- Open review platforms manually from a venue, share user-selected text or images, import UTF-8 TXT or up to eight screenshots, edit OCR output, label sources, optionally enter ratings, and merge into a persistent venue.
- Offline OCR: Tesseract4Android 4.9.0 (Apache-2.0), bundled rus+eng tessdata_fast 4.1.0 models fetched at build time from pinned commit. No image upload. Review analysis remains local rule-based, not an LLM. No automated crawling or bypass of site restrictions.
- Google, Yandex, 2GIS, Flamp, Zoon and others are manual import sources, not automatic API integrations. User must verify extracted text, source, venue and review boundaries.
- Local setup: obtain the two traineddata files and LICENSE at the pinned revision in CI before Gradle assembleDebug.
- License links: https://github.com/adaptech-cz/Tesseract4Android ; https://github.com/tesseract-ocr/tessdata_fast

## 0.4.0 — optional multi-source gateway
- Read-only Rewio gateway in server/ with approved venue catalog and source attribution. API key, deployment and provider rights required; not active by default.
- Android multi-source search uses configured HTTPS gateway. See server/README.md.

## 0.3.0 — real places and reviews
- Keyless user-triggered Nominatim search (OSM attribution, in-memory cache, throttled requests, configurable HTTPS endpoint).
- Mangrove read-only open reviews, CC BY 4.0, text reviews only; rating conversion 0–100 to 1–5. Original review links and available author names.
- Reviewed places discovery: clear search and press «Места с отзывами · Mangrove», or enter place name; results may include opinion-text matches, grouped by exact subject URI. Open a card to fetch up to 100 reviews.
- Place search requires name and city. Coverage varies and no results are not a negative rating. No Google/Yandex/2GIS reviews or paid aggregator are connected. Additional licensed HTTPS API remains optional.
- No precise GPS collected. Explicit search queries go to configured geocoder or Mangrove; selected place subject goes to Mangrove. OpenStreetMap data ODbL. Not a production deployment; switch geocoder or self-host for larger traffic.
- Links: https://operations.osmfoundation.org/policies/nominatim/ ; https://www.openstreetmap.org/copyright ; https://docs.mangrove.reviews/ ; https://creativecommons.org/licenses/by/4.0/

## 0.2.1 — Android startup hotfix
- Removed unsupported Java Unicode regex flag and redundant inline case flags; Android ICU handles Unicode natively.
- CI installs and launches the compiled APK on an Android 35 emulator before publishing; checks foreground activity and initial home screen, and rejects app crashes.

## 0.2.0 — visual refresh
- Material 3-inspired custom native Views, editorial dark hero, tonal cards, vector icons, icon navigation, search filters, rating histogram, paged reviews and accessible minimum touch targets.
- Existing analysis, persistence and API contract preserved. Demo source marked clearly.
- Fixed missing Android SDK setup in CI.

## 0.1.0
- Нативное Android-приложение на Java, Android 8+.
- Поиск по локальному каталогу, отдельные демонстрационные заведения.
- Ручной импорт нескольких источников, анализ русских и английских отзывов на устройстве.
- Дедупликация одинаковых текстов внутри заведения; рейтинг только по явно указанным оценкам.
- Темы, положительные/отрицательные упоминания, распределение по источникам, исходные тексты, избранное и сравнение.
- Опциональный HTTPS API для лицензированных источников. По умолчанию не настроен.
- Автоматическая debug APK сборка на GitHub Actions.

Демонстрационные заведения и отзывы вымышлены. Анализ основан на правилах, не LLM, и может ошибаться на сарказме, сложных фразах и незнакомых словах. Отзывы импортируются только если пользователь вправе их использовать. Не загружаются автоматически с Google, Яндекса или 2ГИС; с 0.3.0 открытые отзывы Mangrove доступны онлайн. Локальное хранилище не отправляется наружу. При использовании API отправляется только поисковый запрос; API должен предоставлять разрешённые для такого использования данные.

## Build
JDK 17, Gradle 8.9, Android SDK 35. `gradle :app:assembleDebug`.
APK: `app/build/outputs/apk/debug/app-debug.apk`. CI: Actions → Android APK → artifact FrontierPass-0.5.0-debug.
Debug APK подписан тестовым ключом, не предназначен для Google Play.

## API
В разделе «Настройки» указывается HTTPS базовый URL без завершающего слеша. GET /v1/places?q=... возвращает:
```json
{"places":[{"id":"stable-123","name":"Название","address":"Город, адрес","category":"Кафе","reviews":[{"source":"Лицензированный источник","text":"Вкусная еда, но долго ждали","rating":4,"url":"https://example.org/review/1"}]}]}
```
rating 1–5 или null, url необязателен. API не включён в эту сборку, необходим отдельный backend и договоры с источниками. Не сохраняем ответы API в постоянное хранилище. Для production нужны авторизация API, политика конфиденциальности, полноценный анализ, разрешения источников и стабильная release-подпись.
