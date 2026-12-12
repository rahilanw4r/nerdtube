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

- Schema source: the supplied official `DATA.md` inside the export dated 2026-10-31. No schema was inferred from third-party summaries.
- Room stores the documented video fields, per-comment mention fields (including all five stance values), co-recommendation edges, taxonomy areas/categories, and import metadata.
- The importer reads the ZIP directly from app assets and writes all records in one Room transaction. Mentions and related edges are inserted in batches of 500; the import state is written only after every required dataset file has been parsed.
- The app checks the dataset export date before importing, so a completed import is not repeated on each launch.
- CI downloads the exact supplied archive from the official export URL and verifies its SHA-256 before building. The binary archive is not committed as a Git blob; it is inserted into the APK as an asset during CI. If the upstream download changes, the checksum deliberately fails instead of silently packaging a different dataset.
- The embeddings matrix is not imported into Room in this milestone. It is retained for a future semantic-search decision; v1 search remains planned as SQLite FTS.
- YouTube descriptions, duration, publication date, view/like counts and availability are not present in this export and must not be fabricated. Playback and thumbnails use the documented YouTube embed and image URLs.
- Dataset attribution: HackerTube and open-index/hacker-news; ODC-By 1.0. HN comment authors retain authorship of their comments.

## Milestone 3 — Home and Browse

- Home is driven entirely by the imported Room dataset: high recommendation score, a smaller-recommender "Hidden gems" section, and most-discussed videos.
- Browse supports title/channel/summary/reason keyword filtering, content type, primary topic, and sorting by dataset score, mention count, recommender count, or latest HN recommendation activity.
- The dataset does not contain a reliable YouTube upload date or duration. The UI therefore does not invent either and labels the date-based sort as recent Hacker News activity, not recent uploads.
- Thumbnails use the standard YouTube image endpoint derived from the dataset video ID and are loaded with Coil. Videos are not downloaded or re-hosted.
- Browse uses bounded result batches with a Load more control. Search remains a simple local LIKE query in this milestone; proper SQLite FTS5 is Milestone 5.
- Video detail navigation and playback are intentionally deferred to Milestone 4.


## Milestone 4 — video detail and playback

- Tapping a video from Home or Browse opens a typed, video-ID-backed detail destination.
- Playback is an Android WebView containing YouTube's official privacy-enhanced `youtube-nocookie.com` iframe embed. Playback requires a user gesture; the app does not download, cache, proxy, or re-host video media.
- The detail screen displays only fields present in the installed HackerTube export: title, channel, summary, recommendation rationale, content type, level, primary topic, tags, HN recommendation counts and year range. It does not fabricate duration, upload date, view count, or availability.
- Recommendation comments are loaded from the local Room mentions table and attributed to their Hacker News author, month and story title. Each entry links to its original HN discussion URL; the featured comment can link directly to its comment ID.
- The app can open the original YouTube URL externally as a fallback. Internet permission is required for remote thumbnails and embedded playback; catalogue metadata and comments remain local/offline.


## Milestone 5 — indexed search
- Search uses SQLite FTS5 through AndroidX's bundled SQLite driver, avoiding dependence on the device manufacturer's SQLite build.
- Separate FTS5 indexes cover video metadata and the full text of Hacker News recommendation mentions. SQLite triggers keep both indexes synchronized with Room inserts, updates and deletes.
- The 1-to-2 database migration backfills both indexes for existing installs; new installs create the indexes after Room creates the base tables.
- User input is tokenized into quoted AND-prefix terms. Raw FTS operators and column expressions are not accepted from user input.
- Search ranking uses FTS5 BM25 relevance. Browse filters and sorting remain available; blank Browse queries use the normal catalogue query.
- Search is local and works offline. This is lexical full-text search, not semantic/vector search.


## Milestone 5 — indexed search implementation notes
- The Room DAO exposes FTS5 search through a parameterized raw query because the virtual FTS tables are installed by SQL migrations/callbacks rather than declared as Room entities. User text is converted to quoted AND-prefix tokens before binding to MATCH; it is never interpolated into SQL.
- Search ranks matching video metadata and recommendation-comment text with FTS5 BM25, deduplicates video IDs and uses dataset score as a tie-breaker.
- CI compile-time validation caught that Room cannot validate a query against virtual tables absent from its entity model; the DAO now uses @RawQuery with bound parameters while keeping the FTS schema managed centrally.

## Milestone 6 — local library
- Liked videos, Watch later and watch history are stored in a local Room table keyed by video ID. No account, server, telemetry or cloud sync is introduced.
- Opening a video updates its last-watched timestamp. Like and Watch later actions are available on the detail screen; the Library screen exposes three lists with per-item removal and history clearing.
- Clearing history only nulls viewing timestamps and preserves likes and Watch later entries. Database version 3 adds the library table through a 2-to-3 migration; the existing 1-to-2 FTS migration remains intact.

## Milestone 7 — settings and catalogue transparency
- Settings exposes the installed dataset export date and the exact imported video, mention and related-link counts from Room metadata.
- Settings provides an explicit, confirmed watch-history clear action. It clears only viewing timestamps; likes and Watch later entries remain intact.
- The screen explains local-only library storage, dataset attribution, YouTube embed playback and NerdTube's non-affiliation. No account, analytics, cloud sync or media downloading is introduced.
- App version 0.5.0 corresponds to this milestone.

## Milestone 8 — on-device personalised discovery
- Home adds a "Picked for you" shelf using the local related-video graph from the HackerTube export and the user's local library signals.
- Liked videos receive a 3x affinity weight, Watch later items 2x, and watch-history entries 1x. Shared-recommender counts weight each related edge; contributions from multiple seed videos are summed.
- Related-video edges are considered in both directions so a one-way stored edge can still inform discovery.
- Videos already liked, saved for later or watched are excluded from the personalised shelf. News items are excluded, consistent with the long-form discovery focus.
- Recommendations are deterministic, transparent dataset-based ranking—not an AI model or a claim about user interests beyond the stored signals. No data leaves the device.
- Home refreshes on resume so returning from a video detail reflects the latest library state. No schema migration is needed; app version 0.6.0.
