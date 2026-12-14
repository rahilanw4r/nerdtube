# Deploying NerdTube API to Cloudflare Free

The Worker is deployed with GitHub Actions. The Cloudflare dashboard's Git integration is not used for production deployment; this repository's deployment workflow applies the D1 migration, optionally imports the catalogue, and then deploys the Worker.

## One-time Cloudflare setup

1. In Cloudflare, open **Workers & Pages → D1 SQL Database → Create database**.
2. Name it `nerdtube-catalogue`.
3. Copy the database UUID.
4. Create a Cloudflare API token with account-level **D1: Edit**, **Workers Scripts: Edit**, and **Account Settings: Read** permissions.
5. In GitHub, open **Settings → Secrets and variables → Actions → New repository secret** and add:
   - `CLOUDFLARE_API_TOKEN`
   - `CLOUDFLARE_ACCOUNT_ID`
   - `NERDTUBE_D1_DATABASE_ID`

Never commit these values or paste the API token into an issue or chat.

## First deployment

1. Open the repository's **Actions** tab.
2. Select **Deploy NerdTube Cloudflare API**.
3. Choose **Run workflow**.
4. Leave **Import the pinned catalogue into D1** enabled for the first deployment.
5. Start the workflow and wait for the D1 migration, dataset validation/import, and Worker deployment to finish.

The initial import is deliberately performed only when the workflow input is enabled. It clears and rebuilds the catalogue tables, so do not enable it for routine code deployments.

## Later deployments

Run the same workflow with **Import the pinned catalogue into D1** disabled. This applies pending schema migrations and deploys the Worker without re-importing all catalogue rows.

## API routes

- `GET /health`
- `GET /v1/meta`
- `GET /v1/categories`
- `GET /v1/home?limit=20&offset=0`
- `GET /v1/videos?limit=30&offset=0`
- `GET /v1/search?q=machine%20learning`
- `GET /v1/videos/{vid}`
- `GET /v1/videos/{vid}/related`

The Worker is read-only. Likes, Watch Later, History, playlists, and preferences remain on the Android device.

## Pointing Android builds at the deployed API

After the deployment workflow succeeds, copy the Worker URL shown in its deploy output. It will look like `https://nerdtube-api.<your-subdomain>.workers.dev`.

Pass that URL as a Gradle property when building Android:

```bash
./gradlew assembleDebug -PnerdtubeApiBaseUrl=https://nerdtube-api.<your-subdomain>.workers.dev
```

For a release build, use the same property with `assembleRelease bundleRelease`. Do not add a trailing slash. The Android app rejects an unconfigured placeholder URL and only accepts HTTPS.

The default GitHub CI build intentionally uses a placeholder until a real Worker URL exists. It verifies compilation and packaging, not live API connectivity.
