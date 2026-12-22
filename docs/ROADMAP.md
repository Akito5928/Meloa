# Meloa — Development Roadmap

## Android milestones

### Phase 0 — Project foundation
Kotlin / Compose / Material3 project, application ID, repository, CI and navigation skeleton.
**Status: Complete.**

### Phase 1 — Local library
MediaStore permissions and scanner, Room / DAO, songs / albums / artists / folders / genres, sorting, search and artwork.
**Status: Implemented.**

### Phase 2 — Playback core
Media3 ExoPlayer, MediaSessionService, MediaController, queue, repeat / shuffle, state persistence, audio focus and foreground service.
**Status: Implemented.**

### Phase 3 — System integration
MediaStyle notification, lock screen, Bluetooth / headset controls, seeking and playback resumption.
**Status: Implemented; owner reports normal device use.** Per-device and per-accessory behavior remains dependent on the test checklist.

### Phase 4 — Main UX
Home, library, search, mini / full player, queue, favorites, history, play counts and home customization.
**Status: Implemented.**

### Phase 5 — Playlists and extras
Normal / smart playlists, embedded and LRC lyrics, equalizer, sleep timer and ZIP export / import.
**Status: Implemented.**

### Phase 6 — Quality
Automated tests, format compatibility, Android lifecycle, accessibility, memory / battery, offline behavior and original-file integrity.
**Status: CI passed and app usability confirmed by owner.** This is not a claim that every device, codec, accessibility scenario or long-duration test has passed.

### Phase 7 — Android v1.1.0
FFmpeg integration, additional audio format paths, diagnostics, CI native build and release packaging.
**Status: Implementation complete; Android CI run #9 succeeded; owner confirmed the installed app is usable.** Keep codec-specific test results explicit in [DEVICE_TEST_CHECKLIST.md](DEVICE_TEST_CHECKLIST.md).

## Desktop roadmap (planned; not started)

### Desktop Phase 0 — Product and architecture design
- Define shared product behavior versus platform-specific features.
- Decide the desktop UI framework, audio engine, metadata / library model and packaging strategy.
- Design a repository layout that keeps Android stable and isolates desktop code.
- Prioritize portable, self-contained builds and repository-local tooling; avoid unnecessary system-wide installers.
- Define offline behavior, supported formats, file access and original-file read-only guarantees.

### Desktop Phase 1 — Windows
- Windows is the first desktop target.
- Establish a reproducible build and test workflow.
- Implement the core local library and playback experience after architecture approval.

### Desktop Phase 2 — Linux
- Linux follows Windows.
- Initial validation environment is WSL; native distribution support will require separate validation.

### Desktop non-goals for the initial milestone
- macOS is not in the initial target.
- No cloud, streaming, accounts, ads or online metadata services.
- No modification, move or deletion of original music files.

## Release and maintenance policy

- Preserve the existing Android application ID, signing key, version history and database compatibility.
- Do not regenerate the release signing key.
- Keep generated build output, machine-local SDK configuration and signing material out of Git.
- Do not claim a codec or platform is verified without a corresponding test result.

## Future Android candidates (not commitments)

Crossfade, advanced smart-playlist builder, visualization, additional themes and tablet optimization may be considered later. Stability and data protection remain higher priority than adding features.
