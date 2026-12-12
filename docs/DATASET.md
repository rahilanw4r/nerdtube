# NerdTube dataset

## Canonical asset

- Repository path: `app/src/main/assets/hackertube-data.zip`
- Source: HackerTube public data export
- Export date: `2026-10-31`
- SHA-256: `c61bd220d1f3899152f63e6b159eece612f4da49727cc9e970bebba70279892e`
- Licence: Open Data Commons Attribution License (ODC-By) v1.0

The Android CI workflow verifies this checksum before every build. On the initial build, if the archive is absent, CI downloads the pinned export, verifies it, and commits the verified binary to the default branch. Subsequent builds use the repository copy and do not depend on the download endpoint remaining available.

## App packaging and import

The archive is stored in the repository under the Android app's assets directory. Gradle packages it into the APK and AAB. The app imports the archive into its local Room database on first launch; after import, discovery and search operate against local data.

CI also generates `similar_videos.jsonl` from the archive's embedding matrix and includes that derived index in the app package. The derived index is generated during the build and is not a second source-of-truth dataset.

The workflow checks the archive structure and verifies that both the source archive and generated similarity index are present inside the debug APK.

## Attribution

The export is based on HackerTube and the open-index Hacker News dataset. Hacker News comment text remains attributable to its original authors; the app presents author information and links to the original discussion where available.

NerdTube does not download, cache, proxy, or re-host video media. Video playback is provided by YouTube's official embedded player.
