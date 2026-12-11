# Meloa v1.0 リリース手順(署名キー・ビルド・更新)

Meloaの正式Releaseは **固定の署名キー** で署名します。キーを失うと、既存ユーザーは「アンインストール → 再インストール」しないと更新できなくなるため、必ずバックアップしてください。

| 種類 | applicationId | 用途 |
|---|---|---|
| Debug | `app.meloa.player.debug` | 開発・動作確認(Releaseとは別アプリとして共存) |
| Release | `app.meloa.player` | 正式配布。毎回同じ署名キーで署名 |

Debug → Release のデータ移行は行いません(初回のRelease導入は新規データで開始)。

## 1. 署名キーを作る(最初の1回だけ)
1. GitHubのリポジトリで **Actions → "Create release signing key (run once)" → Run workflow**。
2. 入力欄に `CREATE` と入力して実行。
3. 完了したRunの **Artifacts → `meloa-signing-key`** をダウンロード(保持期間1日)。中身:
   - `meloa-release.jks` … 署名キー本体
   - `MELOA_KEYSTORE_BASE64.txt` … 上記をbase64にしたもの
   - `SECRETS_TO_REGISTER.txt` … パスワードとエイリアス
4. **今すぐバックアップ**(最低2か所。例: パスワードマネージャー+USBメモリ)。`meloa-release.jks` と `SECRETS_TO_REGISTER.txt` の両方が必要です。
5. **Settings → Secrets and variables → Actions → New repository secret** で次の4つを登録:

   | Secret名 | 値 |
   |---|---|
   | `MELOA_KEYSTORE_BASE64` | `MELOA_KEYSTORE_BASE64.txt` の中身(1行) |
   | `MELOA_KEYSTORE_PASSWORD` | `SECRETS_TO_REGISTER.txt` の `MELOA_KEYSTORE_PASSWORD` の値 |
   | `MELOA_KEY_ALIAS` | `meloa` |
   | `MELOA_KEY_PASSWORD` | `SECRETS_TO_REGISTER.txt` の `MELOA_KEY_PASSWORD` の値 |

6. 登録とバックアップが済んだら、Artifactを削除(Runのページで `meloa-signing-key` を削除、またはRunごと削除)。
7. 以後 `create-signing-key.yml` は実行しないでください(実行すると別のキーができ、更新できなくなります)。

> キーファイルやパスワードをリポジトリにコミットしないこと。`.gitignore` で `*.jks` / `*.keystore` は除外済みです。

## 2. Releaseをビルドする
- `main` へのpush(またはActionsの手動実行)で `Android CI` が走ります。
- 署名Secretsが登録済みなら、Artifacts に **`meloa-release-apk`**(署名済み)が出ます。CIは `apksigner verify` で署名を検証します。
- 未登録の場合、Releaseは未署名でビルドだけ行われ、**アップロードされません**(Debug APKを正式版として配らないための仕様)。
- Debug/Release両方のマージ後Manifestに `INTERNET` 権限が無いことも毎回検査し、あれば失敗します。

## 3. インストールと更新
- 初回: `app-release.apk` を端末に転送してインストール(提供元不明のアプリの許可が必要)。
- 更新: 同じ署名キーで署名した新しいAPKを上書きインストール。データは保持されます。
- 更新時は `app/build.gradle.kts` の **`versionCode` を必ず増やす**(1.0.0 = 1、次は2…)。`versionName` も更新。
- Room のスキーマを変更する場合は必ずMigrationを書く(Releaseでは破壊的マイグレーションを使いません)。`app/schemas/` のJSONはコミットしておくこと。

## 4. 公開前チェック
`docs/DEVICE_TEST_CHECKLIST.md` の実機テストを完了し、結果を記録してから、オーナーがレビューしてタグ(`v1.0.0`)を作成します。タグ作成・公開はオーナーの判断です。

## 5. v1.1.0 リリース(v1.0.0からの更新)
- **署名キーは再生成しない**。`create-signing-key.yml` は実行しないこと。Secrets(`MELOA_KEYSTORE_BASE64` ほか3つ)はそのまま使います。
- `versionName = 1.1.0` / `versionCode = 2`(`app/build.gradle.kts`)。
- 初回のCI実行では、FFmpegのビルドが入るため時間がかかります(キャッシュ後は短縮)。`ffmpeg-android-libs` Artifactと、`room-schemas` Artifact(`app/schemas/` に入れてコミットしておくと、将来のRoom Migrationに使えます)を保存してください。
- 更新確認: v1.0.0(Release)を入れた端末に `app-release.apk` を上書きインストールし、データが残ることを確認(`docs/DEVICE_TEST_CHECKLIST.md` の F6)。
- FFmpegの静的ライブラリ・ビルドスクリプト・JNIソースの保管方針は `docs/FFMPEG.md` の「ライセンス」を参照。
