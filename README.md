# NerdTube

[![Android CI](https://github.com/rahilanw4r/nerdtube/actions/workflows/android.yml/badge.svg)](https://github.com/rahilanw4r/nerdtube/actions/workflows/android.yml)
[![Cloudflare API CI](https://github.com/rahilanw4r/nerdtube/actions/workflows/cloudflare.yml/badge.svg)](https://github.com/rahilAnw4r/nerdtube/actions/workflows/cloudflare.yml)
[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)
[![Release](https://img.shields.io/github/v/release/rahilanw4r/nerdtube?include_prereleases&label=Release)](https://github.com/rahilanw4r/nerdtube/releases)

**Discover. Watch. Learn. Organize.**

NerdTube is a privacy-first, account-free, online educational video discovery and streaming app for Android focused on long-form talks, lectures, documentaries, and technical deep dives.

---

## Download

Get the latest APK from [GitHub Releases](https://github.com/rahilanw4r/nerdtube/releases).

- **Package ID:** `com.bootscreen.nerdtube`
- **Minimum Android:** Android 8.0 (API 26)
- **Target SDK:** Android 16 (API 36)

---

## Core Principles

- **No accounts or sign-in** — open the app and start watching.
- **No ads, Shorts, or creator-economy clutter** — focused purely on long-form educational content.
- **Online catalogue** — discovery, categories, search, and related videos are fetched from the NerdTube Cloudflare Workers + D1 API (`nerdtube-api`).
- **Local-first personal data** — watch history, Continue Watching progress, Watch later, Liked videos, learning playlists, search history, and preferences stay strictly on-device in Room and `SharedPreferences`.
- **Official embedded playback** — video streaming uses YouTube's official `iframe_api` inside WebView; NerdTube does not download, proxy, or re-host video media.

---

## Features

- **Home & Explore**: Subject/preset filter chips, Continue Watching strip with progress bars, format & topic browsing, pull-to-refresh, infinite scroll, loading skeletons, and 3-dot video context menus.
- **Search**: Debounced online search with local search history and suggested technical topics.
- **Custom Player & Gestures**:
  - App-scoped `PlayerController` sharing a single WebView across expanded, mini-player, landscape fullscreen, and PiP transitions without reloading or pausing playback.
  - Native Compose `PlayerControlsOverlay` with auto-hide, double-tap seek, buffered + played progress seek bar, `CC` toggle/long-press, and finger-tracking swipe gestures (swipe up for landscape fullscreen, drag down to mini-player, swipe up/down in fullscreen to return to portrait).
  - Unified `PlayerSettingsSheet` with sliding sub-pages: best-effort Quality picker, Playback speed (`0.25x`–`2.0x`), Captions (all tracks + auto-translate search + caption size), Loop video, Sleep timer (including end of video), and Copy video URL.
  - Automatic Picture-in-Picture on Home (API 31+ `setAutoEnterEnabled`) with Previous / Play-Pause / Next `RemoteAction`s and `MediaSession` integration.
- **Queue & Library**: Play next, add to queue, reorder, shuffle, repeat one/all, autoplay first related video on queue end, local Learning Playlists, Watch later, Liked videos, History, and Watch Statistics.
- **Themes & Settings**: `System`, `Light`, `Dark`, `AMOLED`, Material You dynamic colors, compact feed, seek interval, privacy controls, Coil memory + disk cache clearing, and a **Creator & Developer** screen.

---

## Architecture & Tech Stack

| Layer | Technology |
| --- | --- |
| **UI** | Kotlin, Jetpack Compose, Material 3, Navigation Compose |
| **Local Persistence** | Room (KSP), `SharedPreferences` |
| **Media & WebView** | YouTube `iframe_api`, `androidx.webkit` (`DOCUMENT_START_SCRIPT`), `MediaSession`, Picture-in-Picture |
| **Networking & Images** | `HttpURLConnection`, `kotlinx.serialization`, Coil |
| **Catalogue Backend** | Cloudflare Workers + D1 (`cloudflare/`), FastAPI reference (`backend/`) |

---

## Build & Test

Requirements: **JDK 17** and **Android SDK 36**.

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Run Android lint
./gradlew lintRelease

# Build APKs & App Bundle
./gradlew assembleDebug assembleRelease bundleRelease
```

Optional: pass a custom catalogue API base URL at build time:

```bash
./gradlew assembleDebug -PnerdtubeApiBaseUrl="https://nerdtube-api.rahilanw4r.workers.dev"
```

---

## Documentation

- [Privacy Policy](docs/PRIVACY_POLICY.md)
- [Dataset & Attribution](docs/DATASET.md)
- [Architecture Decisions](docs/DECISIONS.md)
- [Contributing Guide](CONTRIBUTING.md)
- [Security Policy](SECURITY.md)

---

## Creator & Support

- **Lead Creator & Systems Architect:** Rahil Anwar ([`@RahilAnw4r`](https://t.me/RahilAnw4r))
- **Announcements & Changelog:** [BootScreen Labs on Telegram](https://t.me/BootScreenLabs)
- **Support Development:** [Buy Me a Coffee](https://buymeacoffee.com/rahilanwar)

---

## License & Attribution

- Code is licensed under the [Apache License 2.0](LICENSE).
- Catalogue metadata is powered by the public **HackerTube** catalogue (ODC-By v1.0).
- NerdTube is an independent project and is **not affiliated with HackerTube, Hacker News, Y Combinator, YouTube, or Google**.
