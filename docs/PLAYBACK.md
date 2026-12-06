# Meloa — Playback / MediaSession

## 1. 必須構成
```text
Compose UI -> MediaController -> MediaSessionService -> MediaSession -> ExoPlayer -> Android Audio
```
ExoPlayerとMediaSessionはMediaSessionService内で生成・所有する。UI側に別Playerを作らない。Service終了時はPlayer、Session、関連リソースを解放。

## 2. Foreground Service
ManifestでMediaSessionServiceを宣言し、採用Media3のガイドに従い`mediaPlayback` typeと必要権限を設定する。候補権限は`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_MEDIA_PLAYBACK`。OSバージョン別要件を実装時に再確認する。Android 13以降で通知権限が拒否された場合の表示差も実機確認する。

## 3. 通知・ロック画面
v1.0必須。アートワーク、曲名、アーティスト、再生／一時停止、前曲／次曲を公開し、OSが対応する範囲でシークを提供。Android 13以降のSystem UIメディアコントロールはセッション状態から構成される。Android 10〜12はMediaStyle通知の互換動作を確認する。ボタン表示・配置はOS／端末により異なる可能性がある。

## 4. Bluetooth・ヘッドセット
MediaSessionでBluetoothメディアボタンを処理。有線／Bluetoothの再生・一時停止・次曲を確認。切断時は原則一時停止。再接続時の自動再生はしない方針を基本とする。車載Bluetoothも可能な範囲で検証。

## 5. Audio Focus
電話や他アプリの音声によるFocus変化を処理。一時的喪失では一時停止またはダック、永続的喪失では停止／一時停止。Focus回復時にユーザーが停止した再生を勝手に再開しない。Media3推奨設定を優先。

## 6. キュー操作
Play / Pause / Seek / Previous / Next / Add to end / Play next / Remove / Reorder / Clear / Shuffle / Repeat。Playerと永続化状態の整合を保つ。同一曲複数登録、削除済みファイル、キューインデックスずれをテスト。

## 7. 再生状態
保存対象：キュー内Track IDと順序、現在Track ID、位置、現在インデックス、Shuffle、Repeat。保存タイミングはキュー変更、曲変更、一時停止、ライフサイクル上の適切な時点。位置の頻繁な書き込みは避ける。

## 8. Playback Resumption
Service／プロセス終了に備え、Media3 Playback Resumptionを検討・実装。MediaButtonReceiverや`onPlaybackResumption`等を使う場合は採用Media3バージョンの公式APIに準拠。保存済みキュー・位置を再構築し、存在しないファイルを安全に扱う。OSからの再開要求とユーザー操作を区別し、意図しない再生を防ぐ。

## 9. Repeat / Shuffle / Sleep Timer
Repeat OFF / ALL / ONE、Shuffle ON/OFFをUIとPlayerで一致させ、復元する。Sleep Timerは指定時間後に停止または一時停止し、バックグラウンドでも動作。解除・残り時間をUIで確認できるようにする。

## 10. Equalizer
Audio Session IDとAudioEffectを接続し、Player再生成・Service破棄時に解放。非対応端末では無効状態を表示。プリセット・手動設定を保存し、効果を実機確認。

## 11. 例外
ファイル消失、権限失効、コーデック非対応、デコード失敗、Bluetooth切断、Audio Focus喪失、Service再生成、Controller接続失敗を処理する。1曲の失敗でService全体をクラッシュさせない。

## 12. 公式資料確認
Android DevelopersのMedia3 Background playback、MediaSession、Media controls、Foreground servicesを参照し、API名・Manifest要件は実装時点の最新安定版で確認する。
