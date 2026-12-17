# NerdTube Dataset & Attribution

## Source Dataset

- **Repository path:** `backend/data/hackertube-data.zip`
- **Source:** HackerTube public data export
- **Export date:** `2026-10-31`
- **SHA-256:** `c61bd220d1f3899152f63e6b159eece612f4da49727cc9e970bebba70279892e`
- **Licence:** Open Data Commons Attribution License (ODC-By) v1.0

## Online Architecture (Not Bundled in APK)

The Android application **does not bundle** the offline dataset in the APK or AAB. Android CI explicitly verifies that `hackertube-data.zip` and `similar_videos.jsonl` are absent from all built Android packages.

Instead, the pinned dataset is exported and imported into the **Cloudflare D1** database (`nerdtube-catalogue`) served by the `nerdtube-api` Cloudflare Worker (`cloudflare/`). The Android client queries `/v1/home`, `/v1/categories`, `/v1/videos`, `/v1/search`, `/v1/videos/{vid}`, and `/v1/videos/{vid}/related` online.

## Attribution

Catalogue metadata is based on **HackerTube** (ODC-By v1.0). NerdTube does not download, cache, proxy, or re-host video media. Video playback is provided by YouTube's official embedded player (`iframe_api`).
