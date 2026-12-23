# Android Release Procedure

This document covers Android APK builds, signing, updates and release preparation.

## 1. Release signing key — preserve permanently
Every Release APK update must use the same established signing key. Losing or replacing it prevents in-place updates for existing installations. Keep secure backups of the keystore and passwords.

| Build | Application ID | Purpose |
|---|---|---|
| Debug | `app.meloa.player.debug` | Development; can coexist with Release |
| Release | `app.meloa.player` | User installation and updates |

Existing repository secrets:
- `MELOA_KEYSTORE_BASE64`
- `MELOA_KEYSTORE_PASSWORD`
- `MELOA_KEY_ALIAS` (existing alias: `meloa`)
- `MELOA_KEY_PASSWORD`

**Do not run the signing-key creation workflow again for an established installation. Never replace these secrets with a newly generated key.** Never commit keystores or passwords.

## 2. Build and CI
The `Android CI` workflow runs on pushes to `main`, pull requests and manual dispatch. It installs Android build tools, builds pinned FFmpeg for `arm64-v8a` or restores cache, runs unit tests, assembles Debug / Release APKs, checks manifests for absence of `INTERNET`, checks native ABI / ELF LOAD / APK 16 KB alignment, verifies Release signature when secrets are configured, and uploads build artifacts.

Artifacts include `meloa-debug-apk`, `meloa-release-apk` (when signing is configured), `ffmpeg-android-libs`, `room-schemas` and `unit-test-reports`. Workflow artifacts have limited retention; archive release outputs when needed.

## 3. Versioning and updates
- Current Android version: **1.1.0** (`versionCode = 2`).
- Increment `versionCode` for every Android update and update `versionName`.
- Install updates over the existing Release installation; do not uninstall first when preserving local data matters.
- Sign updates with the same established key.
- If Room schemas change, add a compatible migration and commit generated schemas under `app/schemas/`.

Debug and Release use different application IDs; Debug data does not automatically migrate to Release.

## 4. v1.1.0 verification record
- Android CI run #9 succeeded, including unit tests and Debug / Release APK assembly.
- Configured manifest, native library and signature checks completed.
- Owner installed the Release APK on Galaxy A25 5G / Android 16 and confirmed that the application is usable.
- This general usability confirmation is not a codec-by-codec certification. Record individual format results in [DEVICE_TEST_CHECKLIST.md](DEVICE_TEST_CHECKLIST.md).

## 5. Before publishing a GitHub Release
- [ ] Confirm intended tag and release title (`v1.1.0`).
- [ ] Confirm Release APK came from a successful workflow run and its signature is valid.
- [ ] Archive APK and associated FFmpeg compliance/source materials required for distribution.
- [ ] Review [FFMPEG.md](FFMPEG.md), including LGPL obligations and codec / patent considerations.
- [ ] Review known limitations and device-test results.
- [ ] Publish only after repository owner approval.

Creating a tag or publishing a GitHub Release is an owner decision; this document does not imply that a public release already exists.
