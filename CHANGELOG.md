# Changelog

## 1.1.0
### Added
- **WMA playback path** (WMA Standard / Professional / Lossless) using FFmpeg decoders and a custom ASF (Windows Media) container parser.
- AIFF / AIFF-C (uncompressed PCM) parsing and playback, APE (Monkey's Audio 3.98+) parsing and playback, and FFmpeg decoder paths for ALAC, AC-3, E-AC-3 and DTS.
- Extraction of duration and tags (title, artist, album, etc.) from WMA / AIFF / APE files when Android's standard media scanner cannot provide them.
- On-device playback diagnostic logs, a dedicated message when FFmpeg is unavailable, and FFmpeg status in Settings.
- CI support for a pinned FFmpeg build (LGPL configuration check), caching, arm64-v8a / 16 KB page-alignment / APK-size checks, and Room schema artifacts.
- Documentation for FFmpeg architecture, build configuration, licensing and limitations.

### Changed
- `versionName = 1.1.0` / `versionCode = 2`. The application ID and existing release-signing configuration remain unchanged from v1.0.0.
- MediaStore scanning accepts WMA / AIFF / APE entries even when Android reports a zero duration.
- FFmpeg native libraries are packaged for `arm64-v8a` only.

### Compatibility
- No Room schema migration; no destructive database migration.
- DataStore and backup format remain unchanged.

### Verification
- Android CI run #9 succeeded: unit tests, Debug APK and Release APK build completed; native library and manifest checks ran as part of the workflow.
- The owner has confirmed that the v1.1.0 app installs and is usable on the Galaxy A25 5G / Android 16.
- This general device-use confirmation is not a per-codec certification. Do not mark an individual audio format as device-verified until it has been tested with a representative real file; use `docs/DEVICE_TEST_CHECKLIST.md` to record those results.

## 1.0.0
### Added
- Language setting (system default / Japanese / English), including Android 13+ per-app language configuration.
- Settings reorganized into General / Library / Playback / Audio / Home / Data.
- Release signing through environment variables, signature verification in CI, signing-key creation workflow and release documentation.
- CI check for the absence of the `INTERNET` permission in merged Release and Debug manifests.
- Dedicated play-count rule and localization consistency tests.

### Fixed
- Playlist deletion dialog displayed a literal interpolation expression instead of the playlist name.
- Unknown artist / album / genre / folder labels now follow the selected language.
- Unset artist / genre grouping keys no longer depend on the display language.
- Smart playlist artist / genre filters compare against actual tag values rather than display placeholders.

### Changed
- UI strings, errors, toasts and backup messages were moved into localized resources.
