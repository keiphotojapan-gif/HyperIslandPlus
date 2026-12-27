# Hyper Island+ · M1 Alpha 01

![Project architecture](docs/images/m1-overview.svg)

HyperOS の純正アイランドを利用する独立した Android 拡張アプリ。Xiaomi 公式アプリではありません。HyperBridge は技術資料として参照し、アイコン・UI は独自実装です。

[![Android verification](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/workflows/android.yml/badge.svg?branch=develop%2Fm0)](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions)

## 現在の状態

| 工程 | 状態 |
|---|---|
| M0 / 純正表示 | v0.0.1 で実機確認。初期版復元後の CI も成功 |
| M1 / 表示モード | 0.1.0-m1-alpha01 ソース実装。CI・実機未確認 |
| M1 / 継続署名 | CI と初回設定スクリプトを実装。秘密情報の登録が必要 |
| M1 / 自動復帰・永久表示 | 未実装 |
| M2 / 拡張機能 | 計画 |
| M3 / AI・独自アニメーション | 計画 |
| M4 / 高度なシステム統合 | 計画 |

初期版の実機で音楽との一時的な並列表示があった。v0.0.2–0.0.4 の競合変更後に表示不能となり、v0.0.1 の全ファイルを復元したところ、2026-12-27 にホーム画面の TEST 表示が再確認された。実機画像ではアプリ内部に戻った際に島が見えない状態も確認されており、通知の送信時間と実際の描画時間は別に扱う。完全な排他制御や永久表示は未確認。

## 01 / 表示モード

![Mode comparison](docs/images/display-modes.svg)

- Standard: 初期版と同じ TEST ペイロード・60秒の手動試験。
- Always-On: 同じ純正通知経路で10分の期限付き待機表示を要求する試験。OS が実描画と表示時間を決めるため10分表示を保証しない。
- モード選択を端末内 DataStore に保存。試験中の変更を禁止。
- 初期版と同じ競合判定・停止・監視間隔を使用。競合終了後の自動復帰、通知の自動再投稿、起動時の自動開始は未実装。

## 02 / 競合判定の固定

IslandListener.kt、IslandCoordinator.kt、CapabilityReader.kt を v0.0.1 の Git blob SHA に固定し、CI で一致を確認する。後続のメディア残存判定、猶予、安定待ち、追加コールバックは一切導入しない。ProbeRuntime はモードと期限の選択、FocusNotificationEngine はモード別の表示内容と期限のみ追加する。Standard の判定は初期版 ProbePolicy そのものを呼び出す。

```mermaid
flowchart TD
    A[Standard / Always-On] --> B[既存の権限確認]
    C[初期版 IslandListener] --> D[初期版 IslandCoordinator]
    B --> D
    D --> E{READY}
    E -- YES --> F[純正 Focus 通知]
    E -- NO --> G[送信禁止・自通知のみ停止]
    F --> H[HyperOS による描画]
    F --> I[60秒または600秒で終了]
```

## 03 / 署名と更新

![Update process](docs/images/update-flow.svg)

GitHub Actions の一時的なデバッグ署名を配布用に使い続けると、更新時の証明書不一致が発生し得る。継続更新には同一 applicationId、同一署名鍵、増加する versionCode が必要。

今回の applicationId は従来と同じ jp.keiphoto.hyperisland、versionCode は5。過去の4以下から更新できる番号だが、初回の固定署名への移行は証明書が違えばアンインストールが必要。

### 初回署名設定（管理者が一度だけ実施）

信頼できるローカル端末の Bash 環境、または信頼できる Codespace で Java、OpenSSL、GitHub CLI を用意し、リポジトリの Actions secrets と variables に書き込めるアカウントで認証する。

```sh
bash scripts/setup-signing.sh
```

鍵はリポジトリ外で作成し、HYPER_SIGNING_KEYSTORE / HYPER_SIGNING_PASSWORD を Actions secrets に、証明書の SHA-256 を HYPER_SIGNING_CERT_SHA256 変数に登録する。鍵とパスワードの安全なバックアップが必須。Codespace の削除前に必ず保管する。スクリプトは既存のローカル鍵を上書きしない。登録済み鍵を再生成しないこと。秘密を公開リポジトリ、チャット、ログに貼らない。

署名設定後、develop/m0 への push で CI が release APK を署名し、apksigner で証明書を照合する。成果物 hyper-island-plus-signed-update の HyperIslandPlus.apk を継続更新に使う。未設定時は署名版が生成されない。debug APK は動作検証専用で、継続更新用ではない。

### 制限付き設定

Android の保護機能であり、アプリ自身による無断解除は行わない。固定署名による上書き更新で既存の設定・通知アクセスの保持を目指すが、Android / HyperOS の判断により再許可が求められる可能性は残る。通知アクセス未接続時はアプリ内からアプリ情報と通知アクセス設定を開ける。接続済みなら再設定を促さない。

## 04 / 実機テスト

1. [Actions](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions) の該当コミットから APK を取得。固定署名が設定済みなら署名版を選ぶ。
2. 初回移行時に必要な場合のみ旧版をアンインストールし、アプリ通知・通知アクセス・必要な制限付き設定を許可。旧版の観測結果はアンインストールで失われる。
3. Standard でホーム画面に TEST が出ることを確認する。
4. Always-On で待機表示の実測時間、ホーム画面と他アプリでの表示差、停止時の動作を記録する。
5. 音楽再生・停止、消灯、権限喪失で初期版と同じ挙動か確認。
6. 次回の固定署名 APK をアンインストールせず上書きし、設定・通知アクセス保持を確認。

[実機検証票](docs/DEVICE_ACCEPTANCE.md) · [参考仕様](docs/REFERENCES.md) · [実機成功済み初期版の CI](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52057501344)

## 05 / 開発環境とルール

Kotlin / Jetpack Compose / JDK 17 / Android SDK 35 / Gradle 8.11.1 / AGP 8.9.2。Codespaces の既存セットアップを使用する。

```sh
bash scripts/verify-frozen-core.sh
$HOME/.local/gradle-8.11.1/bin/gradle :core:island:test :app:lintDebug :app:assembleDebug
```

以後の開発では競合判定3ファイルを変更せず、README の図・機能・検証結果・APK取得手順を更新する。現時点で M1 の実機表示、署名版生成、上書き更新、権限保持は未確認。main への統合は検証後に判断する。
