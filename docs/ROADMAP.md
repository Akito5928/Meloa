# Meloa — Development Roadmap

## Phase 0 — Project foundation
Kotlin/Compose/Material3 project、minSdk 29を基本案、applicationId、Private GitHub repo、CI、ダークテーマ、Navigation skeleton。
**完了条件：** clean checkoutからビルドできCI成功。

## Phase 1 — Local library
権限、MediaStore scanner、Room/DAO/migrations、Songs/Albums/Artists/Folders/Genres、sort/search、手動scan、artwork。
**完了条件：** 実機の音楽を一覧・検索でき、追加／削除が同期。

## Phase 2 — Playback core
Media3 ExoPlayer、MediaSessionService、MediaController、Queue、Repeat/Shuffle、状態保存、Audio Focus、Foreground Service。
**完了条件：** UIから安定再生し、画面を閉じても再生継続。

## Phase 3 — System integration
MediaStyle通知／System UI controls、Lock screen、Bluetooth/headset、seek、Playback Resumption、切断挙動。
**完了条件：** Galaxy A25 5G / Android 16で通知・ロック画面・Bluetoothを確認。

## Phase 4 — Main UX
Home、Library polish、Search、Mini/Full Player、Queue、Favorites、History、play count、Home customization。
**完了条件：** 日常の主要操作が迷わず行える。

## Phase 5 — Playlists and extras
Normal/Smart playlists、Lyrics (embedded + LRC)、Equalizer、Sleep timer、ZIP export/import。
**完了条件：** 各機能のテストと端末非対応時のfallback。

## Phase 6 — Quality
大量ライブラリ、形式互換性、Android 10+、Lifecycle/Service recovery、Accessibility、Memory/Battery、Offline、元ファイル整合性。
**完了条件：** TEST_PLANの必須項目完了。

## Phase 7 — v1.0 release
Release build、versioning、README、changelog、license、GitHub Actions artifact、APK配布手順、Private repo release/tag。
**完了条件：** 再現可能なAPKビルド、テスト結果と既知制限の明記。

## 将来候補（v1.0確約ではない）
Crossfade、advanced smart playlist builder、visualization、追加テーマ、タブレット最適化。元ファイル編集は読み取り専用方針をユーザーが明示変更しない限り追加しない。

**優先順位：** 再生安定性、ライブラリ正確性、ロック画面統合、データ保護。追加機能でコア品質を下げない。
