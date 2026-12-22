# Meloa — Documentation

**YOUR MUSIC. YOUR WAY.**

This directory contains product specifications, implementation references, test plans and release procedures for Meloa. The original product specification describes the Android v1.0 scope; the current Android implementation milestone is v1.1.0.

## Document index

| Document | Purpose |
|---|---|
| [SPECIFICATION.md](SPECIFICATION.md) | Original product requirements and Android v1.0 scope |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Android technical architecture and component responsibilities |
| [UI_DESIGN.md](UI_DESIGN.md) | Screen structure, interactions and visual design |
| [PLAYBACK.md](PLAYBACK.md) | Media3, background playback, notifications and lock-screen integration |
| [DATABASE.md](DATABASE.md) | Room, DataStore and backup data model |
| [LIBRARY.md](LIBRARY.md) | MediaStore, permissions, search and artwork |
| [TEST_PLAN.md](TEST_PLAN.md) | Automated and device test strategy |
| [DEVICE_TEST_CHECKLIST.md](DEVICE_TEST_CHECKLIST.md) | Hands-on Android device test checklist, including v1.1 audio formats |
| [ROADMAP.md](ROADMAP.md) | Completed Android milestones and planned desktop direction |
| [RELEASE.md](RELEASE.md) | Android signing, CI artifacts, update and release procedure |
| [FFMPEG.md](FFMPEG.md) | FFmpeg integration, reproducible build and licensing notes |
| [RELEASE_NOTES_v1.1.0.md](RELEASE_NOTES_v1.1.0.md) | Android v1.1.0 release notes |
| [CLAUDE_BRIEF.md](CLAUDE_BRIEF.md) | Implementation handoff notes |

## Product principles

1. Normal operation must not use network access.
2. Original music files are read-only; Meloa does not edit, move or delete them.
3. Playback continues when the UI closes and remains controllable through supported system surfaces.
4. Playlists and settings can be exported and imported.
5. Stability and data safety take priority over adding features.

## Current platform status

- **Android:** v1.1.0 implementation and CI milestone completed; owner reports the app is usable on the primary test device (Galaxy A25 5G / Android 16).
- **Windows desktop:** planned; implementation has not started.
- **Linux desktop:** planned after Windows; current user testing environment is WSL, not a native Linux desktop.
- **macOS:** not currently planned for the initial desktop milestone.

The Android documents are not desktop implementation specifications. Desktop architecture and platform-specific requirements must be designed before desktop coding begins.
