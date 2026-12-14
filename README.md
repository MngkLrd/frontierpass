# FrontierPass · Android
Первый прототип независимого анализа отзывов о заведениях.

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

Демонстрационные заведения и отзывы вымышлены. Анализ основан на правилах, не LLM, и может ошибаться на сарказме, сложных фразах и незнакомых словах. Отзывы импортируются только если пользователь вправе их использовать. Не загружаются автоматически с Google, Яндекса или 2ГИС. Локальное хранилище не отправляется наружу. При использовании API отправляется только поисковый запрос; API должен предоставлять разрешённые для такого использования данные.

## Build
JDK 17, Gradle 8.9, Android SDK 35. `gradle :app:assembleDebug`.
APK: `app/build/outputs/apk/debug/app-debug.apk`. CI: Actions → Android APK → artifact FrontierPass-0.2.1-debug.
Debug APK подписан тестовым ключом, не предназначен для Google Play.

## API
В разделе «Настройки» указывается HTTPS базовый URL без завершающего слеша. GET /v1/places?q=... возвращает:
```json
{"places":[{"id":"stable-123","name":"Название","address":"Город, адрес","category":"Кафе","reviews":[{"source":"Лицензированный источник","text":"Вкусная еда, но долго ждали","rating":4,"url":"https://example.org/review/1"}]}]}
```
rating 1–5 или null, url необязателен. API не включён в эту сборку, необходим отдельный backend и договоры с источниками. Не сохраняем ответы API в постоянное хранилище. Для production нужны авторизация API, политика конфиденциальности, полноценный анализ, разрешения источников и стабильная release-подпись.
