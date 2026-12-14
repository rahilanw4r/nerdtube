# NerdTube

NerdTube is a privacy-first, account-free, online educational video discovery and viewing app for Android focused on long-form talks, lectures, documentaries, and technical deep dives.

**Discover. Watch. Learn. Organize.**

## Product principles

- No registration, sign-in, or cloud profile.
- No advertisements, Shorts/Reels, or creator-economy clutter.
- Catalogue discovery, search, and related videos are fetched online.
- Watch history, Continue Watching progress, Watch later, Liked videos, learning playlists, search history, and preferences stay strictly on-device in Room and SharedPreferences.
- Video playback uses YouTube's official `iframe_api` inside WebView. NerdTube does not download or re-host video media.

## Android application

- Package ID: `com.bootscreen.nerdtube`
- Minimum Android: 8.0 (API 26)
- Compile/target SDK: 36
- Stack: Kotlin, Jetpack Compose, Material 3, Navigation Compose, Room (KSP), Coil, Kotlinx Serialization

### Implemented features

- **Home**: Subject/preset filter chips, Continue Watching strip with progress bars, pull-to-refresh, infinite scroll, loading skeletons, and 3-dot video context menus.
- **Explore**: Format and subject browsing with sorting (`Recommended`, `Most popular`, `Recently added`, `Most viewed`, `Upload date`).
- **Search**: Debounced online search with local search history, suggested topics, and duration/sort filters.
- **Video Player & Mini-Player**: App-scoped `PlayerController` with persistent Mini-Player across all screens (including Search and Settings), finger-tracking swipe-to-minimize / swipe-to-fullscreen gestures, double-tap seek, buffered + played seek bar, unified `PlayerSettingsSheet` (best-effort quality picker, full `0.25x`–`2.0x` playback speed, captions with auto-translate and font size, loop video, sleep timer, copy URL), Picture-in-Picture (auto-enter on Home on API 31+ with RemoteActions), and `MediaSession`.
- **Queue**: Play next, add to queue, reorder, remove, clear, shuffle, repeat one/all, and autoplay next (playing the first related video when the queue ends).
- **Library & Learning Stats**: Local Learning Playlists (create, rename, delete, reorder, play all, shuffle), Watch later, Liked videos, History (search & clear), and local Watch Statistics.
- **Settings & Developer**: Appearance (`System`, `Light`, `Dark`, `AMOLED`, `Dynamic colors`, `Compact interface`, `Video frame thumbnails`), Playback (`Autoplay`, `Remember position`, `Keep screen on`, `PiP`, `Default speed`, `Seek interval`), Privacy (`Pause watch/search history`, clear actions, reset hidden recommendations), Storage (`Clear thumbnail/metadata cache` including Coil memory & disk cache), and **Creator & Developer** (`@RahilAnw4r`, BootScreen Labs, GitHub, Buy Me a Coffee, Privacy Policy).

## Build & test

Requirements: JDK 17 and Android SDK 36.

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew assembleRelease
```

## Attribution

Catalogue metadata is powered by the public HackerTube catalogue (ODC-By v1.0). NerdTube is independent and is not affiliated with HackerTube, Hacker News, Y Combinator, YouTube, or Google.
