# Meloa

**YOUR MUSIC. YOUR WAY.** — Android向け完全オフライン・ローカル音楽プレイヤー。

<details>
<summary>Project status</summary>

- Current Android version: **v1.1.0**
- Platform: Android (Windows / Linux desktop editions are planned; not implemented yet)
- Minimum Android version: Android 10 (API 29)
- Primary device used for validation: Samsung Galaxy A25 5G / Android 16
- CI: GitHub Actions — Android build, unit tests, FFmpeg native build, APK checks and release signing verification

</details>

## Features

- **Local library:** MediaStore scanning, Room database, songs / albums / artists / folders / genres, sorting and Japanese-aware search.
- **Playback:** Media3 ExoPlayer, background playback, MediaSession, notifications, lock-screen and Bluetooth controls, queue management, shuffle / repeat and playback-state restoration.
- **Library management:** Normal and smart playlists, favorites, play counts, history and home-screen customization.
- **Lyrics and audio:** Embedded lyrics, synchronized LRC lyrics, system equalizer and sleep timer.
- **Backup:** Export / import of Meloa-managed data (playlists, favorites, play counts and settings). Music files themselves are not included.
- **Languages:** System default, Japanese and English.
- **Additional formats (v1.1.0):** WMA, AIFF / AIFF-C (uncompressed PCM), APE, ALAC, AC-3, E-AC-3 and DTS decoding paths using the implementations described in [FFmpeg integration](docs/FFMPEG.md).

## Privacy and design principles

- No `INTERNET` permission; normal operation is fully offline.
- No account, advertising, streaming or online metadata lookup.
- Original music files are read-only: Meloa does not edit, move or delete them.
- Backup archives contain Meloa-managed data only, not music files.

## Audio format verification

Implementation support and device-tested playback are different things. The table below intentionally does not label a format as device-verified until that exact format has been tested with a real file on a device.

| Format | Playback path | Verification status |
|---|---|---|
| MP3 / FLAC / WAV / AAC / M4A / OGG / OPUS | Android / Media3 standard path | Existing support; per-format regression testing remains device-dependent |
| WMA Standard (v1 / v2) | Custom ASF parser + FFmpeg | Automated parser/decoder fixtures; device test not recorded per format |
| WMA Professional / Lossless | Custom ASF parser + FFmpeg | Implementation path present; representative real-file testing remains outstanding |
| AIFF / AIFF-C (uncompressed PCM) | Custom parser + PCM conversion | Automated parser tests; device test not recorded per format |
| ALAC (.m4a) | Media3 MP4 extractor + FFmpeg decoder | Device test not recorded per format |
| APE (3.98+) | Custom parser + FFmpeg | Parser tests; representative real-file testing remains outstanding |
| AC-3 / E-AC-3 / DTS | Media3 standard path + FFmpeg fallback | Device test not recorded per format |
| WavPack and others | — | Not currently supported |

See [FFmpeg integration and limitations](docs/FFMPEG.md) and the [device test checklist](docs/DEVICE_TEST_CHECKLIST.md).

## Build and CI

The repository's **Android CI** workflow builds FFmpeg for Android, runs unit tests, assembles Debug and Release APKs, checks the offline manifest and native library alignment, and verifies the Release APK signature when signing secrets are configured.

- Run the workflow: GitHub Actions → **Android CI**
- Artifacts: `meloa-debug-apk`, `meloa-release-apk` (when signing is configured), `ffmpeg-android-libs`, `room-schemas`, and `unit-test-reports`.
- FFmpeg build requirements and LGPL distribution notes: [docs/FFMPEG.md](docs/FFMPEG.md).
- Release signing and safe update procedure: [docs/RELEASE.md](docs/RELEASE.md).

The project intentionally does not commit machine-local Gradle/Android SDK configuration, generated build output, or signing keys. CI provisions Gradle and the Android toolchain.

## Documentation

- [Documentation index](docs/README.md)
- [Product specification](docs/SPECIFICATION.md) (original v1.0 scope)
- [Architecture](docs/ARCHITECTURE.md)
- [Development roadmap](docs/ROADMAP.md)
- [Test plan](docs/TEST_PLAN.md)
- [Device test checklist](docs/DEVICE_TEST_CHECKLIST.md)
- [FFmpeg integration](docs/FFMPEG.md)
- [Release procedure](docs/RELEASE.md)
- [Changelog](CHANGELOG.md)
- [v1.1.0 release notes](docs/RELEASE_NOTES_v1.1.0.md)

## Known limitations

- Queue and playlist reordering uses up/down controls rather than drag-and-drop.
- Folder artwork such as `cover.jpg` depends on Android's thumbnail behavior.
- On Android 13+, LRC files outside a user-selected lyrics folder may not be visible through MediaStore.
- Embedded lyrics in Ogg / Opus are not supported; external LRC files can be used.
- FFmpeg native libraries are currently built for `arm64-v8a` only. Other ABIs do not have the FFmpeg decoding path.
- DRM-protected WMA and WMA Voice / Speech are not supported. See [FFmpeg limitations](docs/FFMPEG.md).

## Project direction

Android v1.1.0 is the current completed development milestone. The next planned product work is the desktop edition, starting with Windows, followed by Linux. Desktop implementation has not started; see [ROADMAP.md](docs/ROADMAP.md).
