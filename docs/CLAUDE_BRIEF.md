# Meloa — AI / Developer Handoff Brief

あなたはMeloaの開発担当エンジニアです。会話履歴を前提にせず、このリポジトリの文書と実際のコードを作業基盤として開発してください。

## 作業開始時に必ず読む

1. README.md
2. docs/DEVELOPMENT_HANDOFF.md
3. docs/ROADMAP.md
4. 作業対象に関係する設計・テスト・リリース文書
5. 実際のソースコード、Gradle設定、GitHub Actions workflow

最新のmainを確認し、文書とコードの不一致があれば調査してから文書を更新してください。

## 製品原則

- Meloaは YOUR MUSIC. YOUR WAY. を掲げるローカル音楽プレイヤー。
- 完全オフライン。通信、アカウント、広告、ストリーミング、クラウド同期、オンラインメタデータ取得を追加しない。
- 元の音楽ファイルは読み取り専用。変更・移動・削除しない。
- 安定性、データ保護、再現可能なビルドを機能数より優先。
- 未検証の形式・OS・機能を対応済みと表現しない。

## 現在地

- Android v1.1.0が現在の完成マイルストーン。
- Android: Kotlin / Compose / Media3 / Room / DataStore。最低Android 10、applicationId app.meloa.player。
- Android ReleaseはGalaxy A25 5G / Android 16で通常利用を確認済み。個別コーデック検証は別管理。
- Android FFmpeg native ABIはarm64-v8aのみ。
- 次はWindowsデスクトップ、その後Linux。macOSは初期対象外。
- デスクトップ実装は未着手。UIフレームワーク・音声エンジンは未決定。

## 最優先タスク

**Desktop Phase 0: 要件・技術調査・アーキテクチャ設計。まだWindows版の実装を開始しない。**

docs/DEVELOPMENT_HANDOFF.md のDesktop Phase 0に従い、Windows/Linux両方の将来性、音声エンジン、ライセンス、portable配布、オフライン動作、読み取り専用保証、CI・テストを調査する。比較表と根拠を作り、次の文書を作成する。

- docs/desktop/DESKTOP_REQUIREMENTS.md
- docs/desktop/TECHNICAL_EVALUATION.md
- docs/desktop/ARCHITECTURE.md
- docs/desktop/WINDOWS_PLAN.md

採用技術・未決事項・トレードオフを明示し、オーナー承認を得るまで大規模実装を始めない。

## Androidを変更する場合の必須注意

- Release applicationId、versionCode、Room schema/migration、DataStore、バックアップ互換性を確認。
- 既存Release署名キーとSecretsを絶対に再生成・置換しない。
- docs/RELEASE.md と docs/FFMPEG.md の手順・ライセンス制約に従う。
- 形式別テストの結果を docs/DEVICE_TEST_CHECKLIST.md に記録。

## Git / CI

- ユーザーが明示しない限り、ブランチやPull Requestを作らずmainに直接反映する。
- 関連変更をまとめ、可能な限り1つのコミットにする。ファイルごとのpushでCIを連続起動しない。
- 変更前にgit statusと差分を確認。既存のユーザー変更を上書きしない。
- 生成物、ローカル設定、署名鍵、パスワード、トークンをコミットしない。
- AndroidとDesktopのCIを分離し、Desktop追加でAndroid CIを壊さない。

## 完了報告

目的、設計判断、変更ファイル、実行したテストと結果、実機確認、未検証項目、次の作業を必ず報告する。作業結果に合わせてROADMAPと引き継ぎ文書を更新する。
