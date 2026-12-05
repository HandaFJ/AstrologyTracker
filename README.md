# Astrology Tracker（占星運勢・推移生成トラッカー）

| <img width="1280" height="2856" alt="app_top" src="https://github.com/user-attachments/assets/b6d81d0d-f0eb-4f9b-b23c-423f16d366df" /> | <img width="1280" height="2856" alt="app_main" src="https://github.com/user-attachments/assets/b373af5f-d41b-4913-831e-b961370d5a16" /> |
| :--- | :--- |
| トップ画面 | メイン画面 |

Android（Kotlin / Jetpack Compose）で作成した、日々の星占いテキストを感情分析で数値化し、SQLiteに記録して折れ線グラフで可視化するプロトタイプアプリです。

## 特徴

- **星座プロフィール登録:** 月・日のドロップダウン選択（不正な日付を防止）から12星座を自動判定し、`SharedPreferences` に保存。
- **運勢スコア化:** APIVerve Horoscope API から取得した英文テキストを、オンデバイスの **MediaPipe Text Classifier** で解析し `0〜100` 点のスコアに変換。
- **履歴保存とグラフ描画:** 日付ごとのスコアを SQLite（`fortune.db`）に保存し、Jetpack Compose の `Canvas` による折れ線グラフで推移を表示。
- **占星術風ダークテーマ:** 深いネイビーのグラデーションとゴールドのアクセントカラーで構成。
- **テストコード同梱:** 星座変換・JSONパースのJVM単体テスト（`test`）と、SQLite読み書きの計装テスト（`androidTest`）を実装済み。

## 画面構成

1. **プロフィール登録画面:** 誕生日（月・日）を選択し、判定された星座を確認して開始します。
2. **運勢トラッカー画面:**
   - 「今日の運勢を引く」ボタンでAPI取得・スコア算出・DB保存を実行し、スコアを大きく表示します。
   - 下部カードに過去のスコア推移を折れ線グラフで表示します（グラフ動作確認用の「テスト投入」「クリア」ボタン付き）。

## セットアップ手順

### 1. APIキーの設定（`local.properties`）

APIVerve のアカウントを作成して無料枠の API キーを取得し、プロジェクト直下の `local.properties`（`.gitignore` 対象）に追記してください。

```properties
APIVERVE_API_KEY=your_apiverve_api_key_here
```

`app/build.gradle.kts` 側で `BuildConfig.APIVERVE_API_KEY` として読み込む設定になっています。

### 2. MediaPipe モデルの配置

Google MediaPipe 公式のテキスト分類モデル（`bert_classifier.tflite`）をダウンロードし、以下のパスに配置してください。

```Plaintext
app/src/main/assets/bert_classifier.tflite
```

### 3. ビルドと実行

Android Studio でプロジェクトを開き、Gradle Sync 後にエミュレータまたは実機で実行してください（`AndroidManifest.xml` に `INTERNET` 権限が必要です）。

## テストの実行

- 単体テスト（`FortuneUnitTest`）: 星座判定の境界値・不正値チェック、APIレスポンスのパース検証を JVM 上で実行します。
- DBテスト（`FortuneDbTest`）: エミュレータまたは実機上で SQLite の保存・日付昇順取得・同日上書き更新・削除を検証します。

## 今後の拡張について(保留)

- 1日1回の自動記録・通知や、実機での長期運用テスト
- グラフの軸ラベル・タップ時の詳細スコア表示対応
- 英語占い原文の保存データ活用（翻訳表示や詳細ダイアログの追加）
- 占いプロバイダの差し替え（独自ロジックや別APIへの切り替え）
- デモ用テスト機能の削除
