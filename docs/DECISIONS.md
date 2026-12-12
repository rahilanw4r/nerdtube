# Technical decisions

## Milestone 1 — project skeleton
- Kotlin DSL with Kotlin 2.2.20 and the Compose compiler plugin.
- Android Gradle Plugin 8.13.0, Gradle 8.13 and JDK 17.
- Navigation Compose typed routes backed by Kotlin serialization.
- Defer dependency injection until repositories and feature dependencies exist.
- Use a restrained evergreen accent over neutral light and dark surfaces. Refine against real content during UI milestones.
- The Settings affordance is present; its functional screen is deferred to Milestone 7.
- No dataset models, importer, database or networking code is introduced here. Read the published DATA.md before Milestone 2.

## Milestone 2 — HackerTube dataset and local persistence
- Schema source: the supplied official DATA.md inside the export dated 2026-10-31. No schema was inferred from third-party summaries.
- Room stores the documented video fields, per-comment mention fields (including all five stance values), co-recommendation edges, taxonomy areas/categories, and import metadata.
- The importer reads the ZIP directly from app assets and writes all records in one Room transaction. Mentions and related edges are inserted in batches of 500; the import state is written only after every required dataset file has been parsed.
- The app checks the dataset export date before importing, so a completed import is not repeated on each launch.
- CI downloads the exact supplied archive from the official export URL and verifies its SHA-256 before building. The binary archive is not committed as a Git blob; it is inserted into the APK as an asset during CI. If the upstream download changes, the checksum deliberately fails instead of silently packaging a different dataset.
- The embeddings matrix is retained for similarity generation; query-time natural-language semantic search is not claimed because the app has no query encoder.
- YouTube descriptions, duration, publication date, view/like counts and availability are not present in this export and must not be fabricated. Playback and thumbnails use the documented YouTube embed and image URLs.
- Dataset attribution: HackerTube and open-index/hacker-news; ODC-By 1.0. HN comment authors retain authorship of their comments.

## Milestone 3 — Home and Browse
- Home is driven entirely by the imported Room dataset: high recommendation score, a smaller-recommender "Hidden gems" section, and most-discussed videos.
- Browse supports title/channel/summary/reason keyword filtering, content type, primary topic, and sorting by dataset score, mention count, recommender count, or latest HN recommendation activity.
- The dataset does not contain a reliable YouTube upload date or duration. The UI therefore does not invent either and labels the date-based sort as recent Hacker News activity, not recent uploads.
- Thumbnails use the standard YouTube image endpoint derived from the dataset video ID and are loaded with Coil. Videos are not downloaded or re-hosted.
- Browse uses bounded result batches with a Load more control.

## Milestone 4 — video detail and playback
- Tapping a video opens a typed, video-ID-backed detail destination.
- Playback uses YouTube's official privacy-enhanced youtube-nocookie.com iframe embed. The app does not download, cache, proxy, or re-host video media.
- The detail screen displays only fields present in the installed export and attributes Hacker News comments to their authors with links to original discussions.
- The app can open the original YouTube URL externally as a fallback. Catalogue metadata and comments remain local/offline.

## Milestone 5 — indexed search
- Search uses SQLite FTS5 through AndroidX's bundled SQLite driver.
- Separate FTS5 indexes cover video metadata and Hacker News recommendation mentions. SQLite triggers keep both indexes synchronized.
- The 1-to-2 migration backfills both indexes. User input is tokenized into quoted AND-prefix terms; raw FTS operators are excluded and text is always bound as a parameter.
- Search ranking uses FTS5 BM25. This is local lexical search, not query-embedding semantic search.

## Milestone 6 — local library
- Liked videos, Watch later and watch history are stored in a local Room table keyed by video ID. No account, server, telemetry or cloud sync is introduced.
- Opening a video updates its last-watched timestamp. Like and Watch later actions are available on the detail screen.
- Clearing history only nulls viewing timestamps and preserves likes and Watch later entries. Database version 3 adds the library table through a 2-to-3 migration.

## Milestone 7 — settings and catalogue transparency
- Settings exposes the installed dataset export date and exact imported video, mention and related-link counts from Room metadata.
- Settings provides an explicit, confirmed watch-history clear action. It clears only viewing timestamps; likes and Watch later entries remain intact.
- The screen explains local-only library storage, dataset attribution, YouTube embed playback and NerdTube's non-affiliation.

## Milestone 8 — on-device personalised discovery
- Home adds a "Picked for you" shelf using the local related-video graph and the user's local library signals.
- Liked videos receive a 3x affinity weight, Watch later items 2x, and watch-history entries 1x. Shared-recommender counts weight each related edge; contributions from multiple seed videos are summed.
- Related-video edges are considered in both directions. Already liked, saved or watched videos and news items are excluded.
- Recommendations are deterministic, transparent dataset-based ranking. No data leaves the device.

## Milestone 9 — embedding-based related videos
- CI reads the official export's 384-dimensional BGE-small video embeddings and ID mapping, validates dimensions and row counts, normalizes vectors, and computes cosine similarity in bounded blocks.
- CI generates a compact JSONL index containing up to eight nearest video IDs per source video and packages it as an app asset. The embedding matrix itself is not shipped in the APK.
- The detail screen reads this index locally and presents a "More like this" section. This provides video-to-video similarity only; natural-language semantic search remains out of scope until an on-device query encoder is implemented.
- Similarity generation is deterministic and does not require a backend or transmit viewing activity.

## Milestone 10 — product polish
- Added a custom adaptive launcher icon using a restrained evergreen background and a simple NerdTube "N" mark; no YouTube branding is used.
- The detail destination now uses a back-arrow affordance rather than a Home glyph while retaining the existing navigation behavior.
- Settings reads the displayed app version from BuildConfig so the UI cannot silently drift from the Gradle version.
- App version 0.7.0 / versionCode 7 marks this polish pass. Release hardening, signing, store listing, privacy policy and manual device QA remain separate release-preparation work.
