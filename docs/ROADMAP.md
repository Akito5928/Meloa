# Meloa — Development Roadmap

## Android milestones
### Phase 0 — Project foundation
Kotlin / Compose / Material3 project, application ID, repository, CI and navigation skeleton.
**Status: Complete.**

### Phase 1 — Local library
MediaStore scanning, Room / DAO, songs / albums / artists / folders / genres, sorting and search.
**Status: Implemented.**

### Phase 2 — Playback core
Media3 ExoPlayer, MediaSessionService, MediaController, queue, repeat / shuffle, state persistence and audio focus.
**Status: Implemented.**

### Phase 3 — System integration
MediaStyle notification, lock screen, Bluetooth / headset controls and playback resumption.
**Status: Implemented; owner reports normal device use.** Accessory-specific behavior remains device-dependent.

### Phase 4 — Main UX
Home, library, search, mini / full player, queue, favorites, history, play counts and home customization.
**Status: Implemented.**

### Phase 5 — Playlists and extras
Normal / smart playlists, embedded and LRC lyrics, equalizer, sleep timer and ZIP export / import.
**Status: Implemented.**

### Phase 6 — Quality
Automated tests, format compatibility, lifecycle, accessibility, memory / battery, offline behavior and original-file integrity.
**Status: CI passed and app usability confirmed by owner.** This does not certify every device, codec or long-duration scenario.

### Phase 7 — Android v1.1.0
FFmpeg integration, additional format paths, diagnostics, CI native build and release packaging.
**Status: Implementation complete; Android CI run #9 succeeded; owner confirmed installed app is usable.** Individual codec verification remains separately tracked in [DEVICE_TEST_CHECKLIST.md](DEVICE_TEST_CHECKLIST.md).

## Desktop roadmap (planned; not started)
### Desktop Phase 0 — Product and architecture design
- Separate shared product behavior from platform-specific features.
- Decide UI framework, audio engine, metadata / library model and packaging.
- Keep Android stable and isolate desktop code in repository layout.
- Prefer portable, self-contained builds and repository-local tooling; avoid unnecessary system-wide installers.
- Define offline behavior, supported formats, file access and read-only guarantees.

### Desktop Phase 1 — Windows
- First desktop target.
- Establish reproducible build and test workflow.
- Implement local library and playback after architecture approval.

### Desktop Phase 2 — Linux
- Follows Windows.
- Initial validation via WSL; native Linux distribution support requires separate validation.

### Initial desktop non-goals
- macOS is not in the initial target.
- No cloud, streaming, accounts, ads or online metadata services.
- Never modify, move or delete original music files.

## Release and maintenance policy
- Preserve Android application ID, signing key, version history and database compatibility.
- Never regenerate the established Release signing key.
- Keep generated build output, machine-local SDK configuration and signing material out of Git.
- Do not claim a codec or platform is verified without a corresponding test result.

## Future Android candidates (not commitments)
Crossfade, advanced smart-playlist builder, visualization, additional themes and tablet optimization may be considered later. Stability and data protection remain higher priority than feature count.
