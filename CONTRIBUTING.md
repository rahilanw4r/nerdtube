# Contributing to NerdTube

Thank you for your interest in contributing to NerdTube!

## Getting Started

1. Fork the repository and create a branch from `main`.
2. Ensure you have **JDK 17** and **Android SDK 36** installed.
3. Open the project in Android Studio or build from the terminal.

## Verification Checklist

Before opening a pull request, please verify:

```bash
./gradlew testDebugUnitTest
./gradlew lintRelease
./gradlew assembleDebug
```

- Keep all personal user data (history, likes, playlists, preferences) strictly on-device.
- Do not bundle offline catalogue datasets in Android `assets/`.
- Do not add ads, tracking SDKs, or mandatory sign-in flows.
- Do not modify `cloudflare/` infrastructure or deployment workflows unless your PR specifically targets the catalogue worker and has been tested against `cloudflare/` CI.

## Code Style

- Follow standard Kotlin and Jetpack Compose / Material 3 conventions.
- Keep `PlayerController` as the single app-scoped owner of the playback `WebView`.
- Add unit tests in `app/src/test/` for new data mapping, parsing, or player logic.

## License

By contributing, you agree that your contributions will be licensed under the [Apache License 2.0](LICENSE).
