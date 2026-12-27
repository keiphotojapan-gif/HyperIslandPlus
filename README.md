# Hyper Island+ · M1 Alpha 04

![Hyper Island+ overview](docs/images/m1-overview.svg)

HyperOS の純正アイランドを利用する独立した Android 拡張アプリ。Xiaomi 公式アプリや特権システムアプリではありません。HyperBridge は技術資料として参照し、UI とアイコンは独自実装です。

[![Android verification](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/workflows/android.yml/badge.svg?branch=develop%2Fm0)](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions)

## 01 / 開発ロードマップ

| フェーズ | 内容 | 状態 |
|---|---|---|
| M0 | 純正表示・権限・競合判定 | 初期版の実機表示成功 |
| M1 Alpha 01〜03 | 表示モード・固定署名・更新 | CI合格・Alpha 03 実機5項目合格 |
| M1 Alpha 04 | 10/30/60分の表示要求・任意の復帰制御 | ソース実装、CI・実機確認待ち |
| M2 | 独自拡張・アイコン・設定UI | 計画 |
| M3 | Hyper Intelligence・音声AI・モーション | 計画 |
| M4 | 対応する高度な端末統合 | 計画 |

## 02 / 取得・更新

**実機確認済みの基準版：[Alpha 03 固定署名APK（Version Code 7）](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52065343186/artifacts/17958182680)**

Alpha 04（Version Code 8）は [開発ブランチのActions](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions?query=branch%3Adevelop%2Fm0) の該当する成功ビルドから `hyper-island-plus-signed-update` を取得し、ZIP内の `HyperIslandPlus.apk` を上書きインストールする。診断用 debug APK は通常の更新に使用しない。Alpha 04 の成果物はビルド完了後に確認する。

![固定署名更新の実績](docs/images/signed-update-test.svg)

### 実機で確認済み（利用者報告）

- [x] Alpha 02 → Alpha 03 をアンインストールなしで更新
- [x] 制限付き設定の再許可が不要
- [x] 通知アクセスの許可が維持された
- [x] Standard で純正島が表示された
- [x] Always-On で純正島が表示された

2026-12-27 の利用者報告。CIは [Alpha 02 / Code 6](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52064703360) と [Alpha 03 / Code 7](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52065343186) の両方で成功。設定済み公開証明書のピン照合、単独署名者、パッケージ名、APK整合性を検証した。2成果物の証明書ファイルの直接比較は未実施。Alpha 03 の実際の表示時間、その他の端末・ROM、復帰機能はこの報告の対象外。

署名鍵を再生成する必要はない。既存鍵とパスワードの安全なバックアップを保持し、追加したCLI認証が不要になったらログアウトする。制限付き設定はAndroidの保護機能であり、無断解除は行わない。今回の実機で設定が維持されたが、今後も全端末で維持される保証はない。

## 03 / 新しい表示モード

![表示モード比較](docs/images/display-modes.svg)

| 項目 | Standard | Always-On |
|---|---|---|
| 表示要求 | 60秒（従来の TEST） | 10 / 30 / 60分（待機） |
| 初期設定 | 従来と同じ | 10分・自動復帰OFF |
| 純正機能が競合 | 終了 | OFFなら終了、ONなら待機 |
| 復帰 | なし | 任意、同じ期限内に最大3回 |
| OS・利用者による通知消去 | 終了 | 終了 |
| 消灯・電源接続変化・許可喪失・観測不能 | 終了 | 終了 |

設定は従来の DataStore に保存し、実行中は変更しない。Standard は初期版と同じ純正通知パラメータを送信する。Always-On は選択時間を通知期限（分）とアイランド期限（秒）に設定する。自動復帰ONの場合だけ、Xiaomi仕様に従い同一通知IDで再表示を要求できる更新パラメータを使う。復帰時は残り時間だけを要求する。

**OSが実際に何分間描画するかは別の問題である。** 通知送信と実描画を同一視しない。上記は10〜60分の有限セッションであり、永久表示、期限到達後の自動再投稿、端末再起動後の自動開始ではない。

## 04 / 復帰制御と初期版の保護

![純正優先と復帰の状態遷移](docs/images/restore-flow.svg)

```mermaid
stateDiagram-v2
    [*] --> Posted: 手動開始・権限確認
    Posted --> Finished: 停止・消灯・通知消去・期限
    Posted --> Finished: 競合 / 復帰OFF
    Posted --> Yielded: NATIVE_RESERVED / 復帰ON
    Yielded --> Posted: READY + 新しい権限確認 + 残時間 + 回数上限内
    Yielded --> Finished: 停止・期限・権限喪失・不明
    Yielded --> Finished: 復帰上限
    Finished --> [*]
```

- 競合判定の `IslandListener.kt`、`IslandCoordinator.kt`、`CapabilityReader.kt` は v0.0.1 とバイト単位で一致させ、CIでハッシュを照合する。観測対象や1秒の監視間隔、判定条件を変更しない。
- `ProbeRuntime` の判定データ取得処理は維持。追加するのは純正優先を受けた後のセッション状態管理と復帰処理。
- 元の判定が明示的な `NATIVE_RESERVED` の時にだけ、自アプリの通知を取り下げる。復帰OFFでは試験を終了する。
- 復帰ONでは元の `READY` 判定と新しい許可確認を経て、最大3回まで同一セッション内に再表示を要求する。期限を延ばさない。権限不明や消灯で終了。
- ユーザーによる停止、OSによる通知消去、プロセス再起動からは自動復帰しない。通知が消去された状態での競合イベントも復帰させないよう確認する。OS描画自体は直接取得できず、一時的な競合や描画抑制の可能性は残る。

## 05 / 今回の実機試験

1. Alpha 03 を削除せず Alpha 04 の固定署名APKを上書き。Code 8、通知アクセス、設定保持を確認する。
2. Standard で従来と同じ TEST が表示されるか確認。
3. Always-On 10分・復帰OFFで、以前と同じ表示・停止挙動を確認。
4. 30分・60分を選び、ホーム画面・他アプリ・消灯時の実際の表示時間を測る。
5. Always-On 10分・復帰ONで手動開始し、音楽再生→停止を試す。元の判定がREADYに戻る場合だけ復帰する。復帰待ちの画面、回数表示、純正の描画を確認する。
6. 復帰待ち中の停止、権限喪失、消灯、期限切れ、通知消去後に再表示されないことを確認する。繰り返し競合時は3回で復帰上限になることを確認。

[実機検証票](docs/DEVICE_ACCEPTANCE.md) · [技術参照](docs/REFERENCES.md)

## 06 / 開発・署名の維持

Kotlin / Jetpack Compose / JDK 17 / Android SDK 35 / Gradle 8.11.1 / AGP 8.9.2。CI は凍結ファイルの検証、JVMテスト、Debug/Release Lint、両APKのビルド、継続署名と証明書照合を実行する。新しい DisplayRun の単体テストで、期限、復帰上限、権限喪失、通知消去、既存モードの動作を確認する。

```sh
bash scripts/verify-frozen-core.sh
$HOME/.local/gradle-8.11.1/bin/gradle :core:island:test :app:lintDebug :app:lintRelease :app:assembleDebug :app:assembleRelease
```

パッケージ名は `jp.keiphoto.hyperisland`、Version Code 8。固定署名は GitHub Actions Secrets の `HYPER_SIGNING_KEYSTORE` / `HYPER_SIGNING_PASSWORD` と変数 `HYPER_SIGNING_CERT_SHA256` を使用する。既存の署名を保持し、署名一致を確認した成果物だけを配布用とする。初回設定スクリプトは復旧用であり、通常の更新では実行しない。鍵とパスワードを公開しない。

過去の認証エラーと復旧は実機検証票およびGit履歴を参照。新しいコードが動作しない場合は Alpha 03 を基準に修正し、安易に競合判定を変更しない。Alpha 04 のCI・実機受入は未確認。main への統合は検証後に判断する。
