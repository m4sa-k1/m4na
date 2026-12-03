<div align="center">

# m4na

**超シンプル・軽量・完全ローカル完結型の勉強時間記録 Android ネイティブアプリ**

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%2B)-1A73E8?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.20-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-M3%20Expressive-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Offline](https://img.shields.io/badge/Network-100%25%20Local--Only-00C853?style=flat-square)](#主な機能)
[![License: MIT](https://img.shields.io/badge/License-MIT-111113?style=flat-square)](LICENSE)

</div>

---

## 概要

**`m4na`**（まな）は、日々の学習時間をストレスなく記録・可視化するための個人向け Android ネイティブアプリです。  
通信権限やアカウント登録を一切排除した**完全ローカル完結**設計と、Material 3 Expressive ベースの独自 UI・滑らかなスプリングアニメーションにより、軽快で集中を妨げない学習体験を提供します。

> **詳細仕様**: [docs/SPEC.md](docs/SPEC.md)

---

## 主な機能

| カテゴリ | 機能 |
|---|---|
| **ホーム** | ・**総勉強時間 / 今月 / 今日** のサマリー表示<br>・**週ごとの勉強時間推移グラフ**（教科色による積み上げ棒グラフ・前後週切替・日別内訳タップ表示・描画アニメーション）<br>・**週次ドーナツチャート** & 教科別時間凡例（週データの有無に応じた伸縮アニメーション対応）<br>・**科目一覧**（`m4mo` スタイルのマイクロストリップ・タップで即座にモード選択） |
| **履歴** | ・日別にグループ化された**学習履歴一覧**（マイクロストリップ）<br>・**左スワイプで削除 / 右スワイプで編集**（ラバーバンド物理・ハプティック対応）<br>・**学習記録の手動追加・編集**（教科・モード・日付・開始時刻・時間ステッパー） |
| **タイマー & 計測** | ・**ポモドーロ**（`Clock Loader 20`）と **ストップウォッチ**（`Timer 3 Alt 1`）を背景の上から即座に開始<br>・Foreground Service (`StudyTimerService`) による **バックグラウンド・画面スリープ中の継続計測**<br>・**アプリ終了・再起動後の計測継続**と起動時のタイマー画面自動再開<br>・集中 / 小休憩 / 長休憩の節目で通知送信（通知アイコン：`Psychology Alt` 線画） |
| **動的抽象背景** | ・**ザラザラ質感（Grain：色境界ディザリング拡散）** と **なめらか（Ambient）** の 2 系統がゆっくりランダム軌道で動く抽象背景<br>・Android 13+ では AGSL (`RuntimeShader`) による GPU 描画（API 26–32 は Canvas フォールバック）<br>・開始ごとの**毎回ランダム選択**、ポモドーロ**状態別背景切り替え**に対応 |
| **分析** | ・**連続学習日数（ストリーク）**・今週・日平均・ポモドーロ回数・累計・1日最高・平均1回・学習日数<br>・**曜日 × 24 時間集中ヒートマップ**・**教科別の時間配分**・**曜日別 / 時間帯別の傾向**（描画アニメーション付き）<br>・学習データに基づくパーソナライズアドバイス |
| **設定（ページ分割型）** | ・**教科設定**: 追加・編集・削除・**24 色カラーパレット**・**長押しドラッグ＆ドロップによる並び替え**<br>・**ポモドーロ設定**: 集中 / 小休憩 / 長休憩の**時間ステッパー**、セット数、状態別背景<br>・**テーマ**: **4 種外観モード**（システム / ライト / ダーク / **濃い灰色**）× 10 種アクセントカラー × **アプリアイコン切替**（**`;` アイコン** 6 配色）<br>・**バックアップ・復元**: ローカル JSON エクスポート / インポート（SAF 対応） |

---

## 技術スタック・プロジェクト構成

- **Language / UI**: Kotlin 2.1.20 / Jetpack Compose (Material 3 Expressive) / `LINE Seed JP`
- **Persistence**: ローカル SQLite (`SQLiteOpenHelper`) + `SharedPreferences`
- **Background**: Foreground Service (`specialUse`) + `SystemClock.elapsedRealtime()`
- **Optimization**: R8 (`isMinifyEnabled = true`, `isShrinkResources = true`)

```text
m4na/
├── docs/
│   └── SPEC.md                  # マスター仕様書
├── android/
│   ├── app/
│   │   ├── build.gradle.kts     # アプリビルド設定（compileSdk 36 / minSdk 26 / targetSdk 35）
│   │   └── src/
│   │       ├── main/
│   │       │   ├── AndroidManifest.xml
│   │       │   ├── java/me/m4sak1/m4na/
│   │       │   │   ├── MainActivity.kt
│   │       │   │   ├── StudyModel.kt
│   │       │   │   ├── StudyTheme.kt
│   │       │   │   ├── StudyDatabase.kt
│   │       │   │   ├── StudyPreferences.kt
│   │       │   │   ├── StudyTimerService.kt
│   │       │   │   ├── StudyAnalytics.kt
│   │       │   │   ├── StudyViewModel.kt
│   │       │   │   ├── StudyBackgrounds.kt
│   │       │   │   ├── StudyCustomUi.kt
│   │       │   │   ├── StudyHomeUi.kt
│   │       │   │   ├── StudyHistoryUi.kt
│   │       │   │   ├── StudySessionUi.kt
│   │       │   │   ├── StudyAnalyticsUi.kt
│   │       │   │   └── StudySettingsUi.kt
│   │       │   └── res/         # M3 アイコン、アプリアイコンプリセット、LINE Seed JP フォント
│   │       └── test/            # ユニットテスト（StudyAnalyticsTest, StudyTimerRestoreTest）
│   └── gradle/wrapper/
├── LICENSE                      # MIT License
└── README.md
```

---

## ビルド・リリース手順

GitHub Actions 等の CI ビルドは使用せず、ローカル環境で R8 最適化済み Release APK をビルドして GitHub Releases に添付します。

### テスト & Release APK ビルド

```bash
cd android
APP_VERSION_CODE=10 RELEASE_VERSION="0.0.1-pre.10" ./gradlew testDebugUnitTest assembleRelease
```

ビルド成果物は `android/app/build/outputs/apk/release/app-release.apk` に出力されます。

- 上書きアップデートを行うため、リリースごとに `APP_VERSION_CODE` を前回より大きい整数に増やしてください（未指定時は `1`）。
- Release APK の署名は環境変数または `android/local.properties`（`RELEASE_STORE_FILE` / `RELEASE_STORE_PASSWORD` / `RELEASE_KEY_ALIAS` / `RELEASE_KEY_PASSWORD`）を参照し、未指定時はローカルの `debug.keystore` で署名されます。

### リリース命名規則

| リリース種別 | タグ / リリース名 | 添付 APK ファイル名 | GitHub Release 設定 |
|---|---|---|---|
| **Pre-release** | `vX.Y.Z-pre.N`（例: `v0.0.1-pre.1`） | `m4na-vX.Y.Z-pre.N.apk`（例: `m4na-v0.0.1-pre.1.apk`） | **Pre-release** を有効化 |
| **通常リリース** | `vX.Y.Z`（例: `v0.0.1`） | `m4na-vX.Y.Z.apk`（例: `m4na-v0.0.1.apk`） | Latest release |

---

## ライセンス

This project is licensed under the [MIT License](LICENSE).
