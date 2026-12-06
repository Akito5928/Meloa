# Claude Implementation Brief — Meloa v1.0

あなたはMeloa Androidアプリの実装担当エンジニア。リポジトリ内の仕様書を読み、段階的に実装する。

## 最初に読む
README.md → SPECIFICATION.md → ARCHITECTURE.md → UI_DESIGN.md → PLAYBACK.md → DATABASE.md → LIBRARY.md → TEST_PLAN.md → ROADMAP.md。

## 基本原則
- Kotlin + Jetpack Compose + Media3 + MVVM + Room + DataStore。
- 初期は単一`:app`モジュール。
- Android 10（API 29）以上を最低対応目標。
- 完全オフライン。不要なネットワーク権限・通信処理を入れない。
- 音楽ファイル本体は読み取り専用。変更・削除・移動しない。
- MediaSessionServiceがPlayerを所有。UIにPlayerを作らない。
- 重い処理は非同期。端末非対応機能は安全にfallback。
- 仕様外の機能を大量追加しない。

## 特に重要
### Lock screen / background playback
v1.0必須。Media3 MediaSessionService + ExoPlayer + MediaSessionで通知、ロック画面、Bluetoothを統合。Galaxy A25 5G / Android 16で実機確認。
### Library
MediaStoreを使用。OSごとの権限を正しく扱い、Room同期でアプリ独自データを失わない。
### Data safety
元音楽ファイルは読み取り専用。Backup ZIPはプレイリスト・設定等のみで音楽ファイル本体を含めない。
### Playback persistence
キュー、現在曲、位置、Repeat、Shuffleを保存・復元。Playback Resumptionは採用Media3 APIに準拠。

## 進め方
ROADMAPのPhase順。各Phaseで実装計画と変更ファイルを提示→実装→テスト追加→ビルド／テスト→変更内容・結果・既知制限を報告。重大不具合を解消してから次へ進む。既存リポジトリがあれば現状を調査し、不要な再生成をしない。ユーザーの既存変更を破壊しない。

## Git / CI
Private repository前提。意味のある単位でコミット。GitHub Actionsでbuild/test。署名鍵・秘密情報・ローカル設定をコミットしない。

## 最初のタスク
まずリポジトリの現状を調査し、Phase 0の実装計画を作成する。既存構成を尊重し、最初から全機能を一括実装せず、ビルド可能な基盤を作ってから進める。

## Phase完了報告
実装機能、設計判断、変更ファイル、実行テストと結果、実機確認が必要な項目、既知制限、次Phaseを報告する。
