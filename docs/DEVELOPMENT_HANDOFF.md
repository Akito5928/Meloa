# Meloa — Development Handoff & Master Plan

> 会話履歴や過去の担当者に依存せず、このGitリポジトリだけを読んで開発を再開するための最上位引き継ぎ資料。
> 最終更新: 2026-12-23 / 基準ブランチ: main

## 1. 新しい担当者が最初に読むもの

1. README.md — 製品概要と現在の状態
2. この文書 — 現在地、次の作業、守るべき判断、再開手順
3. docs/ROADMAP.md — マイルストーン一覧
4. docs/SPECIFICATION.md — Android v1.0の原仕様（デスクトップ仕様ではない）
5. docs/ARCHITECTURE.md — 現行Androidアーキテクチャ
6. docs/FFMPEG.md — Android音声デコード拡張・ビルド・ライセンス
7. docs/DEVICE_TEST_CHECKLIST.md — 実機検証の証跡と未検証項目
8. docs/TEST_PLAN.md と docs/RELEASE.md — 品質・リリース手順

必ず最新のmainを取得し、コード・CI・文書を照合すること。この文書は作業開始時点のスナップショットであり、実際のコードより優先されない。

## 2. 製品目的と不変条件

Meloaは **YOUR MUSIC. YOUR WAY.** を掲げる、ユーザー所有の音楽ファイルを中心にしたローカル音楽プレイヤー。

- 完全オフラインを基本とする。アカウント、広告、ストリーミング、クラウド同期、オンラインメタデータ取得を追加しない。
- 元の音楽ファイルを変更・移動・削除しない。読み取り専用で扱う。
- ユーザーの音楽ライブラリやアプリ内データを失わないことを最優先する。
- OS標準機能を適切に利用し、非対応機能は安全に無効化・代替する。
- 形式名や拡張子だけで対応を宣言しない。実ファイルと実機で確認した結果だけを「検証済み」とする。
- 安定性、データ保護、再現可能なビルドを機能追加より優先する。
- Android版の既存利用者・データ・署名互換性を壊さない。

## 3. 現在の状態（2026-12-23）

### Android

- 現在のAndroid版: **v1.1.0**（versionCode = 2）
- Kotlin / Jetpack Compose / Material 3 / Media3 ExoPlayer / MediaSessionService / MVVM / Room / DataStore。
- applicationId = app.meloa.player、最低対応Android 10（API 29）、compile/target SDK 35。
- Galaxy A25 5G / Android 16でRelease APKをインストールし、アプリ全体の通常利用をオーナーが確認済み。
- Android CIはユニットテスト、Debug/Release APK生成、FFmpeg Androidネイティブビルドと関連検査を実行する。直近のリポジトリ整備後のworkflowもすべて成功したことをオーナーが確認済み。
- FFmpegネイティブライブラリは現在 arm64-v8a のみ。FFmpegを利用できないABIでは該当形式を利用不可として扱う。
- 通常利用確認は全コーデック・全端末・長時間再生の完全検証を意味しない。形式別の確認は docs/DEVICE_TEST_CHECKLIST.md に記録する。

### Android v1.1.0の追加形式と制限

WMA、AIFF / AIFF-C（非圧縮PCM）、APE、ALAC、AC-3、E-AC-3、DTSの再生経路を追加。実装詳細・制限・LGPL関連事項は docs/FFMPEG.md を正とする。

未確認・制限の例:
- WMA Voice / SpeechおよびDRM付きWMAは非対応。
- APEは3.98以降が対象。先頭にID3タグが付いたAPEは未対応。
- AIFFは非圧縮PCMの対応サブタイプに限定。
- WMA Professional / Lossless、APEなどは代表的な実ファイルで追加検証が必要。
- ASFの一部可変パケットファイルやシークインデックスがないファイルには制限がある。

### デスクトップ

- **次の開発対象はWindows版。その後にLinux版。**
- macOSは初期対象外。
- デスクトップ版はまだ実装開始していない。
- UIフレームワーク、音声エンジン、共通コードの範囲、パッケージ形式は未決定。比較調査と設計を行ってから決める。
- LinuxはWSLでのビルド・テストを補助的に使えるが、WSLの成功をネイティブLinuxデスクトップ対応の証明にしない。

## 4. 全体ロードマップ

### Track A — Android保守

Android v1.1.0を完成済み基準点として維持する。デスクトップ開発中もAndroidを壊さない。

- [ ] DEVICE_TEST_CHECKLISTの未検証形式を実ファイルで確認し、結果を記録
- [ ] Androidの重大不具合・セキュリティ・OS互換性問題への対応
- [ ] Android更新時はDB Migration、署名、既存データ保持を検証
- [ ] 依存関係更新は必要性を確認してから実施

クロスフェード、可視化、追加テーマ、タブレット最適化などは候補であり、確定コミットメントではない。

### Track B — Desktop Phase 0: 共通製品要件・技術調査（次に着手）

**目的:** Windows実装前に、後戻りしにくい技術選定と共通仕様を決める。

作成する成果物:
- docs/desktop/DESKTOP_REQUIREMENTS.md — デスクトップ共通要件
- docs/desktop/TECHNICAL_EVALUATION.md — 候補技術の比較と根拠
- docs/desktop/ARCHITECTURE.md — 採用アーキテクチャ
- docs/desktop/WINDOWS_PLAN.md — Windows実装計画・受け入れ条件
- 必要に応じて docs/desktop/DECISIONS.md — 採用・却下理由（ADR）

調査・決定項目:
1. UIフレームワーク: Windows/Linux双方の保守性、ネイティブ統合、アクセシビリティ、描画性能、配布サイズ、ライセンス。
2. 音声再生エンジン: コーデック、ギャップレス等の拡張余地、出力デバイス、シーク、キュー、状態復元、ライセンス。
3. メタデータ・タグ: 読み取り専用を標準とし、破損タグや文字コード差を安全に扱う。
4. ライブラリ走査: 大規模フォルダ、変更検知、重複、シンボリックリンク、アクセス権、ネットワークドライブ。
5. データ層: AndroidのRoom/MediaStoreに依存しない共通ドメインモデルとOS別データアクセスの境界。
6. UI/UX: Meloaブランド、ライブラリ、検索、再生キュー、ミニ/フルプレイヤー、プレイリスト、設定。
7. 配布: Windows向けportable/self-contained配布を優先。不要なインストーラーやシステム全体への依存導入を避ける。
8. 更新・署名・ライセンス: 外部ライブラリの再配布条件、FFmpeg等を採用する場合の構成と配布義務。
9. テスト: 単体・統合・実ファイル・長時間再生・複数出力デバイス・スリープ/復帰。
10. 将来Linuxへ展開するとき、UIやドメイン層を作り直さずに済む範囲とOS固有実装の境界。

技術選定では知名度だけで決めない。Windows/Linux両対応、長期保守、ネイティブ音声、ポータブル配布、ライセンス、CI再現性を比較表で評価する。根拠のない性能値・ライセンス・対応状況を断定しない。

**Phase 0完了条件:** 成果物が揃い、採用技術・依存関係・ディレクトリ構成・ビルド方法・テスト方法・配布方針が文書化され、未決事項が明示されていること。オーナー承認前に大規模なデスクトップ実装を開始しない。

### Track C — Desktop Phase 1: Windows版

Phase 0の承認後に開始する。

推奨実装順:
1. Androidを壊さない独立したデスクトップ構成と再現可能なビルド基盤
2. 共通ドメインモデル、設定・永続化、エラー処理
3. ローカル音楽フォルダ選択と読み取り専用ライブラリ走査
4. メタデータ抽出、検索、ソート、重複・欠損ファイル処理
5. 再生エンジン、再生/一時停止/シーク/前後移動、音量、出力デバイス
6. キュー、シャッフル、リピート、プレイリスト、再生位置復元
7. Meloa UI、テーマ、キーボード操作、アクセシビリティ
8. 診断ログ、設定バックアップ、エラー表示
9. Windows CI、portable配布物、クリーン環境での起動試験
10. 複数Windows環境・実音声デバイスで受け入れテスト

Windows版の最初の完成条件:
- クリーンなWindows環境で、追加の開発者ツールなしに起動できる配布物がある（OS標準ランタイム等の例外は明記）。
- ローカルファイルを走査・再生し、検索・キュー・基本操作が使える。
- 元音楽ファイルを変更・移動・削除しない。
- オフラインで基本機能が使える。
- 異常ファイルやアクセス拒否でアプリ全体がクラッシュしない。
- 自動テストと実機テストの結果が記録されている。
- Androidの既存CIが引き続き成功する。

### Track D — Desktop Phase 2: Linux版

Windows版の設計と基本機能が安定した後に開始する。

- Windowsと共有できるコードを再利用し、OS固有のファイルアクセス・音声出力・パッケージ部分を分離する。
- WSLだけでなく、少なくとも1つのネイティブLinuxディストリビューションでビルド・起動・音声再生を検証する。
- 配布方式（portable archive / AppImage / Flatpak等）は技術選定とメンテナンス負荷を見て決定し、現時点では固定しない。
- ディストリビューション差・依存関係・音声サーバー差を文書化する。

## 5. 現行リポジトリの構成

- app/ — Androidアプリ本体
- app/src/main/java/ — Kotlinソース
- app/src/main/cpp/ — FFmpeg JNI / CMake等のネイティブ連携
- app/schemas/ — Roomスキーマ（存在する場合はMigration時に確認）
- .github/workflows/android.yml — Android CI
- .github/workflows/create-signing-key.yml — 初回署名キー作成用。既存インストール向けに再実行しない
- scripts/build_ffmpeg_android.sh — Android用FFmpegビルド
- docs/ — 製品・実装・テスト・リリース文書
- docs/desktop/ — デスクトップ調査・設計文書（Phase 0で作成する）

Androidのビルド設定は app/build.gradle.kts と gradle/libs.versions.toml を確認する。Android用FFmpeg成果物はCIスクリプトから生成されるため、生成物を不用意にコミットしない。

## 6. 開発開始時のチェックリスト

- [ ] 最新のmainに同期する。
- [ ] git statusを確認し、既存の未コミット変更を保持する。
- [ ] README、引き継ぎ文書、ROADMAP、関連設計書を読む。
- [ ] ソース、Gradle設定、CI workflowを確認し、文書との差を把握する。
- [ ] 直近のGitHub Actions結果を確認する。過去の成功を現在の成功と取り違えない。
- [ ] 作業対象と完了条件を明示する。
- [ ] Android変更時はRelease署名と既存データ互換性を確認する。
- [ ] Desktop変更時はAndroidビルド・CIとの分離を確認する。

## 7. Git・CI・秘密情報の運用

- 通常開発はmainへ直接反映する。ユーザーが明示的に依頼しない限り、ブランチやPull Requestを作らない。
- 関連する複数ファイルの変更は可能な限り1つのコミットにまとめ、ファイルごとのpushでCIを連続起動しない。
- push前に差分を確認し、無関係な整形・生成物を混ぜない。
- Keystore、パスワード、APIトークン、端末固有情報をコミットしない。
- 既存Release署名Secrets（MELOA_KEYSTORE_BASE64、MELOA_KEYSTORE_PASSWORD、MELOA_KEY_ALIAS、MELOA_KEY_PASSWORD）を変更・再生成しない。詳細は docs/RELEASE.md。
- 外部依存を追加する前に、ライセンス、配布条件、更新頻度、オフラインビルド可否、サイズ、脆弱性対応を確認する。
- 大規模機能は調査・仕様・設計を先に完了し、実装承認後に進める。

## 8. 作業完了報告

1. 目的と実装内容
2. 採用した設計判断と理由
3. 変更ファイル
4. 実行したビルド・テストと結果
5. 実機確認の有無と環境
6. 未検証項目・既知制限
7. 次に着手するタスク
8. 必要な関連文書の更新

## 9. 次に実行する具体的なタスク

**次の作業はWindows版の実装ではなく、Desktop Phase 0の調査・仕様化。**

1. 現行Androidコードを調査し、再利用可能なドメイン概念とAndroid専用実装を分類する。
2. Windows/Linux双方を対象にUIフレームワークと音声エンジン候補を調査する。
3. portable配布、オフライン動作、読み取り専用、ライセンス、CIを含めて比較する。
4. docs/desktop/ に要求・技術比較・アーキテクチャ・Windows計画を作成する。
5. 決定事項と未決事項を明示し、オーナー承認を得る。
6. 承認後、Windows Phase 1の実装計画へ進む。

このタスクを完了するまでは、デスクトップ向けの大規模コード実装を始めない。
