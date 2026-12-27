# Hyper Island+ — M0

独立した HyperOS 拡張アプリの初期技術検証版 (`0.0.1-m0`)。企画書 v1.0 の M0 に対応します。**Android の通常 APK であり、Xiaomi 公式・署名済みシステムアプリではありません。**

## この版の範囲

- Kotlin / Jetpack Compose のネイティブ設定・診断画面。独自 Vector Drawable、OS ライト/ダーク対応。
- Xiaomi 公式の `notification_focus_protocol` と `canShowFocus` で端末適合性・許可を診断。
- `miui.focus.param` / `miui.focus.pics` を用いた 60 秒の純正表示試験（手動・1回）。通知 ID 固定。画面消灯・競合候補検知・許可拒否・監視切断・停止時には自分の通知のみキャンセル。期限後の再投稿なし。
- 通知アクセスをユーザーが明示許可した場合のみ、通知メタデータとメディア再生状態を検査。通知本文や楽曲名の保存・送信なし。ネットワーク権限、常時マイク、画面収録、オーバーレイ、Root、Shizuku は不要・未使用。
- 通知送信成功と実際の島描画を区別し、目視結果を DataStore で端末内に保存。

M0 は **Always-On の完成版ではありません**。実機合格後に M1 の Standard / Always-On、終了後復帰、設定永続化等を進めます。M2 の拡張機能と M3/M4 の AI、アニメーションは M0/M1 に混ぜません。純正の全イベントや実描画状態を公的 API で完全に検知することはできず、競合判定には機種差・観測限界があります。競合候補がある場合または観測に失敗した場合は停止します。Focus 承認を回避するコードは含みません。

## ビルド

JDK 17 / Android SDK 35 / Gradle 8.11.1 / AGP 8.9.2 / Kotlin 2.1.20。Gradle Wrapper のバイナリは同梱していません。バージョン指定の CI と Codespaces セットアップを使用します。

GitHub Actions: `Android M0 verification` → `:core:island:test :app:lintDebug :app:assembleDebug`。成功後、Artifacts の `hyper-island-plus-m0-apk` を取得。ビルド失敗時は `m0-verification-reports` とジョブログを確認。初回の APK は検証用署名です。

Codespaces: `.devcontainer/devcontainer.json` から起動し、セットアップ後に次を実行します。

```sh
$HOME/.local/gradle-8.11.1/bin/gradle :core:island:test :app:lintDebug :app:assembleDebug
```

ローカル Android Studio でも Gradle 8.11.1 と SDK 35 を設定して同じタスクを実行できます。開発ブランチで CI を通過させてから main に統合してください。

## 初回実機確認

1. HyperOS 3 対応の Xiaomi / Redmi / POCO 端末に Debug APK を導入。機種、ROM ビルド、Android、Focus プロトコルを記録。
2. アプリ通知と通知アクセスを設定。システムに Focus 通知許可が存在する場合は正規設定で有効にする。`canShowFocus` が許可とならない場合は送信しない。Xiaomi の開発者向け権限申請が必要な場合がある。
3. 音楽や通話などを停止した状態で「60秒の純正表示テストを開始」。ホームに戻り、島表示・消失時間を目視確認。通知欄だけに表示された場合は純正島成功とは判定しない。
4. 音楽を再生した場合に自アプリの通知が停止するか確認。通知監視の範囲外の純正演出は別途目視で検証。競合検知の理由が不明の場合は表示を止めて診断情報を記録する。
5. 「表示された」または「表示なし」で結果を保存。`docs/DEVICE_ACCEPTANCE.md` を参照。

## 開発構成

- `core/island`: Android 非依存の権限・競合優先判定と有限試験ポリシー。JVM ユニットテスト。
- `app/platform`: Xiaomi 端末診断、通知状態監視、DataStore。
- `app/island`: Focus payload、送信・停止、試験状態管理。
- `app/MainActivity.kt`: 診断設定画面。

パッケージ ID は仮の `jp.keiphoto.hyperisland`。M0 は独自アイコンのみ（添付 HyperOS ロゴの採用は個人用 UI 設計時に検討）。既存プロジェクトやシステムアプリの識別子・署名は使用しません。

技術的な参考は `docs/REFERENCES.md` に記載。HyperBridge のコード・画像・UI のコピーは行っていません。M0 は企画書の技術検証用であり、配布・商標・正式承認・安全性の最終判断は別工程です。
