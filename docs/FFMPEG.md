# FFmpeg 連携(v1.1.0)

Meloa v1.1 は、Android標準のデコーダーでは再生できない音声形式(特にWMA)のために、FFmpegのソフトウェアデコーダーを組み込んでいます。**完全オフライン**の方針は変わりません(`INTERNET`権限なし)。

## 構成

```
音声ファイル ──> Extractor(コンテナ解析) ──> Renderer(デコード) ──> AudioSink
 .wma         AsfExtractor(自作・Kotlin)     FfmpegAudioRenderer(FFmpeg)
 .ape         ApeExtractor(自作・Kotlin)     FfmpegAudioRenderer(FFmpeg)
 .aif/.aiff   AiffExtractor(自作・Kotlin)    標準(PCMに変換するのでFFmpeg不要)
 .m4a(ALAC)   Media3標準のMp4Extractor       FfmpegAudioRenderer(FFmpeg)
 その他       Media3標準のExtractor          MediaCodec(標準デコーダー)
```

- **コンテナとコーデックを分けて扱う**: Media3のFFmpeg拡張は「デコード」だけで、ASF(WMA)を解析するExtractorを持っていません。そのためASFの解析は自作しました(`playback/asf/Asf.kt`、`extractor/AsfExtractor.kt`)。
- 解析ロジックは Android 非依存の純Kotlinで、FFmpeg本家(`libavformat/asfdec_f.c`, `ape.c`)の挙動に合わせています。テストでは、FFmpegで生成した実物のWMAファイルについて、本家のデマルチプレクサが出すパケット(サイズ・時刻・チェックサム)と**完全一致**することを確認しています(`AsfParserTest`)。
- 再生基盤は従来どおり Media3 / ExoPlayer + MediaSessionService。キュー・シャッフル・リピート・通知・ロック画面・Bluetooth・Audio Focus・状態復元はそのまま。FFmpegレンダラーは標準デコーダーの**後ろ**に追加されるので、標準で再生できる形式は従来どおり標準デコーダーが担当します。

### Media3標準のFFmpeg拡張との違い(変更点)
`app/src/main/java/androidx/media3/decoder/ffmpeg/` と `app/src/main/cpp/ffmpeg_jni.cc` は AndroidX Media3 1.5.1(Apache-2.0)からのコピーに次の改造をしたものです。

| 変更 | 理由 |
|---|---|
| WMA(wmav1 / wmav2 / wmapro / wmalossless)とAPEのコーデック名を追加 | 標準拡張はWMAを知らない |
| `block_align` / `bit_rate` / `bits_per_coded_sample` をJNIでデコーダーに渡す | WMAデコーダーは `block_align` が無いと開けない(`block_align is not set`)。検証済み |
| ネイティブライブラリ名を `meloaffmpeg` に変更 | 他アプリ/拡張との衝突回避 |
| `@MonotonicNonNull`(コンパイル時のみのアノテーション)を削除 | 依存を増やさない |

## ビルド(再現可能)
`scripts/build_ffmpeg_android.sh` がGitHub Actions上でFFmpegをビルドします。

| 項目 | 値 |
|---|---|
| FFmpegバージョン | `n6.0`(コミット `ea3d24bbe3c58b171e55fe2151fc7ffaca3ab3d2` に固定。一致しなければビルド失敗) |
| ABI | `arm64-v8a` のみ(x86_64は未対応: エミュレーターではFFmpeg無しで動作し、設定画面に「利用不可」と表示) |
| Android API / NDK | 29 / r27.2(`27.2.12479018`) |
| リンク | 静的ライブラリ → `libmeloaffmpeg.so` に静的リンク |
| 16KBページ | `-Wl,-z,max-page-size=16384` + `ANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES`。CIで ELF の LOAD アラインメントと `zipalign -P 16` を検査 |
| 有効デコーダー | wmav1, wmav2, wmapro, wmalossless, alac, ape, ac3, eac3, dca |
| 無効 | 他のコーデック全部、avformat / avfilter / swscale / postproc / network など |

ビルドごとの正確な設定は CI の Artifact `ffmpeg-android-libs` 内の `BUILD_INFO.txt` に記録されます。

## ライセンス
- FFmpegは **LGPL v2.1 以降** の構成でビルドします(`--enable-gpl` / `--enable-nonfree` なし。スクリプトが `config.h` の `FFMPEG_LICENSE` を検査し、LGPL以外ならビルドを失敗させます)。外部のGPLコーデックは有効化していません。
- ライセンス全文: Artifact内の `COPYING.LGPLv2.1` / `FFMPEG_LICENSE.md`。
- **静的リンクの扱い**: LGPLでは利用者が差し替え(再リンク)できる必要があります。そのため、ビルドに使った静的ライブラリ(`ffmpeg-android-libs`)、ビルドスクリプト、JNIソース(`app/src/main/cpp`)を、アプリのソースと一緒に保存・提供してください。第三者にAPKを配布する場合は、これらの提供とLGPLの告知(アプリ内/配布物)が必要です。個人利用の範囲では配布義務は生じません。
- WMA(Windows Media Audio)のデコードには、国・用途によって特許やライセンスの問題がありうます。個人が所有する音楽ファイルの再生が目的ですが、配布する場合は各自で確認してください。

## 既知の制限
- WMA Voice / WMA Speech、DRM付きWMA(保護されたファイル)は未対応。
- ASFでパケットサイズが可変のファイルは未対応(通常の音楽用WMAは固定長)。
- ASFにシークインデックスが無いファイルは、割合による概算シークになります(VBRでは位置がずれることがあります)。
- APEはバージョン3.98以降(現行ほぼすべて)のみ。先頭にID3タグが付いたAPEは未対応。
- AIFFは非圧縮PCM(AIFF / AIFF-Cの NONE・twos・sowt)のみ。
- Androidが音楽として登録しない拡張子のファイルは、MediaStoreに現れないためライブラリに表示されません(広範囲なストレージ権限は追加しない方針)。
