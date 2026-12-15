# FrontierPass review gateway
Read-only adapter for sources returned by Rewio, including Yandex Maps, Google Maps, 2GIS, Zoon and others on your plan.

1. Get a read-only API key at https://app.rewio.ru/ and confirm redistribution/analysis rights for a consumer app with the provider.
2. Add exact venue and platform URLs in Rewio. Never merge different branches.
3. Copy catalog.example.json to catalog.json and populate approved venues, e.g. [{"object_id":123,"name":"Название","address":"Город, адрес","category":"Ресторан"}]. Replace ID with actual Rewio ID.
4. Set REWIO_API_KEY in server environment or secret manager, never commit it. Set CATALOG_PATH to the real catalog and run python3 gateway.py, or build Dockerfile and mount config read-only.
5. Put behind an HTTPS reverse proxy with access controls and rate limits. Not for direct unrestricted public exposure. Default host localhost.
6. In Android Settings > Сервер отзывов enter HTTPS base URL. Search by name and city.

Only approved catalog entries are searchable. One match per query in this MVP; up to 200 recent text reviews, no persistent review storage. No automatic registration, scraping or billing operations. Empty catalog returns no results; upstream errors return 502.
Tests: python3 -m unittest discover -s server -p 'test_*.py'
Docs: https://docs.rewio.ru/quickstart/ ; https://docs.rewio.ru/reviews/list/ ; https://docs.rewio.ru/sources/list/
