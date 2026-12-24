<!-- Meloa project README -->

<p align="center">
  <img src="docs/branding/meloa-logo.png" alt="Meloa — YOUR MUSIC. YOUR WAY." width="420">
</p>

<p align="center">
  <strong>YOUR MUSIC. YOUR WAY.</strong><br>
  Android向け、完全オフラインのローカル音楽プレイヤー
</p>

<p align="center">
  <img alt="Android" src="https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Version" src="https://img.shields.io/badge/version-1.1.0-6750A4">
  <img alt="Offline" src="https://img.shields.io/badge/operation-100%25%20offline-168AAD">
  <a href="https://github.com/Akito5928/Meloa/actions/workflows/android.yml">
    <img alt="Android CI" src="https://github.com/Akito5928/Meloa/actions/workflows/android.yml/badge.svg">
  </a>
</p>

---

## Meloaとは

Meloaは、スマートフォンに保存した自分の音楽を自由に楽しむためのローカル音楽プレイヤーです。ストリーミングサービスやアカウントに依存せず、ライブラリの管理からバックグラウンド再生まで、日常的な音楽再生に必要な機能をひとつにまとめます。

| 項目 | 現在の状態 |
|---|---|
| Android版 | **v1.1.0** |
| 対応OS | Android 10（API 29）以上 |
| 実機確認 | Samsung Galaxy A25 5G / Android 16でインストール・通常利用を確認 |
| デスクトップ | Windowsを次期対象として計画中。実装は未着手 |
| ライセンス | リポジトリ内のライセンス表記を参照 |

## アプリのデザイン

<p align="center">
  <img src="docs/branding/meloa-app-icon.png" alt="Meloa app icon" width="128">
</p>

<p align="center">
  <sub>公式アプリアイコン</sub>
</p>

> 実際のアプリ画面のスクリーンショットは、端末で撮影した最新UIを確認したうえで掲載します。イメージ画像を実画面として誤認させないため、ここではブランド素材のみを掲載しています。

## 主な機能

- **ローカルライブラリ** — MediaStoreによる自動スキャン、曲・アルバム・アーティスト・フォルダ・ジャンル別表示
- **快適な再生** — Media3 ExoPlayer、バックグラウンド再生、通知・ロック画面・Bluetooth操作
- **再生キュー** — 次に再生、キュー追加、シャッフル、リピート、再生位置の復元
- **ライブラリ管理** — 検索、並び替え、お気に入り、再生回数・履歴、通常/スマートプレイリスト
- **音楽体験** — LRC / 埋め込み歌詞、システムイコライザー、スリープタイマー
- **データ保護** — Meloa管理データのZIPバックアップ/復元
- **多言語** — 日本語 / English / システム既定の言語切替

## 対応音声形式

Android v1.1.0では、標準の再生経路に加えてFFmpegを利用した形式の再生経路を追加しています。

| 形式 | 備考 |
|---|---|
| MP3 / FLAC / WAV | 基本形式 |
| AAC / M4A | AAC系 |
| OGG / OPUS | Ogg系 |
| WMA | WMA系。Voice / Speech・DRM付きは非対応 |
| AIFF / AIFF-C | 非圧縮PCMの対応サブタイプ |
| APE | Monkey's Audio。バージョン等の制限あり |
| ALAC | Apple Lossless |
| AC-3 / E-AC-3 / DTS | FFmpegデコード経路 |

**検証状況について:** アプリ全体が実機で通常利用できることは確認済みですが、すべての形式・プロファイルを実ファイルで検証したという意味ではありません。WMA Professional / Lossless、APEなどの追加確認項目は [実機テストチェックリスト](docs/DEVICE_TEST_CHECKLIST.md) を参照してください。FFmpegの構成・ABI・ライセンス・制限は [FFMPEG.md](docs/FFMPEG.md) に記載しています。

## プライバシーとデータ保護

- `INTERNET` 権限なし。通常動作は完全オフライン。
- アカウント、広告、ストリーミング、クラウド同期、オンラインメタデータ取得なし。
- 元の音楽ファイルは読み取り専用。編集・移動・削除しません。
- バックアップZIPに音楽ファイル本体は含みません。

## ビルドとCI

GitHub Actionsの **Android CI** は、FFmpegのAndroid向けビルド、ユニットテスト、Debug / Release APK生成、Manifestのオフライン権限検査、ネイティブライブラリ検査、署名Secretsがある場合のRelease署名検証を実行します。

成功したworkflow runのArtifactsからAPK等を取得できます。

- `meloa-debug-apk`
- `meloa-release-apk`
- `ffmpeg-android-libs`
- `room-schemas`
- `unit-test-reports`

ビルド・署名・更新手順は [RELEASE.md](docs/RELEASE.md)、FFmpegの構成とライセンスは [FFMPEG.md](docs/FFMPEG.md) を参照してください。

## 開発ロードマップ

1. **Android v1.1.0** — 現在の完成マイルストーン。重大な不具合修正と形式別検証を継続。
2. **Desktop Phase 0** — Windows/Linux共通要件、UIフレームワーク、音声エンジン、ライセンス、配布方式の調査・設計。
3. **Windows版** — Desktop Phase 0の設計承認後に実装。
4. **Linux版** — Windows版の基盤が安定した後に展開。

macOSは初期デスクトップ対象外です。デスクトップ版の技術選定はまだ行っていません。

## ドキュメント

開発を引き継ぐ場合は、まず **[開発引き継ぎ・全体計画](docs/DEVELOPMENT_HANDOFF.md)** を読んでください。会話履歴がなくても、現在地・設計方針・次のタスクを把握できるようにしています。

| ドキュメント | 内容 |
|---|---|
| [ドキュメント一覧](docs/README.md) | 文書の入口 |
| [開発引き継ぎ](docs/DEVELOPMENT_HANDOFF.md) | 現在地・全体計画・再開手順 |
| [開発ロードマップ](docs/ROADMAP.md) | マイルストーン |
| [製品仕様](docs/SPECIFICATION.md) | Android v1.0の原仕様 |
| [アーキテクチャ](docs/ARCHITECTURE.md) | Androidの技術構成 |
| [UI設計](docs/UI_DESIGN.md) | 画面・操作・デザイン |
| [再生設計](docs/PLAYBACK.md) | 再生サービス・MediaSession |
| [データベース](docs/DATABASE.md) | Room・DataStore・バックアップ |
| [ライブラリ](docs/LIBRARY.md) | スキャン・検索 |
| [FFmpeg統合](docs/FFMPEG.md) | デコード・ビルド・ライセンス |
| [テスト計画](docs/TEST_PLAN.md) | 自動・手動テスト |
| [実機テスト](docs/DEVICE_TEST_CHECKLIST.md) | 実機確認と未検証項目 |
| [リリース手順](docs/RELEASE.md) | 署名・ビルド・更新 |
| [変更履歴](CHANGELOG.md) | バージョンごとの変更 |
| [v1.1.0リリースノート](docs/RELEASE_NOTES_v1.1.0.md) | Android v1.1.0 |

## 既知の制限

- キュー/プレイリストの並べ替えは上下ボタン方式。
- フォルダ内のcover.jpg等はOSのサムネイル機構に依存。
- Android 13+では、ユーザーが選んだ歌詞フォルダ以外の.lrcがMediaStoreから見えない場合があります。
- Ogg / Opusの埋め込み歌詞は未対応（外部LRCは利用可能）。
- FFmpegネイティブライブラリは現在 `arm64-v8a` のみ。
- DRM保護されたWMAおよびWMA Voice / Speechは非対応。

---

<p align="center">
  <strong>Meloa — YOUR MUSIC. YOUR WAY.</strong><br>
  <sub>Made for your music library.</sub>
</p>
