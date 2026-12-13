# NerdTube

NerdTube is a privacy-oriented video discovery and learning app for long-form videos recommended in Hacker News discussions. No Shorts, no brainrot, no AI slop.

The product architecture is online-first: the public video catalogue, search, categories and recommendations are served by the NerdTube API. YouTube remains the video playback provider. No user account is required.

## Product principles

- No registration, sign-in or cloud profile.
- Catalogue browsing, search and recommendations are online.
- Likes, Watch later, watch history and preferences stay on the device.
- No personal library data is sent to the catalogue API.
- No advertising SDK, analytics SDK or tracking-based recommendation system.
- Video playback uses the official YouTube privacy-enhanced embed. NerdTube does not download, proxy, or re-host video media.

## Repository status

The self-hosted, read-only catalogue API and dataset importer are in `backend/`. The Android client migration is a separate in-progress step: the current Android build still uses the previous local Room catalogue and first-launch import. The bundled dataset must not be removed until the Android API client, screens, and end-to-end tests have replaced that path.

### Backend API

See [backend/README.md](backend/README.md) for local Docker deployment, dataset import, endpoints, and privacy/operations guidance.

The API serves:
- Home shelves
- Browse with type/topic filters and pagination
- Full-text search across video metadata and Hacker News recommendation discussions
- Video details and attributed recommendation comments
- Dataset-based related videos

It has no endpoints for user accounts, likes, Watch later, watch history, or other personal data.

## Android application

- Package ID: `com.bootscreen.nerdtube`
- Application name: NerdTube
- Minimum Android: 8.0 (API 26)
- Compile/target SDK: 36
- Kotlin, Jetpack Compose, Material 3, Room for private on-device data

The current client includes Home, Browse, Search, video details, official YouTube embeds, related videos, and a local personal Library. Until the online-client migration is complete, catalogue metadata is still imported into Room on first launch.

## Build

Requirements: JDK 17 and Android SDK 36.

```bash
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew test
```

The pinned HackerTube export is currently retained in `app/src/main/assets/hackertube-data.zip` to keep the existing Android client buildable during migration. It is not intended to remain inside the final online-first Android package.

## Dataset and attribution

The catalogue source is the public HackerTube export by Andrej Karpathy, based on the open-index Hacker News dataset.

- HackerTube: https://hackertube.org
- Source dataset: https://huggingface.co/datasets/open-index/hacker-news
- Export licence: Open Data Commons Attribution License (ODC-By) v1.0.
- Hacker News comments remain the work of their respective authors and are shown with attribution and links to original discussions.

The export does not provide reliable video duration, upload date, views, likes or current YouTube availability. NerdTube must not fabricate those values.

NerdTube is independent and is not affiliated with HackerTube, Andrej Karpathy, Hacker News, Y Combinator, YouTube or Google.
