# Changelog

## 1.1.0
### Added
- **WMA再生**(WMA Standard / Professional / Lossless)。FFmpegのデコーダーと、自作のASF(Windows Media)コンテナ解析で実現。
- AIFF / AIFF-C(非圧縮PCM)の再生、APE(Monkey's Audio 3.98+)の再生(未検証、下記参照)、ALAC・AC-3・E-AC-3・DTSのFFmpegフォールバック。
- WMA / AIFF / APEのファイルから、Android標準では読めない長さとタグ(タイトル・アーティスト・アルバムなど、日本語対応)を読み取ってライブラリに反映。
- 再生エラーの診断ログ(端末内のみ)、FFmpegが使えない場合の専用メッセージ(日本語/English)、設定画面のFFmpeg状態表示。
- CI: FFmpegのビルド(コミット固定・LGPL検査)とキャッシュ、arm64-v8a・16KBページ整列・APKサイズの検査、Room スキーマの保存。
- `docs/FFMPEG.md`(構成・ビルド・ライセンス・制限)。

### Changed
- versionName 1.1.0 / versionCode 2。署名キー・Secrets・applicationIdは変更なし(v1.0.0から上書き更新できます)。
- MediaStoreスキャンの条件を調整: WMA / AIFF / APEは、Androidが長さを取得できなくても(0でも)ライブラリに載るように。
- ネイティブライブラリは arm64-v8a のみ同梱。

### Compatibility
- Roomのスキーマ変更なし(破壊的マイグレーションなし)。DataStore・バックアップ形式も変更なし。

### Verification status
- 実機(Galaxy A25 5G / Android 16)での再生確認は**未実施**。`docs/DEVICE_TEST_CHECKLIST.md` に従って確認してください。確認できた形式だけをREADMEの「検証済み」に移します。

## 1.0.0 (リリース準備中)
### Added
- 言語設定(システム既定 / 日本語 / English)。英語を既定リソース、日本語を完全翻訳として用意し、切り替えは再起動なしで反映。
- Android 13+ のアプリ別言語設定(`locales_config`)に対応。
- 設定画面を General / Library / Playback / Audio / Home / Data に再編。スリープタイマーを設定から開けるように。
- Releaseの署名設定(環境変数経由)、署名検証付きのCI、署名キー作成ワークフロー、`docs/RELEASE.md`。
- CIでRelease Manifestの `INTERNET` 権限も検査。
- 再生カウント規則を `PlayCountRule` に分離しテスト追加。
- 文字列リソースの整合性テスト(EN/JAのキー・プレースホルダー一致、未定義参照の検出)。

### Fixed
- プレイリスト削除ダイアログに名前ではなく `${p.name}` という文字列がそのまま表示される問題。
- 「不明なアーティスト/アルバム/ジャンル/フォルダ」が言語に関係なく日本語固定だった問題(言語に追従)。
- アーティスト/ジャンルの未設定グループが表示言語に依存してキーが変わる問題(キーを言語非依存に)。
- スマートプレイリスト(アーティスト/ジャンル指定)が表示用の仮ラベルと比較していた問題(実タグ値と比較)。

### Changed
- UI文字列・エラー・トースト・バックアップのメッセージをすべてリソース化(コード内の直書きを撤廃)。
