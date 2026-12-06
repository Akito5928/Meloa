# Meloa — Development Documentation

**YOUR MUSIC. YOUR WAY.** / Android向け完全オフライン・ローカル音楽プレイヤー / v1.0開発仕様

## 文書一覧
- `SPECIFICATION.md` — 製品要件・機能要件・v1.0範囲
- `ARCHITECTURE.md` — 技術構成・責務・権限・ライフサイクル
- `UI_DESIGN.md` — 画面構成・操作・デザイン
- `PLAYBACK.md` — Media3・バックグラウンド再生・通知・ロック画面
- `DATABASE.md` — Room・DataStore・バックアップ形式
- `LIBRARY.md` — MediaStore・権限・検索・アートワーク
- `TEST_PLAN.md` — 自動テスト・実機テスト・受け入れ基準
- `ROADMAP.md` — 開発フェーズと完了条件
- `CLAUDE_BRIEF.md` — Claude向け実装指示

## プロダクト原則
1. 通常動作でネットワーク通信をしない。
2. 元の音楽ファイルを変更・削除・移動しない。
3. UIを閉じても再生を継続し、通知・ロック画面・Bluetoothから操作できる。
4. プレイリストと設定をエクスポート／インポートできる。
5. v1.0では追加機能よりコア機能の安定性を優先する。

## 基本決定
- Android 10（API 29）以上を最低対応目標とし、`minSdk=29`を基本案とする。`targetSdk`はリリース時点の要件に合わせて決定する。
- Kotlin / Jetpack Compose / Media3 / MVVM / Room / DataStore。
- 初期は単一`:app`モジュール。
- Private GitHub repository、GitHub ActionsでAPKビルド。
- アプリに不要な`INTERNET`権限を付けない方針。
- バックアップZIPはMeloa管理データのみ。音楽ファイル本体は含めない。
- 最初の実機検証対象：Samsung Galaxy A25 5G / Android 16。

仕様に明記されたユーザー選択は確定要件。OSや端末依存の事項は実装時に公式資料と実機で検証する。
