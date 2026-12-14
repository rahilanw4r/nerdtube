# NerdTube Cloudflare API

Cloudflare Workers + D1 implementation of the public, read-only NerdTube catalogue API.

## Required setup

1. Create a D1 database named `nerdtube-catalogue`.
2. Replace `REPLACE_WITH_D1_DATABASE_ID` in `wrangler.toml` with the database ID returned by Cloudflare.
3. From this directory run `npm install`.
4. Apply schema: `npx wrangler d1 migrations apply nerdtube-catalogue --remote`.
5. Deploy: `npm run deploy`.

The current API routes are:

- `GET /health`
- `GET /v1/meta`
- `GET /v1/categories`
- `GET /v1/home`
- `GET /v1/videos?type=&topic=&sort=recommended&limit=30&offset=0`
- `GET /v1/search?q=...`
- `GET /v1/videos/:vid`
- `GET /v1/videos/:vid/related`

The API intentionally has no accounts, sign-in, personal-library writes, or analytics endpoints. Likes, Watch Later, History, playlists, and preferences remain on the Android device.

## Important data note

The Worker code and schema are the API foundation. The production catalogue importer and Android response-contract migration are separate required steps; do not consider the service production-ready until the D1 database is populated and the API integration tests pass.
