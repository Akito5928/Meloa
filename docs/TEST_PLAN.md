# Meloa — Test Plan & Acceptance Checklist

## 1. 方針
自動テストと実機テストを併用。MediaSession、Foreground Service、通知、ロック画面、Bluetooth、MediaStore権限はエミュレーターだけで完了と判断しない。
基準実機：Samsung Galaxy A25 5G / Android 16。最低対応目標：Android 10以上。

## 2. 自動テスト
Unit：ViewModel状態遷移、Repository同期、ソート、検索、スマートプレイリスト、LRC parser、再生状態復元、ZIP/JSON検証、欠損メタデータ。
Database：CRUD、PlaylistTrack順序、QueueEntry重複曲、Migration、同期でお気に入り・履歴が消えないこと。
Instrumentation：権限許可／拒否、MediaStore、Compose主要画面、MediaController、Backup/Restore。

## 3. ライブラリ
初回スキャン、手動再スキャン、追加／削除／移動反映、タグ欠損、長いファイル名、日本語・英語・記号、同名曲・アルバム、大量曲数、権限取り消し。

## 4. 音声形式
MP3 / FLAC / WAV / AAC / M4A / OGG / OPUSを実ファイルで確認。可能なら異なるサンプルレート・ビット深度等も検証。全端末で全コーデックが使えるとは限らない。非対応ファイルでクラッシュしないこと。

## 5. 再生
Play/Pause、Previous/Next、Seek、Shuffle、Repeat OFF/ALL/ONE、Play next、Add to end、Queue reorder/clear、同じ曲の複数キュー、途中終了、画面回転、アプリ再起動後のキュー・位置復元。

## 6. Android統合（最重要）
- 通知領域に再生通知が表示される。
- ロック画面に曲名・アーティスト・アートワーク。
- ロック画面からPlay/Pause、Previous/Next。
- OS対応時のシーク。
- Bluetooth／有線ヘッドセット操作（対応範囲）。
- ヘッドホン切断時の一時停止。
- 電話着信・他アプリ音声割り込み後の状態整合。
- UIを閉じてもバックグラウンド再生。
- Android 13以降で通知権限拒否時の挙動。
- Service終了・プロセス再生成後の再開。

## 7. 歌詞・EQ
埋め込み歌詞、静的歌詞、LRC同期、不正LRC、歌詞なし。EQ対応／非対応端末、曲変更・Service終了時のAudioEffect解放。

## 8. Backup
ZIP export/import、同一端末／別端末、不正ZIP／JSON、パストラバーサル、巨大ファイル・大量entry、音楽ファイルがZIPに含まれないこと、元ファイル非変更。

## 9. 性能
小・中・大規模ライブラリで起動、初回／差分スキャン、検索応答、スクロール、アートワーク、長時間再生のメモリ・バッテリー、バックグラウンド安定性を記録。件数・実測値をリリースノートに残す。

## 10. オフライン・プライバシー
機内モードで主要機能利用可。不要なINTERNET権限なし。利用前後で音楽ファイルの内容・サイズ・更新日時が変化せず、削除・移動されていない。

## 11. Release checklist
- [ ] Debug / Release build成功
- [ ] Unit / Instrumentation tests成功
- [ ] GitHub Actions成功
- [ ] Galaxy A25 5G / Android 16主要テスト成功
- [ ] Android 10以上の互換性確認
- [ ] 通知・ロック画面・Bluetooth操作成功
- [ ] キュー・再生状態復元
- [ ] オフライン動作・元ファイル保護確認
- [ ] Export / Import確認
- [ ] README・ライセンス・変更履歴整備
- [ ] APK署名・配布方法確認
