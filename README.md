# Hyper Island+ · M1 Alpha 03 — update verification

![Project architecture](docs/images/m1-overview.svg)

HyperOS の純正アイランドを利用する独立した Android 拡張アプリ。Xiaomi 公式アプリではありません。HyperBridge は技術資料として参照し、アイコン・UI は独自実装です。

[![Android verification](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/workflows/android.yml/badge.svg?branch=develop%2Fm0)](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions)

## 現在の状態

| 工程 | 状態 |
|---|---|
| M0 / 純正表示 | v0.0.1 で実機確認。初期版復元後の CI も成功 |
| M1 / 表示モード | Alpha 01・02 のCIは成功。実機表示は未確認。Alpha 03 は機能を変えない更新検証版 |
| M1 / 継続署名 | Alpha 02 の固定署名APK生成・証明書照合成功。Alpha 03 との上書き更新試験が次の工程 |
| M1 / 自動復帰・永久表示 | 未実装 |
| M2 / 拡張機能 | 計画 |
| M3 / AI・独自アニメーション | 計画 |
| M4 / 高度なシステム統合 | 計画 |

初期版の実機で音楽との一時的な並列表示があった。v0.0.2–0.0.4 の競合変更後に表示不能となり、v0.0.1 の全ファイルを復元したところ、2026-12-27 にホーム画面の TEST 表示が再確認された。実機画像ではアプリ内部に戻った際に島が見えない状態も確認されており、通知の送信時間と実際の描画時間は別に扱う。完全な排他制御や永久表示は未確認。

## 最新の成果物と次の確認

**2026-12-27 14:50 JST：初の固定署名付き Alpha 02 APK の生成・アップロードに成功。**

[Alpha 02 固定署名 APK（Version Code 6）](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52064703360/artifacts/17957727193) · [成功したビルドログ](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52064703360)

成果物は ZIP（7,096,465 バイト）。展開して HyperIslandPlus.apk を使用する。診断用 debug APK は継続更新に使わない。アプリID、単独署名者、登録済み公開証明書との一致、APKのアラインメント、整合性レポート生成を CI が確認した。単体テスト・Debug/Release Lint・両ビルド・凍結コア照合も合格。

![署名版の上書き更新テスト](docs/images/signed-update-test.svg)

Alpha 03（Version Code 7）は上書き更新の確認専用。Alpha 02 から変更する Android ファイルはビルドのバージョン番号と画面下部のバージョン表示のみであり、機能、権限、通知ペイロード、競合判定は変更しない。Alpha 03 の CI は未確認。生成後は [Actions](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions?query=branch%3Adevelop%2Fm0) の該当コミットで hyper-island-plus-signed-update を取得する。

1. 初回だけ必要に応じて旧デバッグ版をアンインストールし、固定署名 Alpha 02 を導入する。旧アプリのデータはアンインストールで失われる。
2. 通知アクセスと必要な制限付き設定を許可し、Standard の純正表示を確認する。Always-On を選択して設定が保存されることも確認する。
3. Alpha 03 の署名済みAPKが生成されたら、両ZIP内の signing-certificate.txt の SHA-256 指紋が一致することを確認する。
4. Alpha 02 を削除せずに Alpha 03 を上書きインストールする。バージョンコード7への更新、保存したモード、通知アクセスの許可と接続、純正表示を確認する。OSが再許可を要求した場合はその結果を記録する。

署名版の初回生成は合格だが、2つのAPK間の指紋比較、Android上の実際の更新、制限付き設定の維持、10分表示は未検証。秘密鍵の再生成は不要。

## 検証記録

[Alpha 01 のCI](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52058749741) は単体テスト、Android Lint、デバッグAPK、凍結3ファイルのハッシュ照合に成功。ログで永続署名が未登録と確認され、固定署名APKは生成されていない。[Alpha 02 の初回CI](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52060200767)（2026-12-27、`fa7625a`）も凍結コア照合、単体テスト、Debug/Release Lint、Debug/Releaseビルドがすべて成功。05:05 UTC（日本時間14:05）のログでは固定署名未設定のため配布用成果物が生成されなかった。再検証 [52061165109](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52061165109)（`fac8378`）もアプリ本体の全ビルド検証と凍結コア照合が成功したが、14:14 JST のログでは固定署名が未設定で、配布用APKは生成されなかった。14:19 JST の利用者提供画像で、Codespacesの既定 GITHUB_TOKEN を使用した Secrets API の HTTP 403 を確認。スクリプトは鍵生成前の照会で停止していた。[復旧手順更新後のCI](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52062411781)（37f82fa）は14:26 JSTにアプリ本体・凍結コアが合格し、署名は未設定でスキップされた。14:43 JSTの提供画面では CLI のブラウザ認証成功を確認したが、署名登録成功はまだ確認できていない。今回、認証後の再ビルドに向けて不足設定名の診断、登録直後の確認、手動実行時の署名を追加。開発ブランチの配布用ビルドでは署名不足を明示的に失敗扱いにする。当時の修正では競合判定、アプリ機能・バージョンは変更しなかった。続く CI 52064703360（a36b515）で署名まで成功した。

![署名検証の流れ](docs/images/signing-verification.svg)

![署名の設定確認フロー](docs/images/signing-preflight.svg)

図は処理フロー。初回固定署名APKの生成成功は上記CIで確認済み。

署名済みAPKの公開条件に証明書SHA-256の形式、単独署名者、APKのアラインメント、パッケージ名の照合を追加した。成功した場合のみAPK、公開証明書レポート、パッケージ・バージョン・コミット情報、APKのSHA-256チェックサムを公開する。秘密鍵とパスワードは成果物に含めない。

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

applicationId は従来と同じ jp.keiphoto.hyperisland。初回固定署名 Alpha 02 は versionCode 6、更新検証用 Alpha 03 は versionCode 7。初回の固定署名への移行は証明書が違えばアンインストールが必要。

### 初回署名設定（管理者が一度だけ実施・現行の署名は設定済み）

**現行リポジトリでは署名付きビルドが成功済みなので、以下の鍵生成・認証手順を繰り返さない。** 鍵とパスワードを安全にバックアップしてから追加のCLI認証をログアウトする。以下は復旧用の記録。

信頼できるローカル端末の Bash 環境、または信頼できる Codespace で Java、OpenSSL、GitHub CLI を用意し、リポジトリの Actions secrets と variables に書き込めるアカウントで認証する。

通常の Codespaces 認証では Actions Secrets を管理できない場合がある。信頼できる環境で以下を順に実行する。既定の環境変数は永続的に削除せず、各コマンドだけで除外する。

```sh
env -u GH_TOKEN -u GITHUB_TOKEN gh auth login --hostname github.com --web --git-protocol https
env -u GH_TOKEN -u GITHUB_TOKEN bash scripts/setup-signing.sh
```

Git操作にも認証情報を使用するか聞かれたら No を選ぶ。ブラウザで本人が認証を承認する。CREATE はスクリプト内の確認プロンプトが出たときだけ入力する。

![認証エラーからの復旧](docs/images/signing-auth-recovery.svg)

認証・登録後は必要な名前だけ確認できる。

```sh
env -u GH_TOKEN -u GITHUB_TOKEN gh secret list -R keiphotojapan-gif/HyperIslandPlus --app actions --json name --jq '.[].name'
env -u GH_TOKEN -u GITHUB_TOKEN gh variable list -R keiphotojapan-gif/HyperIslandPlus --json name --jq '.[].name'
```

署名設定完了後、追加の認証が不要になったら、必要に応じて `env -u GH_TOKEN -u GITHUB_TOKEN gh auth logout --hostname github.com --user keiphotojapan-gif` で CLI に保存した認証を削除する。鍵とパスワードのバックアップは保持する。認証コード・トークン・秘密鍵・パスワードを共有しない。参考: [GitHub CLI 認証](https://cli.github.com/manual/gh_auth_login)、[Actions Secrets API](https://docs.github.com/ja/rest/actions/secrets)。

鍵はリポジトリ外で作成し、HYPER_SIGNING_KEYSTORE / HYPER_SIGNING_PASSWORD を Actions secrets に、証明書の SHA-256 を HYPER_SIGNING_CERT_SHA256 変数に登録する。鍵とパスワードの安全なバックアップが必須。Codespace の削除前に必ず保管する。スクリプトは最初にリモートの設定を確認し、既存の秘密情報や証明書を上書きしない。登録中断時は同じローカル鍵で再実行できる。既存の証明書と一致しない場合や、不明な既存Secretsがある場合は停止する。登録済み鍵を再生成しないこと。秘密を公開リポジトリ、チャット、ログに貼らない。

署名設定後、develop/m0 への新しい push、該当する push 実行の Re-run all jobs、または利用可能な場合は Android M1 verification の Run workflow から develop/m0 を選択して CI を実行する。署名設定が揃えば release APK に署名し、apksigner で公開証明書を照合する。成果物 hyper-island-plus-signed-update の HyperIslandPlus.apk を継続更新に使う。未設定時は不足している設定名だけをログとジョブ概要に出して署名工程を失敗させる。診断用APKは先に作成されるが、署名版は生成されない。hyper-island-plus-diagnostic-debug-apk は動作検証専用で、継続更新用ではない。固定署名の照合に成功した場合だけ hyper-island-plus-signed-update をアップロードする。署名済みAPKには signing-certificate.txt、package-info.txt、SHA256SUMS.txt が付属する。アプリ内「更新情報」でも実際のバージョンと証明書 SHA-256 を表示する。

![更新情報のUI構成図](docs/images/update-diagnostics.svg)

図は設計図であり、実機スクリーンショットではない。

### 制限付き設定

Android の保護機能であり、アプリ自身による無断解除は行わない。固定署名による上書き更新で既存の設定・通知アクセスの保持を目指すが、Android / HyperOS の判断により再許可が求められる可能性は残る。通知アクセス未接続時はアプリ内からアプリ情報と通知アクセス設定を開ける。接続済みなら再設定を促さない。サービス接続と通知アクセスの許可状態を分離して表示し、許可済み・未接続の場合も無条件に制限付き設定の再許可を求めない。OSの保護は変更しない。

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

以後の開発では競合判定3ファイルを変更せず、README の図・機能・検証結果・APK取得手順を更新する。Alpha 02 の固定署名APK生成・CIは合格。Alpha 03 のCI・2版間の証明書比較・実機での上書き更新・権限保持・M1の表示時間は未確認。main への統合は検証後に判断する。
