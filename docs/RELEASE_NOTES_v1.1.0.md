# Meloa Android v1.1.0

**YOUR MUSIC. YOUR WAY.**

Meloa v1.1.0 extends the Android offline music player with additional local audio-format decoding paths while preserving the existing offline-first product principles.

## Highlights

- WMA decoding through FFmpeg and a custom ASF container parser.
- AIFF / AIFF-C (uncompressed PCM) and APE parsing and playback paths.
- FFmpeg decoder paths for ALAC, AC-3, E-AC-3 and DTS.
- Additional metadata and duration extraction for formats that Android's media scanner may not fully recognize.
- FFmpeg availability diagnostics and playback error logging.
- CI builds the pinned FFmpeg configuration and checks native library ABI / 16 KB page alignment.

## Compatibility and privacy

- Android 10 (API 29) and later.
- Release application ID remains `app.meloa.player`.
- Update from v1.0.0 using the existing signing key; do not uninstall first if preserving app data.
- No `INTERNET` permission. Original music files remain read-only.
- FFmpeg native decoding is packaged for `arm64-v8a`; other ABIs do not receive the FFmpeg path.

## Verification

Android CI run #9 succeeded, including unit tests and Debug / Release APK assembly. The owner installed the Release APK on a Galaxy A25 5G running Android 16 and confirmed that the app is usable.

This general usability confirmation is not a codec-by-codec certification. Consult [DEVICE_TEST_CHECKLIST.md](DEVICE_TEST_CHECKLIST.md) for per-format real-file testing. In particular, WMA Professional / Lossless and APE still require representative real-file validation.

## Known limitations

- DRM-protected WMA and WMA Voice / Speech are unsupported.
- Some ASF files without a seek index use approximate seeking.
- APE support targets version 3.98 and later; leading ID3 tags are not supported.
- AIFF support is limited to uncompressed PCM variants documented in [FFMPEG.md](FFMPEG.md).
- Native FFmpeg support is arm64-v8a only.

## Build and licensing

See [FFMPEG.md](FFMPEG.md) for the pinned FFmpeg build, enabled decoders, LGPL configuration, source materials and distribution obligations. See [RELEASE.md](RELEASE.md) for signing and update instructions.
