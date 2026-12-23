# Changelog

## 1.1.0
### Added
- WMA Standard / Professional / Losslessの再生経路。FFmpegデコーダーと独自ASFコンテナ解析を使用。
- AIFF / AIFF-C（非圧縮PCM）、APE（Monkey's Audio 3.98+）の解析・再生経路。
- ALAC、AC-3、E-AC-3、DTS向けFFmpegデコーダーフォールバック。
- WMA / AIFF / APEの長さ・タグ情報抽出。
- 端末内の再生診断ログ、FFmpeg利用不可時の専用メッセージ、設定画面のFFmpeg状態表示。
- FFmpeg固定バージョンのCIビルド、LGPL構成検査、キャッシュ、arm64-v8a / 16KBページ整列 / APKサイズ検査、RoomスキーマArtifact。
- FFmpeg構成・ビルド・ライセンス・制限のドキュメント。

### Changed
- versionName 1.1.0 / versionCode 2。
- MediaStoreスキャンを調整し、WMA / AIFF / APEはAndroidが長さを取得できない場合もライブラリに表示。
- FFmpegネイティブライブラリはarm64-v8aのみ同梱。

### Compatibility
- Roomスキーマ変更なし。破壊的マイグレーションなし。
- DataStoreおよびバックアップ形式は維持。
- applicationIdと既存Release署名設定はv1.0.0から維持。

### Verification
- Android CI run #9成功。ユニットテスト、Debug APK / Release APK生成を確認。
- オーナーがGalaxy A25 5G / Android 16でRelease APKをインストールし、アプリ全体が通常利用できることを確認。
- これは個々のコーデックの実ファイル検証を意味しない。形式別の確認結果は `docs/DEVICE_TEST_CHECKLIST.md` に記録する。

## 1.0.0
### Added
- システム既定 / 日本語 / Englishの言語設定。
- Android 13+のアプリ別言語設定。
- 設定画面をGeneral / Library / Playback / Audio / Home / Dataに再編。
- Release署名、CI署名検証、署名キー作成ワークフロー、リリース手順。
- Debug / Release ManifestのINTERNET権限検査。
- 再生カウント規則とローカライズ整合性テスト。

### Fixed
- プレイリスト削除ダイアログの文字列補間表示。
- 不明なアーティスト / アルバム / ジャンル / フォルダ表示の言語追従。
- 未設定アーティスト / ジャンルの言語依存キー。
- スマートプレイリストのアーティスト / ジャンル比較。

### Changed
- UI文字列、エラー、トースト、バックアップメッセージをリソース化。
