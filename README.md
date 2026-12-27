<p align="center">
  <img src="docs/images/hero.svg" alt="Hyper Island+ — independent HyperOS extension" width="100%">
</p>

# Hyper Island+

**HyperOS の純正 Hyper Island を優先する、独立した Android システム拡張プロジェクト。**

現在は **M0 / 0.0.4-m0（初期競合判定への復元版）**。Kotlin / Jetpack Compose で構築し、HyperBridge は連携技術の参考にのみ使用しています。UI・アイコン・パッケージ識別子は独自です。Xiaomi の公式アプリや特権システムアプリではありません。

[![Android M0 verification](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/workflows/android.yml/badge.svg?branch=develop%2Fm0)](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions)

## 01 / 現在の開発状況

![開発ロードマップ](docs/images/roadmap.svg)

**M0 初版は実機で純正描画に成功。v0.0.2 / v0.0.3 で表示不能が続いたとの報告を受け、実機で成功した初版の競合判定・試験ランタイムに復元。復元版のCIと実機は未確認。**

- [x] Kotlin コア・権限判定・競合判定の実装
- [x] Compose 診断画面・独自 Vector Drawable・システムのライト／ダーク連動
- [x] Xiaomi Focus Notification の有限試験・停止処理
- [x] DataStore による目視観測結果の保存
- [x] GitHub Actions の SDK 設定修正、単体テスト、Lint、Debug APK の生成
- [x] Xiaomi 実機で純正 Hyper Island 表示を確認（初版）
- [ ] タイムアウトと初期判定復元版の実機再検証
- [ ] 純正イベントとの競合・権限拒否・停止などの実機受入
- [ ] M1 の Standard / Always-On・安全な復帰制御
- [ ] M2 の独自拡張、M3 / M4 の AI・モーション・高度統合

確認済みビルド: [Actions #52053084797](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52053084797)（2026-12-27、コミット `1b4a94c`）。`:core:island:test`・`:app:lintDebug`・`:app:assembleDebug` が成功し、APK と検証レポートのアップロードも完了。初版については実機でも純正描画を確認しました。v0.0.2 の CI も [成功](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52054912261) しましたが、実機で残存通知による表示不能が確認されました。v0.0.3 の [CI も成功](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52055934328) しましたが、表示不能が続くと報告されました。v0.0.4 の CI・実機結果は未確認です。

## 実機観測と競合改善

![実機観測の図解](docs/images/device-observation.svg)

2026-12-27、Android 16 / API 36、Focus protocol 3、Focus許可・通知アクセス有効のXiaomi端末で、ホーム画面に TEST が表示された。音楽用アイランドとの並列表示も観測されたため、排他制御の完全合格とはしない。停止記録は確認できたが、停止までの時間と原因は未確定。

v0.0.2 と v0.0.3 で追加した残存メディアカード判定、250ms の監視、追加の音声・再生コールバック、3秒・2秒の待機条件を取り消す。v0.0.1 の `IslandListener.kt`、`ProbeRuntime.kt`、コア判定および通知送信コードをそのまま使用し、最初に実機表示できた挙動へ戻す。後続の独自メディアポリシーとそのテストは現行版から取り除くが、Git の履歴に保持する。初版コアの単体テストと CI は維持する。

![初期競合判定の復元](docs/images/media-conflict-policy.svg)

初版と同じく、再生中のセッション、通話・ナビゲーション・アラーム等の通知、他の Focus 通知などを観測する。一般のメディア通知が残っているだけでは競合にしない。一時停止・停止状態は単独では予約扱いしない。観測不能時は安全側に停止する。試験中は1秒間隔で再判定し、他のアプリの通知を削除・改変しない。純正の実描画を直接取得できないため、初版で観測された一時的な並列表示の可能性は残る。競合防止を完全に無効にしたものではない。

## 02 / APK を試す

**v0.0.4 の APK は [開発ブランチの Actions](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions?query=branch%3Adevelop%2Fm0) で v0.0.4 のコミットに対応する成功ビルドから取得する。** 古い成功ビルドを誤ってインストールしないようにバージョンを確認する。別のデバッグ署名で上書きできない場合は、観測結果が消えることを理解した上で旧版をアンインストールしてから導入する。

[初版の実機検証用 APK アーティファクト](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52053084797/artifacts/17953192602)（ZIP、約 8.45 MB）

[検証レポート](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52053084797/artifacts/17953576636) · [最新の Actions](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions) · [実機検証票](docs/DEVICE_ACCEPTANCE.md)

1. GitHub にログインし、アーティファクトを取得。ZIP を展開して `app-debug.apk` を取り出す。期限切れの場合は最新の成功した Actions の Artifacts を使用する。
2. HyperOS の対応端末に検証用 APK を導入し、アプリを開く。Android が求める場合のみ、使用するインストール元の許可を確認する。検証用署名の APK であり正式配布版ではない。
3. 診断画面からアプリ通知と通知アクセスを許可し、端末が提供する Focus 通知設定を確認。Focus の許可が不明・拒否なら送信しない。
4. 音楽・通話などを停止し、画面点灯・ロック解除状態で「60秒の純正表示テストを開始」。ホームに戻り、パンチホール付近で実際の純正島の表示と消失を目視する。
5. アプリで「表示された」または「表示なし」を記録。通知欄だけの表示は島の成功ではない。続いて音楽再生・画面消灯・権限解除・停止の試験を行う。

![M0 診断画面の構成図](docs/images/m0-screen.svg)

*画面は実装済みの診断 UI を図式化したイメージです。実機スクリーンショットではなく、図中の数値・許可状態は例示です。*

## 03 / システムの仕組み

![システムのアーキテクチャ](docs/images/architecture.svg)

```mermaid
flowchart TD
    A["通知メタデータ・音楽再生・端末状態"] --> B["CapabilityReader / IslandListener"]
    B --> C["IslandCoordinator"]
    D["ユーザーの手動開始・停止"] --> C
    C --> E{"条件を満たす？"}
    E -- "YES" --> F["FocusNotificationEngine"]
    E -- "NO / UNKNOWN" --> G["送信しない・自通知のみ停止"]
    F --> H["HyperOS が純正アイランドを描画"]
    H -. "目視結果" .-> I["ProbeStore / DataStore"]
```

M0 は Android の通常通知に Xiaomi の `miui.focus.param` と `miui.focus.pics` を付加し、OS に描画を委ねます。アプリ独自のオーバーレイによる島の偽装は行いません。端末の `notification_focus_protocol`、`canShowFocus`、アプリ通知の状態を確認し、通知アクセスに接続され、画面点灯中で観測範囲内の競合がない場合だけ、手動試験を許可します。Focus 承認が必要な場合、正規の設定・申請を使用してください。

### 純正機能優先・重複防止

```mermaid
stateDiagram-v2
    [*] --> Waiting
    Waiting --> Probe: 手動開始 / READY
    Probe --> Finished: 60秒・停止・消去
    Probe --> Finished: 競合検知・権限喪失・画面消灯
    Finished --> Waiting: 再診断
    Waiting --> Blocked: 条件不成立 / 不明
    Blocked --> Waiting: 条件回復・再診断
```

通話、再生中のメディアセッション、Focus 通知、既知の一部システムアプリの進行中通知などから競合候補を検知します。純正の実描画やすべてのシステムイベントを直接取得できるわけではありません。競合を検知した場合や判定が不明の場合は自アプリの試験通知だけを停止し、他アプリの通知を削除・改変しません。60秒試験を無制限に再投稿することもありません。

## 04 / 実装構成

```text
HyperIslandPlus/
├── app/
│   ├── MainActivity.kt           # 設定・互換性診断・目視結果
│   ├── platform/                 # CapabilityReader, IslandListener, ProbeStore
│   ├── island/                   # FocusNotificationEngine, ProbeRuntime
│   └── res/drawable/             # 独自アプリ・通知アイコン
├── core/island/                  # Android 非依存の判定ロジックとテスト
├── docs/
│   ├── images/                   # README 用のオリジナル SVG 図
│   ├── DEVICE_ACCEPTANCE.md       # 実機受入チェック
│   └── REFERENCES.md              # 参照仕様
├── scripts/                      # Codespaces / コア検証
└── .github/workflows/android.yml  # CI / APK
```

実際の Android ソースは `app/src/main/java/jp/keiphoto/hyperisland/` 以下。独立した仮パッケージ ID は `jp.keiphoto.hyperisland` です。

## 05 / 開発・ビルド

JDK 17、Android SDK 35、Build Tools 35.0.0、Gradle 8.11.1、AGP 8.9.2、Kotlin 2.1.20。GitHub Actions は Ubuntu 24.04 に固定し、既存 SDK を検出、必要なパッケージだけを準備します。Gradle Wrapper バイナリは未同梱のため、CI または Codespaces で固定バージョンを使用します。

Codespaces は `.devcontainer/devcontainer.json` から起動し、セットアップ後に実行:

```sh
$HOME/.local/gradle-8.11.1/bin/gradle :core:island:test :app:lintDebug :app:assembleDebug
```

ローカル Android Studio でも同じ Gradle / SDK を設定してください。SDK のない環境では `bash scripts/verify-core.sh`（Kotlin コンパイラと Java が必要）でコアのスモークチェックが可能です。

CI ではテストや Lint を無効化せず、失敗時はログを読み修正します。検証済みの変更のみ main に統合し、端末受入の結果と CI 合否は区別して記録します。

## 06 / 次の開発フェーズ

- **M1 / Hyper Core** — M0 の実機受入合格を条件に着手。Standard / Always-On、設定保存、純正優先の表示停止・復帰。純正側の表示期限・権限を尊重し、常時表示を保証できない機種は明示する。
- **M2 / Hyper Extensions** — 通信速度、バッテリー状態、クイック操作など、既存機能と重複しない拡張。実データのみを表示。
- **M3 / Hyper Intelligence** — ユーザー起動の音声・テキスト AI、独自の光・波形・形状変化。AI を無効にしても基礎システムは動く。
- **M4 / Deep Integration** — 標準アシスタント、許可された画面認識、対応する端末内 AI。特権システム統合は別計画。

M0 は Always-On 完成版ではありません。オーバーレイ、Root / Shizuku、ネットワーク通信権限、マイク、AI はこの版では使用しません。通常 APK からメーカー署名・特権を取得できるとは限りません。

## 07 / プライバシーとライセンス

通知アクセスはユーザーが明示的に許可した場合だけ使用します。通知本文、送信者、楽曲名などを保存・送信しません。観測結果のみ端末内に保存し、消去できます。独自アイコンを使用し、添付 HyperOS ロゴは個人用 UI の候補として管理します。一般公開版では商標条件を確認し公式製品との誤認を防ぎます。

HyperBridge（Apache-2.0）は公開資料・設計の参考であり、今回の実装ではコード・UI・アイコンをコピーしていません。将来の再利用時にはコミットと由来を固定し、ライセンス・著作権・必要な NOTICE を維持します。[技術参照一覧](docs/REFERENCES.md)

## 08 / 開発記録と README 更新ルール

開発のたびに README の機能説明、ロードマップ、システム図、UI 図、最新 CI 結果、APK の取得方法、未検証事項を更新する。図が実装・仕様変更と矛盾しないようにする。実機スクリーンショットと設計図は明示的に区別し、成功していない処理を完了扱いしない。

**2026-12-27（v0.0.4 復元）** — 表示不能が続くとの報告に基づき、実機で表示できた v0.0.1 の競合判定・試験ランタイムをバイト単位で復元。SDK環境修正、権限確認、診断画面、通知ペイロード、独自アイコンは維持。新しいバージョン番号で再ビルド。実機検証前に M1 を混ぜない。

**2026-12-27（v0.0.2 再観測後）** — 音楽終了後の残存カードによって開始ボタンが無効になる問題を確認。v0.0.3 で再生状態と残存通知を区別し、3秒の猶予＋2秒の安定確認、自動再判定、回帰テストを追加。ビルド・実機確認は別工程。

**2026-12-27（実機観測後）** — 初版の純正描画成功、音楽との並列表示を確認。競合判定強化・診断理由・安定待ち・追加単体テストを実装。改善版のビルドと再受入は未確定。

**2026-12-27** — M0 ソース登録。SDK 設定の不具合（旧 `tools` パッケージ、次いで `sdkmanager` が PATH にない問題）を修正し Ubuntu 24.04 に固定。CI 成功、APK 生成済み。実機受入を次のゲートとして設定。README の図解・検証記録・APK 手順を追加。
