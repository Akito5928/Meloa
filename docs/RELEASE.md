# Android Release Procedure

This document covers Android APK builds, signing, updates and release preparation for Meloa.

## 1. Release signing key — preserve permanently

Meloa Release APKs must use the same signing key for every update. Losing or replacing this key prevents an in-place update for existing installations. Keep secure backups of both the keystore and its passwords.

| Build | Application ID | Purpose |
|---|---|---|
| Debug | `app.meloa.player.debug` | Development and testing; can coexist with Release |
| Release | `app.meloa.player` | User installation and updates |

The existing repository secrets are expected to be:

| Secret | Purpose |
|---|---|
| `MELOA_KEYSTORE_BASE64` | Base64-encoded existing keystore |
| `MELOA_KEYSTORE_PASSWORD` | Keystore password |
| `MELOA_KEY_ALIAS` | Existing alias (`meloa`) |
| `MELOA_KEY_PASSWORD` | Key password |

**Never run the signing-key creation workflow again for an established installation. Never replace these secrets with a newly generated key.** Do not commit keystores or passwords.

## 2. Build and CI

The `Android CI` workflow runs on pushes to `main`, pull requests and manual dispatch. It:

1. Installs the pinned Android NDK, CMake and build tools.
2. Builds the pinned FFmpeg source for `arm64-v8a` (or restores the CI cache).
3. Runs unit tests and assembles Debug and Release APKs.
4. Verifies that merged Debug and Release manifests do not contain `INTERNET`.
5. Checks native ABI contents, ELF LOAD alignment and APK 16 KB alignment.
6. Verifies the Release APK signature when signing secrets are available.
7. Uploads APKs, FFmpeg build libraries, Room schemas and test reports as workflow artifacts.

When signing secrets are configured, the Release artifact is `meloa-release-apk`. The Debug artifact is `meloa-debug-apk`. Workflow artifacts have a limited retention period; download and archive the release output if it must be retained.

## 3. Versioning and updates

- Current Android version: **1.1.0** (`versionCode = 2`).
- Increase `versionCode` for every subsequent Android update and update `versionName` accordingly.
- Install an update over the existing Release installation; do not uninstall first when preserving local data is important.
- The update must be signed with the same existing key.
- If Room schemas change, add a compatible migration and commit the generated schema under `app/schemas/`.

Debug and Release use different application IDs; Debug data does not automatically migrate to Release.

## 4. v1.1.0 verification record

- GitHub Actions Android CI run #9 completed successfully.
- Unit tests, Debug APK and Release APK assembly succeeded.
- The workflow completed its configured offline-manifest, native-library and signature checks.
- The owner installed the Release APK on the Galaxy A25 5G / Android 16 and confirmed that the application is usable.
- Individual audio-format verification must be recorded separately in [DEVICE_TEST_CHECKLIST.md](DEVICE_TEST_CHECKLIST.md). General app usability does not establish that every listed codec has been tested.

## 5. Before publishing a GitHub Release

- [ ] Confirm the intended tag and release title (for v1.1.0, `v1.1.0`).
- [ ] Confirm the Release APK came from a successful workflow run and its signature is valid.
- [ ] Archive the APK and associated FFmpeg compliance/source materials required for distribution.
- [ ] Review [FFMPEG.md](FFMPEG.md), including LGPL obligations and codec/patent considerations.
- [ ] Review known limitations and device-test results.
- [ ] Publish the GitHub Release only after the repository owner approves it.

Creating a tag or publishing a GitHub Release is an owner decision; this document does not imply that a public release has already been created.
