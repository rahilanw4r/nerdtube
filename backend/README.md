# NerdTube API

A self-hostable, read-only catalogue API. It has no accounts, user profiles, likes, watch history, analytics, advertising, or personal-library endpoints.

## Requirements

- Docker Engine + Docker Compose (recommended), or Python 3.12.
- The pinned HackerTube archive at `app/src/main/assets/hackertube-data.zip`.

## Local deployment

From the repository root:

```bash
docker compose up --build -d
docker compose exec api python -m scripts.import_dataset /dataset/hackertube-data.zip
```

API documentation: http://localhost:8000/docs  
Health: http://localhost:8000/health  
Catalogue metadata: http://localhost:8000/v1/meta

The first import builds SQLite FTS5 indexes on the server. Re-importing replaces the catalogue transactionally. The source archive is mounted read-only; the database is persisted in the `nerdtube-data` Docker volume.

## Endpoints

- `GET /health`
- `GET /v1/meta`
- `GET /v1/home?limit=12`
- `GET /v1/categories`
- `GET /v1/videos?type=&topic=&sort=recommended&limit=30&offset=0`
- `GET /v1/search?q=distributed%20systems&limit=30&offset=0`
- `GET /v1/videos/{vid}`
- `GET /v1/videos/{vid}/related?limit=8`

All catalogue endpoints are public read-only GET requests. Pagination is bounded to 50 results per request. Search tokenizes and binds user input; it never interpolates user text into SQL.

## Privacy and operations

- Do not add account/authentication requirements to catalogue reads.
- Do not send Likes, Watch Later, History, or other personal library data to this API.
- Use HTTPS at the deployment edge (for example, Caddy or an existing reverse proxy).
- Restrict server access, apply OS updates, monitor disk space, and back up the database.
- Configure reverse-proxy access logs to avoid retaining full query strings; do not enable analytics.
- YouTube receives network/playback data when a user loads its thumbnails or embedded player. This API does not proxy YouTube.
- The API intentionally has no write endpoints.

## Android integration status

This backend is the first migration milestone. The current Android client still uses its local catalogue until the API client and screens are migrated in a separate, testable change. Do not remove the APK dataset or first-launch import until that client migration is complete.
