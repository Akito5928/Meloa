# Meloa — Documentation

**YOUR MUSIC. YOUR WAY.**

このディレクトリには製品仕様、実装資料、テスト計画、リリース手順を格納しています。製品仕様書はAndroid v1.0の原仕様であり、現在のAndroid版はv1.1.0です。

## 文書一覧
| 文書 | 内容 |
|---|---|
| [SPECIFICATION.md](SPECIFICATION.md) | 製品要件・Android v1.0の原仕様 |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Android技術構成と責務 |
| [UI_DESIGN.md](UI_DESIGN.md) | 画面構成・操作・デザイン |
| [PLAYBACK.md](PLAYBACK.md) | Media3・バックグラウンド再生・通知 |
| [DATABASE.md](DATABASE.md) | Room・DataStore・バックアップ |
| [LIBRARY.md](LIBRARY.md) | MediaStore・権限・検索 |
| [TEST_PLAN.md](TEST_PLAN.md) | 自動テストと実機テスト方針 |
| [DEVICE_TEST_CHECKLIST.md](DEVICE_TEST_CHECKLIST.md) | Android実機テスト・v1.1形式別確認 |
| [ROADMAP.md](ROADMAP.md) | Android完了状況とデスクトップ計画 |
| [RELEASE.md](RELEASE.md) | Android署名・CI・更新・リリース手順 |
| [FFMPEG.md](FFMPEG.md) | FFmpeg統合・再現可能なビルド・ライセンス |
| [RELEASE_NOTES_v1.1.0.md](RELEASE_NOTES_v1.1.0.md) | Android v1.1.0リリースノート |
| [CLAUDE_BRIEF.md](CLAUDE_BRIEF.md) | 実装引き継ぎ資料 |

## プロダクト原則
1. 通常動作でネットワーク通信をしない。
2. 元の音楽ファイルを変更・削除・移動しない。
3. UIを閉じても再生を継続し、通知・ロック画面・Bluetoothから操作できる。
4. プレイリストと設定をエクスポート／インポートできる。
5. 安定性とデータ保護を新機能より優先する。

## 現在のプラットフォーム状況
- **Android:** v1.1.0の実装とCIマイルストーン完了。オーナーがGalaxy A25 5G / Android 16で通常利用できることを確認。
- **Windows:** 次のデスクトップ対象。実装未着手。
- **Linux:** Windowsの後に計画。現時点のユーザー検証環境はWSLであり、ネイティブLinuxデスクトップの検証とは区別する。
- **macOS:** 初期デスクトップ対象外。

Android向け資料をそのままデスクトップ実装仕様として扱わず、デスクトップのアーキテクチャとOS固有要件を別途設計する。
