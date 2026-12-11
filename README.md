# Meloa

**YOUR MUSIC. YOUR WAY.** — Android向け完全オフライン・ローカル音楽プレイヤー(v1.0.0)。

- 仕様・設計: [`docs/`](docs/README.md)
- ブランド素材: `docs/branding/`
- ビルド: GitHub Actions(`Android CI`)。成功したRunのArtifactsから `meloa-debug-apk` を取得
- 方針: `INTERNET`権限なし / 音楽ファイルは読み取り専用(編集・移動・削除しない)

## 実装済み(ROADMAP Phase 0〜7)
- ライブラリ: MediaStoreスキャン(差分同期・世代チェック)、Room、曲/アルバム/アーティスト/フォルダ/ジャンル、並び替え(日本語Collator)、ひらがな⇔カタカナ・全半角対応の検索
- 再生: Media3 ExoPlayer + MediaSessionService、通知/ロック画面/Bluetooth操作、ミニ/フルプレイヤー、キュー(次に再生/末尾追加/並べ替え/削除)、シャッフル/リピート、再生位置・キューの復元、壊れたファイルのスキップ
- プレイリスト(通常/スマート)、お気に入り、再生回数・履歴、ホームのカスタマイズ
- 歌詞: .lrc(MediaStore経由/ユーザー指定フォルダ)と埋め込み歌詞(MP3/FLAC/M4A)、同期表示
- スリープタイマー、イコライザー(システムEqualizer)
- バックアップ/リストア(ZIP: プレイリスト・お気に入り・再生回数・設定のみ)

## 既知の制限
- キュー/プレイリストの並べ替えはドラッグではなく上下ボタン
- フォルダ内のcover.jpg等はOSのサムネイル機構に依存(追加権限なし)
- Android 13+では、ユーザーが選んだ歌詞フォルダ以外の.lrcはMediaStoreから見えない場合がある
- Ogg/Opusの埋め込み歌詞は未対応(.lrcは利用可)
- 実機確認(Galaxy A25 5G / Android 16)は未実施

## リリース
- 手順(署名キー・ビルド・更新): [`docs/RELEASE.md`](docs/RELEASE.md)
- 実機テスト: [`docs/DEVICE_TEST_CHECKLIST.md`](docs/DEVICE_TEST_CHECKLIST.md)
- 変更履歴: [`CHANGELOG.md`](CHANGELOG.md) / リリースノート: [`docs/RELEASE_NOTES_v1.0.0.md`](docs/RELEASE_NOTES_v1.0.0.md)
- 言語: システム既定 / 日本語 / English(設定 → 一般 → 言語)

## 対応音声形式(v1.1.0)
「検証済み」は実機で確認できた形式です。現時点では実機での確認は**未実施**のため、すべて「未検証」です(自動テストで確認できた範囲は右欄)。

| 形式 | 再生経路 | 状態 | 自動テストで確認済みの範囲 |
|---|---|---|---|
| MP3 / FLAC / WAV / AAC / M4A / OGG / OPUS | Media3標準 | v1.0から継続(実機の再確認待ち) | — |
| WMA Standard(v1 / v2) | 自作ASF解析 + FFmpeg | 未検証(実機) | 実ファイルのコンテナ解析がFFmpeg本家と一致、同じパケットが同じ音声にデコードされる |
| WMA Professional / Lossless | 自作ASF解析 + FFmpeg | 未検証(実機・テストファイルなし) | 同一のASF解析経路を使用(ファイル自体は未テスト) |
| AIFF / AIFF-C(PCM) | 自作解析 + 標準再生 | 未検証(実機) | ヘッダー解析・PCM変換 |
| ALAC(.m4a) | Media3標準Mp4 + FFmpeg | 未検証(実機) | — |
| APE(3.98+) | 自作解析 + FFmpeg | 未検証(実機・テストファイルなし) | ヘッダー/フレーム表の解析(手作りヘッダー) |
| AC-3 / E-AC-3 / DTS | Media3標準 + FFmpegフォールバック | 対応予定(未検証) | — |
| WavPack ほか | — | 対応予定 | — |

詳細・制限・ライセンスは [`docs/FFMPEG.md`](docs/FFMPEG.md)。
