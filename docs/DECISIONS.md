# Technical decisions

## Milestone 1 — project skeleton
- Kotlin DSL with Kotlin 2.2.20 and the Compose compiler plugin.
- Android Gradle Plugin 8.13.0, Gradle 8.14.9 (CI wrapper setup) and JDK 17.
- Navigation Compose typed routes backed by Kotlin serialization.
- Use a restrained evergreen accent over neutral light and dark surfaces.

## Milestone 2 — HackerTube dataset and local persistence
- Schema source: the official DATA.md inside the export dated 2026-10-31.
- Room stores documented video fields, recommendation mentions, co-recommendation edges, taxonomy and import metadata.
- The importer reads the ZIP from app assets and writes records in one Room transaction, with mentions and related edges inserted in batches of 500.
- The pinned official archive is committed at `app/src/main/assets/hackertube-data.zip`; CI verifies its SHA-256, ZIP integrity and required entries, then verifies it is packaged unchanged in the APK and AAB.
- The embeddings matrix is retained for similarity generation; query-time natural-language semantic search is not claimed because the app has no query encoder.
- The dataset does not contain YouTube duration, publication date, view/like counts or current availability. The app must not fabricate those fields.
- Dataset attribution: HackerTube and open-index/hacker-news; ODC-By 1.0. HN comment authors retain authorship of their comments.

## Milestone 3 — Home and Browse
- Home includes recommended, hidden-gem and most-discussed shelves.
- Browse supports keyword filtering, content type, primary topic and dataset-based sorting.
- Date-based sorting is explicitly recent Hacker News activity, not recent YouTube uploads.
- Thumbnails use YouTube image URLs and Coil. Videos are not downloaded or re-hosted.
- Browse uses bounded result batches with Load more.

## Milestone 4 — video detail and playback
- Tapping a video opens a typed, video-ID-backed detail destination.
- Playback uses YouTube's official privacy-enhanced youtube-nocookie.com iframe embed.
- Detail displays only fields present in the dataset and attributes Hacker News comments with links to original discussions.
- Catalogue metadata and comments remain local/offline; playback and thumbnails require internet access.

## Milestone 5 — indexed search
- Search uses SQLite FTS5 through AndroidX's bundled SQLite driver.
- Separate FTS5 indexes cover video metadata and Hacker News recommendation mentions; triggers keep them synchronized.
- User input is tokenized into quoted AND-prefix terms, raw FTS operators are excluded, and text is bound as a parameter.
- Search ranking uses FTS5 BM25. This is local lexical search, not query-embedding semantic search.

## Milestone 6 — local library
- Liked videos, Watch later and watch history are stored in a local Room table. No account, server, telemetry or cloud sync is introduced.
- Opening a video updates its last-watched timestamp. Clearing history preserves likes and Watch later entries.
- Database version 3 adds the library table through a 2-to-3 migration.

## Milestone 7 — settings and catalogue transparency
- Settings exposes the installed dataset export date and exact imported record counts.
- Settings provides a confirmed watch-history clear action.
- The screen explains local storage, dataset attribution, YouTube embed playback and non-affiliation.

## Milestone 8 — on-device personalised discovery
- Home adds a "Picked for you" shelf using the local related-video graph and local library signals.
- Liked videos receive a 3x affinity weight, Watch later items 2x, and history entries 1x. Shared-recommender counts weight each edge.
- Related-video edges are considered in both directions. Already liked, saved or watched videos and news items are excluded.
- Recommendations are deterministic and calculated on-device.

## Milestone 9 — embedding-based related videos
- CI reads the export's 384-dimensional BGE-small video embeddings and ID mapping, validates dimensions and row counts, normalizes vectors, and computes cosine similarity in bounded blocks.
- CI generates a compact JSONL index containing up to eight nearest video IDs per source video and packages it as an app asset.
- The detail screen reads this index locally. This provides video-to-video similarity only; natural-language semantic search remains out of scope until an on-device query encoder is implemented.

## Milestone 10 — product polish
- Added a custom adaptive launcher icon without YouTube branding.
- Detail navigation uses a back-arrow affordance.
- Settings reads the app version from BuildConfig.
- App version 0.7.0 / versionCode 7 marks this polish pass.

## Milestone 11 — release preparation
- Release builds enable R8 code shrinking and resource shrinking using Android's optimized default ProGuard configuration.
- Custom ProGuard rules preserve source/line metadata for crash diagnostics. Room and Kotlin serialization use generated implementations; the player uses WebView without a JavaScript bridge.
- CI builds debug and minified release APKs and runs unit tests.
- Release artifacts are unsigned. Signing keys must be supplied through protected CI secrets or a secure local release environment and must never be committed.
- Added a privacy policy draft and Play Store listing draft. Before publication, the developer must host the policy publicly, add a monitored support/privacy contact, complete Play Console Data safety declarations, and review all store assets.
- The privacy policy distinguishes local app storage from information Google/YouTube may process when thumbnails or embedded playback are requested.
- Passing CI is not a substitute for manual testing of the minified release on physical devices.

## Milestone 12 — Play distribution package
- CI also builds the Android App Bundle (AAB) using bundleRelease and uploads it as a separate unsigned artifact alongside debug and release APKs.
- The AAB is a packaging validation artifact, not a Play-uploadable signed release. Configure protected signing credentials and verify the signed AAB before any store submission.

## Milestone 13 — reliability and structure

> Historical decisions above are superseded where they conflict with the current repository configuration or dataset packaging details.
- The catalogue import runs in a process-wide runner, so rotating the screen no longer cancels it. Progress and failures are shown in-app (`ImportGate`) with a retry button; failures are also logged for diagnostics.
- The splash is held only while the app checks whether an import is needed; longer import progress is displayed in-app.
- Screens no longer contain SQL. `CatalogueRepository` is the read entry point; Home, Browse and Search have ViewModels. Search SQL lives in `SearchSql` and is unit tested. Library, Settings and Detail still read the DAO directly.
- Browse no longer duplicates Search: Browse is filters and sorting only, Search is text search.
- Topic chips are the 40 most common topics, not the first 30 alphabetically. Paged queries sort by `vid` last so pages cannot repeat rows.
- Added a thumbnail style setting (uploader thumbnail or a frame from the middle of the video).
- Room annotation processing uses KSP. The Gradle wrapper JAR is committed and the standard wrapper scripts replace the bootstrap script.
