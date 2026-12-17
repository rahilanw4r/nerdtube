# NerdTube Privacy Policy

**Effective date:** 17 December 2026

NerdTube is a privacy-first, account-free educational video discovery application. This policy describes how information is handled by the app and by third-party services used to display video thumbnails and playback.

## Information Handled by NerdTube

NerdTube does not require an account or sign-in. The app does not include advertising SDKs, analytics SDKs, or developer-operated user tracking, and does not upload your personal viewing activity to any server.

The following information is stored strictly locally on your device in Room and `SharedPreferences`:
- Videos you like and videos saved to Watch later.
- Your local learning playlists and queue.
- Your local watch history and playback resume positions.
- Your local search history and hidden recommendation preferences.
- Your app appearance and playback settings.

You can pause watch/search history or clear any of this local data at any time in **Settings → Privacy**.

## Online Catalogue & Third-Party Services

NerdTube fetches public video metadata, categories, search results, and related-video lists from its online catalogue API (`https://nerdtube-api.rahilanw4r.workers.dev`) without sending personal identifiers or account credentials.

NerdTube loads video thumbnails from YouTube image hosts and plays videos using YouTube's official embedded player (`iframe_api`). When you load thumbnails or play a video, your device connects directly to Google/YouTube infrastructure. Those services may receive technical information such as your IP address, device/browser information, and playback interactions, and may use cookies or similar technologies under their own policies.

NerdTube can also open a video in an external app or browser when you tap **Open in YouTube** or **Share**.

Review Google's privacy policy at https://policies.google.com/privacy and YouTube's privacy information at https://www.youtube.com/howyoutubeworks/our-commitments/protecting-user-data/.

## Permissions

NerdTube requests only `INTERNET` permission to fetch the online catalogue, load thumbnails, and stream videos via the embedded YouTube player. It does not request access to contacts, location, microphone, camera, or device storage.

## Data Retention and Deletion

Your likes, Watch later entries, playlists, search history, and watch history remain in the app's local database until you remove them, clear them in **Settings → Privacy**, or uninstall the app. NerdTube disables Android cloud backup and device-to-device data extraction for its app data.

## Children

NerdTube is a general-audience educational video discovery tool and is not designed specifically for children. Parents and guardians should supervise children's use of third-party video services.

## Contact

For privacy or security questions, contact the maintainer via GitHub Issues at https://github.com/rahilanw4r/nerdtube/issues or Telegram at https://t.me/RahilAnw4r.
