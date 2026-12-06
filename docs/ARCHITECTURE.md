# Meloa — Architecture

## 1. 技術構成
Kotlin、Jetpack Compose + Material 3、AndroidX Media3 / ExoPlayer、MediaSessionService、MVVM + Repository、Room、DataStore、Coroutines / Flow、Gradle Kotlin DSL、GitHub Actions。初期は単一`:app`モジュール。DIは手動を基本とし、必要性が出た段階で導入を検討。

## 2. 構成図
```text
Compose UI -> ViewModels -> Repositories -> Room / MediaStore / DataStore
      |
      +-> MediaController -> MediaSessionService -> MediaSession -> ExoPlayer -> Android Audio
```
ServiceがPlayerを所有する。Activity／Composableの破棄でPlayerを破棄しない。

## 3. パッケージ案
```text
<applicationId>
  app/
  core/model/ database/ datastore/ media/ permissions/ util/
  data/repository/ local/ media_store/
  playback/service/ controller/ queue/ audioeffect/
  feature/home/ library/ search/ player/ queue/ playlist/ lyrics/ settings/
  navigation/
  ui/components/ theme/
```
applicationIdは開発開始時に決定し、`com.example`のままリリースしない。

## 4. 責務
- Compose UI：描画・入力・ナビゲーション。MediaStore/Roomへ直接アクセスしない。
- ViewModel：UI状態を公開し、UseCase/Repository/Controllerへ委譲。Contextを保持しない。
- Repository：データソース差を隠蔽し、RoomとMediaStoreを同期。
- Playback Service：ExoPlayer、MediaSession、キュー、再生状態を所有。

## 5. 非同期処理
MediaStoreの大量クエリ、ファイル検査、画像処理、ZIP圧縮はバックグラウンドで実行。Roomのsuspend/Flow APIを使用。スキャン多重実行を防ぎ、キャンセル可能にする。UIスレッドでI/Oをしない。

## 6. 権限
Android 13以降は`READ_MEDIA_AUDIO`、Android 10〜12は対象OS・targetSdkに応じた`READ_EXTERNAL_STORAGE`を確認。Android 14以降の権限挙動も検証。`MANAGE_EXTERNAL_STORAGE`は使わない。Media playback FGSには`FOREGROUND_SERVICE`と`FOREGROUND_SERVICE_MEDIA_PLAYBACK`等、採用OS/APIの要件を確認。Android 13以降の通知権限も適切に説明・要求。`INTERNET`は原則付与しない。

## 7. エラー・ライフサイクル
ファイル消失、権限失効、破損タグ、デコード失敗、DBエラー、ZIP不正を区別する。1曲の失敗でライブラリ全体やServiceを落とさない。Activity再生成で再生を停止しない。UIはController接続／切断を安全に扱う。OS・メーカー独自のバックグラウンド制限は実機で検証。

## 8. 永続化
楽曲メタデータ、プレイリスト、履歴はRoom。単純な設定はDataStore。キュー・再生位置は専用モデルで保存し、書き込み頻度を抑える。音楽ファイル本体は端末上のファイルを参照するだけ。
