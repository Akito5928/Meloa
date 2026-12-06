# Meloa — Database Specification

## 1. 方針
Roomでライブラリ補助情報、プレイリスト、履歴、キュー状態を管理。DataStoreは単純な設定値に使う。音楽ファイル自体はDBへコピーせず、MediaStoreのURI等を参照する。

## 2. エンティティ案
### Track
`id`、`mediaStoreId`、`contentUri`、`displayName`、`title`、`artist`、`album`、`albumArtist`、`genre`、`folderPath`（取得可能な範囲）、`durationMs`、`mimeType`、`sizeBytes`、`dateAdded`、`dateModified`、`trackNumber`、`discNumber`、`isFavorite`、`playCount`、`lastPlayedAt`、`lastScannedAt`。
URIやMediaStore IDを永久不変とみなさず、再同期戦略を用意する。

### Playlist
`id`、`name`、`type`（NORMAL / SMART）、`createdAt`、`updatedAt`、`smartRuleJson`、`sortOrder`。

### PlaylistTrack
`playlistId`、`trackId`、`position`。通常プレイリストの順序を保持。初期案では同一プレイリストへの同じ曲の重複追加は許可しない。

### PlayHistory
`id`、`trackId`、`playedAt`、完了／再生判定情報。履歴肥大化への整理方針を用意。

### QueueEntry
`queueId`、`position`、`trackId`、`addedAt`。キューでは同じ曲の複数登録を許可するためtrackId単独を主キーにしない。

### PlaybackState
現在Track ID、位置、キューインデックス、Shuffle、Repeat、更新日時。QueueEntryと統合してもよいが責務を明確にする。

## 3. DataStore候補
Home section order/visibility、Sort preferences、Equalizer preset/band settings、Last selected library tab、Playback UI preferences。単純設定をRoomに混在させない。

## 4. インデックス
title、artist、album、dateAdded、lastPlayedAt、playCount、PlaylistTrack(playlistId, position)、QueueEntry(queueId, position)を候補とし、実測で決定。

## 5. MediaStore同期
MediaStoreを一次ソース、Roomをキャッシュとする。追加・変更・削除を反映する一方、お気に入り・再生回数・履歴・ユーザープレイリスト等の独自情報を同期で消さない。識別子変更時の引き継ぎ戦略を定義。

## 6. Migration
Room migrationとmigration testを用意。リリース後にDB削除でユーザーデータを失わせない。DBバージョンとエクスポート形式バージョンを管理。

## 7. Backup ZIP
含める：`manifest.json`（形式バージョン・アプリバージョン・作成日時）、`playlists.json`、`settings.json`、必要なMeloa固有メタデータ。含めない：音楽ファイル、OSのMediaStore DB、一時キャッシュ。

Import時はZIP entry名・展開先・サイズ・形式を検証し、パストラバーサルや巨大ファイルを拒否。既存データ置換前に確認し、可能ならロールバック可能にする。別端末に音源がなければプレイリスト項目を未解決として扱う。
