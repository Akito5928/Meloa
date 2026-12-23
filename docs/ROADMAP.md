# Meloa — Development Roadmap

詳細な現状、再開手順、設計上の制約、完了条件は [DEVELOPMENT_HANDOFF.md](DEVELOPMENT_HANDOFF.md) を参照してください。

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
**Status: Implementation complete; Android CI and repository-maintenance workflows succeeded; owner confirmed installed app is usable.** Individual codec verification remains separately tracked in [DEVICE_TEST_CHECKLIST.md](DEVICE_TEST_CHECKLIST.md).

## Desktop roadmap

### Desktop Phase 0 — Product requirements and architecture (NEXT)
**Status: Not started. No desktop framework or audio engine has been selected.**

- [ ] Define shared desktop product requirements and platform boundaries.
- [ ] Evaluate UI framework candidates for Windows and Linux.
- [ ] Evaluate audio engine / codec strategy and licensing.
- [ ] Define common domain model vs OS-specific library and audio integrations.
- [ ] Define portable distribution and repository-local build tooling.
- [ ] Define offline, read-only file access, metadata, queue and persistence behavior.
- [ ] Write architecture, Windows plan, CI and test strategy.
- [ ] Obtain owner approval before desktop implementation.

Expected documents: docs/desktop/DESKTOP_REQUIREMENTS.md, TECHNICAL_EVALUATION.md, ARCHITECTURE.md, WINDOWS_PLAN.md, and decision records as needed.

### Desktop Phase 1 — Windows
**Status: Planned; implementation not started.**

- Establish an isolated, reproducible desktop build without breaking Android.
- Implement local library scanning, metadata, search and sorting.
- Implement playback, queue, repeat / shuffle and playlists.
- Implement Meloa desktop UI and keyboard/accessibility support.
- Add automated tests, Windows CI and portable/self-contained packaging.
- Validate on clean Windows environments and real audio devices.

### Desktop Phase 2 — Linux
**Status: Planned after Windows.**

- Reuse cross-platform components and isolate Linux-specific integrations.
- Validate on native Linux; WSL testing alone is insufficient.
- Choose packaging after evaluating maintenance and dependency costs.
- Document distribution and audio-environment differences.

### Initial desktop non-goals
- macOS is not in the initial target.
- No cloud, streaming, accounts, ads or online metadata services.
- Never modify, move or delete original music files.
- Do not select a framework or audio engine before documenting the evaluation.

## Android maintenance

- Keep v1.1.0 as the stable baseline while desktop work proceeds.
- Address critical bugs, OS compatibility and data safety issues.
- Complete representative real-file codec checks and record evidence in DEVICE_TEST_CHECKLIST.md.
- Any Android release must preserve application ID, signing key, version history and database compatibility.

## Future Android candidates (not commitments)

Crossfade, advanced smart-playlist builder, visualization, additional themes and tablet optimization may be considered later. Stability and data protection remain higher priority than feature count.
