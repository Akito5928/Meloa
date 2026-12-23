# Meloa — Documentation

**YOUR MUSIC. YOUR WAY.**

このディレクトリには製品仕様、実装資料、テスト計画、リリース手順、開発引き継ぎ資料を格納しています。

## 最初に読む文書

| 順番 | 文書 | 内容 |
|---|---|---|
| 1 | [DEVELOPMENT_HANDOFF.md](DEVELOPMENT_HANDOFF.md) | **会話履歴なしで開発を再開するための最上位引き継ぎ・全体計画** |
| 2 | [ROADMAP.md](ROADMAP.md) | マイルストーンと現在の進行状況 |
| 3 | [CLAUDE_BRIEF.md](CLAUDE_BRIEF.md) | AI / 開発者向け作業指示 |

## 製品・Android設計

| 文書 | 内容 |
|---|---|
| [SPECIFICATION.md](SPECIFICATION.md) | 製品要件・Android v1.0の原仕様 |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Android技術構成と責務 |
| [UI_DESIGN.md](UI_DESIGN.md) | 画面構成・操作・デザイン |
| [PLAYBACK.md](PLAYBACK.md) | Media3・バックグラウンド再生・通知 |
| [DATABASE.md](DATABASE.md) | Room・DataStore・バックアップ |
| [LIBRARY.md](LIBRARY.md) | MediaStore・権限・検索 |
| [FFMPEG.md](FFMPEG.md) | FFmpeg統合・再現可能なビルド・ライセンス |

## 品質・リリース

| 文書 | 内容 |
|---|---|
| [TEST_PLAN.md](TEST_PLAN.md) | 自動テストと実機テスト方針 |
| [DEVICE_TEST_CHECKLIST.md](DEVICE_TEST_CHECKLIST.md) | Android実機テスト・v1.1形式別確認 |
| [RELEASE.md](RELEASE.md) | Android署名・CI・更新・リリース手順 |
| [RELEASE_NOTES_v1.1.0.md](RELEASE_NOTES_v1.1.0.md) | Android v1.1.0リリースノート |

## プラットフォーム状況

- **Android:** v1.1.0の実装とCIマイルストーン完了。Galaxy A25 5G / Android 16で通常利用できることをオーナーが確認。
- **Windows:** 次のデスクトップ対象。要件・技術選定から開始。実装未着手。
- **Linux:** Windowsの後に計画。WSLの検証とネイティブLinuxの検証を区別。
- **macOS:** 初期デスクトップ対象外。

デスクトップの実装仕様はAndroid向け文書から推測せず、[DEVELOPMENT_HANDOFF.md](DEVELOPMENT_HANDOFF.md) のDesktop Phase 0に従って別途作成します。
