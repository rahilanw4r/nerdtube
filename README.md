# NerdTube

A minimal, fast native Android app for browsing the long-form YouTube videos that Hacker News commenters keep recommending to each other: talks, lectures, tutorials, documentaries.

NerdTube is an independent, unofficial app. Its data comes from the public HackerTube dataset (https://hackertube.org, by Andrej Karpathy). NerdTube is not affiliated with him, Hacker News, or YouTube. Use the name **NerdTube** and its own identity everywhere (app name, package, icon, store listing).

App name: **NerdTube**. Suggested package name: `com.bootscreen.nerdtube`.

---

## 1. Instructions for AI coding agents (read this first)

You are building this app from scratch in this repository. Work in small, verifiable steps and commit after each milestone.

Rules:
1. **No backend of our own.** The app is offline-first and uses the public HackerTube dataset as its data source.
2. **Do not invent the data schema.** Before writing any data code, fetch the dataset docs (`DATA.md` linked from https://hackertube.org/about) and the dataset download linked there. Model the Room entities on the real fields. If something is unclear, note it in `docs/DECISIONS.md` and pick the simplest option.
3. **Do not scrape hackertube.org HTML or the YouTube site.** Use only the published dataset and official YouTube embed/playback methods.
4. **Follow the design rules in section 5 strictly.** No generic "AI app" look.
5. Keep dependencies few and mainstream. Explain any addition in `docs/DECISIONS.md`.
6. After each milestone, make sure `./gradlew assembleDebug` and `./gradlew test` pass.

Start with Milestone 1 in section 6.

---

## 2. What the product is

HackerTube ranks and catalogs YouTube videos by how often Hacker News commenters recommend them, not by views or algorithms. Each video has context: category, type (talk, lecture, tutorial, documentary, music...), upload date, and the real HN comments that recommended it.

Facts about the original site, which our app should mirror in spirit:
- No account required. Likes, history and Watch later are stored locally on the device.
- Navigation on the website: Home, Longs, Liked, History, Watch later, Categories, Playlists, Settings, About.
- Filters: upload date (past year, 2020s, 2010s, 2000s) and type (Talk, Lecture, Tutorial, Documentary, Music, ...).
- Search is semantic on the website (understands topics, not only keywords).
- Settings include a thumbnail preference: a frame from the middle of the video vs the original uploader thumbnail.
- Every video shows the HN conversation behind the recommendation.
- Videos play through YouTube's privacy-enhanced embed.

---

## 3. Features

### v1 (MVP)
- **Home:** daily mix of classics, hidden gems and recent favorites (can be a seeded random pick per day).
- **Browse:** Longs, Categories, filters by type and decade, sort options.
- **Search:** ranked SQLite FTS5 search over titles, channels, topics, summaries and Hacker News recommendation comments.
- **Video detail:** player, metadata, topics, and the HN comments that recommended it with links to the original HN threads.
- **Library, all local:** Liked, History, Watch later.
- **Settings:** thumbnail style, theme (system/light/dark), clear history, dataset info and attribution.
- **Offline-first:** a compact copy of the dataset ships inside the app.

### v2
- Playlists (curated by topic, plus the user's own).
- Dataset auto-update in the background (WorkManager) when a newer dataset is published.
- Semantic search, only if the dataset includes embeddings or if a small on-device model is clearly worth it. Otherwise keep FTS.
- Share sheet, open in the YouTube app, Picture-in-Picture.
- Optional local backup/export of likes and watch later.

### Not in scope
- **No shorts, no short-video feed, no vertical swipe-to-scroll video UI.** NerdTube is long-form only, and the dataset contains no shorts. Do not add them or anything that resembles them.
- Accounts, cloud sync, ads, analytics, downloading videos, any YouTube scraping.

---

## 4. Tech stack

| Area | Choice |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Navigation | Navigation Compose (type-safe routes) |
| Architecture | MVVM, unidirectional data flow, single-activity |
| DI | Hilt (or Koin if simpler) |
| Local DB | Room, with FTS5 virtual table for search |
| Preferences | DataStore |
| Images | Coil |
| Networking (dataset update only) | OkHttp + kotlinx.serialization |
| Background work | WorkManager |
| Video | YouTube IFrame via a maintained player library (e.g. android-youtube-player) or a WebView embed using the privacy-enhanced domain (youtube-nocookie.com) |
| Min SDK | 26. Target latest stable SDK |

Suggested package layout:
```
app/
  data/        (Room entities, DAOs, dataset importer, repositories)
  domain/      (models, use cases)
  ui/
    theme/     (colors, type, shapes)
    home/ browse/ search/ detail/ library/ settings/
    components/ (VideoCard, FilterChips, CommentItem...)
  work/        (dataset update worker)
docs/
  DECISIONS.md
```

---

## 5. Design rules (minimal, not "AI slop")

The app should feel like a quiet, well-made reading tool for people who like technical content.

Do:
- Content first: thumbnails and titles carry the UI. Generous whitespace, strong typographic hierarchy.
- A neutral palette (near-white / near-black surfaces) with **one** restrained accent color. Support true dark mode.
- One good typeface pairing (e.g. Inter or Roboto Flex for UI; optionally a mono for metadata like duration and year).
- A consistent icon set: Material Symbols (outlined, one weight) throughout. No mixing icon styles.
- App icon: a simple monogram or glyph (for example a stylized "N" or a minimal thread/speech-bubble shape). Never a red play button or anything that resembles the YouTube logo.
- Subtle motion only: shared-element transition from card to detail, small press states.
- Real empty states and loading skeletons, not spinners everywhere.
- Accessible: 48dp touch targets, contrast AA, font scaling, TalkBack labels.

Don't:
- No purple-to-blue gradients, glassmorphism, neon glows, emoji as icons, or decorative blobs.
- No stock "robot/sparkle" imagery, no fake testimonials, no placeholder lorem ipsum in final UI.
- No cards inside cards inside cards. Keep depth flat with thin dividers or tonal surfaces.
- No gratuitous bottom sheets, carousels, or tooltips.

Screen sketch:
- Bottom navigation: Home, Browse, Search, Library. Settings from a top-bar icon.
- Video card: 16:9 thumbnail, title (max 2 lines), channel, then a single muted metadata line (type, year, length, HN mentions).

---

## 6. Milestones

1. **Project skeleton:** Gradle setup, theme, navigation with empty screens, CI-friendly build.
2. **Dataset import:** read the dataset docs, define entities, import into Room at first launch (from bundled asset), unit tests for the importer.
3. **Home + Browse:** lists, filters, sorting, thumbnail loading.
4. **Detail + player:** playback, metadata, HN comments with links out.
5. **Search:** FTS5 with ranking.
6. **Library:** likes, history, watch later with persistence.
7. **Settings + About:** thumbnail preference, theme, attribution and license text.
8. **Polish:** icons, transitions, empty/error states, accessibility pass, app icon.
9. **Release prep:** R8, signing config, Play Store listing text, privacy policy (the app collects no personal data).

---

## 7. Legal and attribution

- The HackerTube dataset is published under **ODC-By 1.0**. The app must credit "HackerTube" (hackertube.org) in an About screen and the Play listing, and link to the license.
- YouTube content must be played through official embeds/APIs and follow YouTube's Terms of Service and Developer Policies. Do not download or re-host video.
- Hacker News comments belong to their authors. Show them with attribution and a link to the original HN thread.
- Do not use the HackerTube or YouTube names or logos as the app's identity.
- Optional but recommended: message the original author to let them know about the app.

---


## Dataset and attribution

NerdTube packages the HackerTube export (2026-10-31) for offline browsing. The dataset is published under the Open Data Commons Attribution License (ODC-By) v1.0. Please credit **HackerTube** (https://hackertube.org) and **open-index/hacker-news** (https://huggingface.co/datasets/open-index/hacker-news). Hacker News data is provided by Y Combinator; comments remain the work of their authors. NerdTube is independent and is not affiliated with HackerTube, Hacker News, Y Combinator, YouTube or Google.

The export does not include YouTube descriptions, durations, publication dates, view/like counts or current availability. NerdTube does not fabricate those fields, scrape YouTube, or download/re-host videos. Video playback uses the privacy-enhanced YouTube embed.

## 8. Definition of done for v1

- Cold start under 2 seconds on a mid-range phone, fully usable offline except for video playback.
- All v1 features working, no crashes in a manual pass of every screen.
- Light and dark themes both checked.
- `./gradlew assembleRelease` succeeds.
