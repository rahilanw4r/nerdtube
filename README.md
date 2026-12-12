# NerdTube

NerdTube is an offline-first Android video discovery app for long-form videos recommended in Hacker News discussions. It is designed for talks, lectures, tutorials, documentaries and other substantial videos—not short-form feeds.

The app is independent and unofficial. Its catalogue is based on the public HackerTube export by Andrej Karpathy and the open-index Hacker News dataset.

## Current functionality

- Home shelves for highly recommended videos, hidden gems and frequently discussed videos.
- On-device recommendations based on videos you like, save or watch.
- Browse by content type and topic, with sorting and paginated results.
- Full-text search using SQLite FTS5 across video metadata and recommendation discussions.
- Video detail pages with official YouTube privacy-enhanced embeds, metadata and attributed Hacker News recommendation comments.
- Related-video suggestions generated from the dataset's precomputed embedding vectors.
- Local Watch later, Liked and History lists.
- Light and dark appearance following the Android system setting.
- First-launch dataset import into Room; the catalogue is available offline after import.

## Privacy and network use

- No NerdTube account, developer backend, cloud sync, ads SDK or analytics SDK.
- Likes, Watch later and viewing history are stored in the app's local database.
- Android automatic app-data backup is disabled.
- Internet access is used for YouTube thumbnails and official YouTube embedded playback. Google/YouTube may receive technical and playback data under their own policies.
- NerdTube does not download, cache, proxy or re-host video media and does not scrape YouTube.

## Data limitations

The bundled HackerTube export does not provide reliable video duration, upload date, view count, like count or current YouTube availability. NerdTube does not invent these values. Some videos may not play because their owners disable embedding or because YouTube applies age, region or account restrictions; use the external YouTube fallback when available.

The app's text search is ranked full-text search, not live semantic natural-language search. Related-video suggestions use precomputed dataset embeddings and do not run a query-embedding model on the device.

## Build

Requirements: JDK 17 and Android SDK 36.

```bash
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew test
```

### Running locally

The verified HackerTube archive is stored at `app/src/main/assets/hackertube-data.zip` and packaged inside the APK. GitHub Actions verifies its SHA-256 checksum before every build; if the file is missing on a clean checkout, CI downloads the pinned archive and commits the verified copy to the default branch. The build also generates `app/src/main/assets/similar_videos.jsonl` from the archive and packages that index in the APK. A CI verification step checks that both assets are actually present in the built APK.

For a local build, check out the repository after the dataset asset has been committed. If you are building before that initial CI commit, download the pinned archive (SHA-256 `c61bd220d1f3899152f63e6b159eece612f4da49727cc9e970bebba70279892e`) into `app/src/main/assets/hackertube-data.zip`, then generate the similarity index with `python scripts/build_similarity.py app/src/main/assets/hackertube-data.zip app/src/main/assets/similar_videos.jsonl`.

The GitHub Actions workflow downloads the pinned HackerTube archive, verifies its SHA-256 checksum, generates the local nearest-neighbour index and builds debug APK, release APK and AAB artifacts. Release outputs are unsigned unless a signing configuration is added.

## Attribution and licensing

- HackerTube: https://hackertube.org
- Source dataset: https://huggingface.co/datasets/open-index/hacker-news
- HackerTube export: Open Data Commons Attribution License (ODC-By) v1.0.
- Hacker News comments remain the work of their respective authors and are shown with attribution and links to the original discussion.

NerdTube is not affiliated with HackerTube, Andrej Karpathy, Hacker News, Y Combinator, YouTube or Google.
