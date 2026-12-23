# Meloa

**YOUR MUSIC. YOUR WAY.** — Android向け完全オフライン・ローカル音楽プレイヤー。

- 現在のAndroid版: **v1.1.0**
- 対応OS: Android 10 (API 29) 以上
- 実機確認: Samsung Galaxy A25 5G / Android 16でインストール・通常利用を確認
- 仕様・設計: [docs/](docs/README.md)
- ブランド素材: `docs/branding/`
- CI: GitHub Actions の `Android CI`。成功したRunのArtifactsからAPKを取得

## 主な機能
- MediaStoreによるローカル音楽ライブラリ、Roomによる管理、検索・並び替え
- Media3 ExoPlayer、バックグラウンド再生、通知・ロック画面・Bluetooth操作
- キュー、シャッフル、リピート、再生位置の復元
- 通常/スマートプレイリスト、お気に入り、再生回数・履歴、ホームのカスタマイズ
- LRC / 埋め込み歌詞、システムイコライザー、スリープタイマー
- ZIPバックアップ/復元（Meloa管理データのみ）
- 日本語 / English / システム既定の言語切替

## v1.1.0の追加形式
WMA、AIFF / AIFF-C（非圧縮PCM）、APE、ALAC、AC-3、E-AC-3、DTSの再生経路を追加。詳細は [FFmpeg integration](docs/FFMPEG.md) を参照。

**注意:** アプリ全体が実機で通常利用できることは確認済みですが、個々の形式をすべて実ファイルで検証したという意味ではありません。形式別の確認結果は [DEVICE_TEST_CHECKLIST.md](docs/DEVICE_TEST_CHECKLIST.md) に記録してください。WMA Professional / Lossless、APEなどは代表的な実ファイルでの追加検証が残っています。

## プライバシーと設計方針
- `INTERNET` 権限なし。通常動作は完全オフライン。
- アカウント、広告、ストリーミング、オンラインメタデータ取得なし。
- 元の音楽ファイルは読み取り専用。編集・移動・削除しません。
- バックアップZIPに音楽ファイル本体は含みません。

## ビルドとCI
Android CIはFFmpegのAndroid向けビルド、ユニットテスト、Debug / Release APK生成、Manifestのオフライン権限検査、ネイティブライブラリ検査、署名Secretsがある場合のRelease署名検証を実行します。
- Artifact: `meloa-debug-apk`、`meloa-release-apk`、`ffmpeg-android-libs`、`room-schemas`、`unit-test-reports`
- ビルド・署名・更新: [docs/RELEASE.md](docs/RELEASE.md)
- FFmpeg構成とライセンス: [docs/FFMPEG.md](docs/FFMPEG.md)

## ドキュメント
- [開発引き継ぎ・全体計画](docs/DEVELOPMENT_HANDOFF.md)
- [ドキュメント一覧](docs/README.md)
- [製品仕様（v1.0の原仕様）](docs/SPECIFICATION.md)
- [アーキテクチャ](docs/ARCHITECTURE.md)
- [開発ロードマップ](docs/ROADMAP.md)
- [テスト計画](docs/TEST_PLAN.md)
- [実機テストチェックリスト](docs/DEVICE_TEST_CHECKLIST.md)
- [FFmpeg統合](docs/FFMPEG.md)
- [リリース手順](docs/RELEASE.md)
- [変更履歴](CHANGELOG.md)
- [v1.1.0リリースノート](docs/RELEASE_NOTES_v1.1.0.md)

## 既知の制限
- キュー/プレイリストの並べ替えは上下ボタン方式。
- フォルダ内のcover.jpg等はOSのサムネイル機構に依存。
- Android 13+では、ユーザーが選んだ歌詞フォルダ以外の.lrcがMediaStoreから見えない場合があります。
- Ogg / Opusの埋め込み歌詞は未対応（外部LRCは利用可能）。
- FFmpegネイティブライブラリは現在 `arm64-v8a` のみ。
- DRM保護されたWMAおよびWMA Voice / Speechは非対応。

## 今後の開発
Android v1.1.0を現在の完成マイルストーンとし、次はWindowsデスクトップ版、その後Linux版を計画しています。デスクトップ版の実装はまだ開始していません。
