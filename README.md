# Hyper Island+ · M3 Alpha 06 / Gemini Quick Setup

![Hyper Island+ overview](docs/images/m1-overview.svg)

HyperOS の純正アイランドを利用する独立した Android 拡張アプリ。Xiaomi 公式アプリや特権システムアプリではありません。HyperBridge は技術資料として参照し、UIは独自ブランドを維持し、LiquidDroid・Glasmio・Inter・Lucideの利用可能な実装を導入しています。

[![Android verification](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/workflows/android.yml/badge.svg?branch=develop%2Fm0)](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions)

## 01 / 開発ロードマップ

| フェーズ | 内容 | 状態 |
|---|---|---|
| M0 | 純正表示・権限・競合判定 | 初期版の実機表示成功 |
| M1 Alpha 01〜03 | 表示モード・固定署名・更新 | CI合格・Alpha 03 実機5項目合格 |
| M1 Alpha 04 | 10/30/60分の表示要求・任意の復帰制御 | CI・署名成功、実機確認待ち |
| M1 Alpha 05 | 独自待機アイコンの選択・永続保存 | CI・署名成功、実機確認待ち |
| M1 Alpha 06 | LiquidDroid portable の実際の描画エンジンと操作バー | CI・署名成功、実機確認待ち |
| M1 Alpha 07 | 背景・設定パネル・選択モーション刷新 | CI・署名成功、アプリ起動と要求中画面を利用者画像で確認 |
| M1 Alpha 08 | iOS風2タブ・診断分離・公式色とOSS文字スタイル | 修正版CI・固定署名成功、実機未確認 |
| M1 Alpha 09 | 階層型設定・独自スイッチ・円形戻るボタン・遷移 | CI・UIテスト9件合格、利用者画像で画面表示確認 |
| M1 Alpha 10 | 整列・タイポグラフィ・設定アイコン・状態色の修正 | 署名CI成功、UI検証はKVM準備で中断 |
| M2 Alpha 01 | Live Label：純正島への短文表示 | 固定署名CI成功、実機確認待ち |
| M2 Alpha 02 | Live Profiles：表示設定を3件保存・呼び出し | 固定署名CI成功、UI 17/18合格、実機確認待ち |
| M3 Alpha 01 | Hyper Intelligence：音声入力・端末内操作アシスタント | 署名CI・UI検証合格、実機確認待ち |
| M3 Alpha 02 | OpenRouter無料モデルによる生成AIチャット | 署名CI・UI検証合格、実通信未確認 |
| M3 Alpha 03 | Siri風発光・音声認識・読み上げ・固定入力欄 | 署名CI・UI検証合格 |
| M3 Alpha 04 | Geminiポップアップ | DisplayMode衝突、Alpha 05で修正 |
| M3 Alpha 05 | 通知起動・動的ポップアップ | 署名CI・UI検証合格 |
| M3 Alpha 06 | 初回登録・認証キー対応 | 実装、CI未確認 |
| M4 | 対応する高度な端末統合 | 計画 |

## 02 / 取得・更新

**実機確認済みの基準版：[Alpha 03 固定署名APK（Version Code 7）](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52065343186/artifacts/17958182680)**

**CI成功済み：[Alpha 04 固定署名APK（Version Code 8）](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52067787080/artifacts/17959048312)** — [CI 52067787080](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52067787080)（aa0f3c0、2026-12-27 15:20 JST）。単体テスト・Lint・Debug/Releaseビルド・凍結コア・固定署名と証明書照合・成果物公開すべて成功。Alpha 04の実機での時間と復帰は未確認。

**CI成功済み：[Alpha 05 固定署名APK（Code 9）](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52070295107/artifacts/17960516273)**

**CI成功済み：[Alpha 06 固定署名APK（Code 10）](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52071231239/artifacts/17959619592)** — [CI](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52071231239) で本家の単体テスト・両ビルド・固定署名が成功。実機描画は未確認。

**CI成功済み：[Alpha 07 固定署名APK（Code 11）](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52072290894/artifacts/17961311880)** — [CI](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52072290894)。利用者画像でAlpha 07の画面表示・Focus許可・60分の表示要求中を確認。純正島の実際の表示、復帰、屈折品質・性能は未確認。

**CI成功済み：[Alpha 08 固定署名APK（Code 12）](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52075012693/artifacts/17961818806)** — [修正版CI](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52075012693)（c66752d）。初回の型名衝突は明示importで修正済み。単体テスト、Lint、Debug/Release APK、凍結コア、デザイン資産、固定署名の照合に成功。実機未確認。

**CI成功済み：[Alpha 09 固定署名APK（Code 13）](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52077836189/artifacts/17963810800)** — [署名CI](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52077836189)、[UIテスト9件合格](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52077836486)（e8e2193）。利用者画像でホーム・設定・表示モードの表示を確認。実際の純正アイランド・復帰時間は未確認。

**CI成功済み：[Alpha 10 固定署名APK（Code 14）](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52079850688/artifacts/17964022941)**。UI検証 run 52079850591 はKVM準備で停止し、テスト未実行。

**CI成功済み：[M2 Alpha 01 固定署名APK（Code 15）](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52083045114/artifacts/17964634233)**。

**CI成功済み：[M2 Alpha 02 固定署名APK（Code 16）](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52083520656/artifacts/17966210322)** — [署名CI](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52083520656)、[UI検証](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52083520675)。Android 35エミュレーターで18件実行、17件合格。失敗はSettingsNavigationUiTestの選択状態のアサーション。M3ではDataStore保存に加えComposeセマンティクスの反映を待つ検証へ修正した。原因が非同期反映だけかは再検証が必要。

**CI成功済み：[M3 Alpha 01 固定署名APK（Code 17）](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52085436837/artifacts/17966024019)** — [署名CI](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52085436837)・[UI検証](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52085436885) ともに合格。M2で失敗していた選択状態のテストも合格。実機未確認。

**CI成功済み：[M3 Alpha 02 固定署名APK](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52086450360/artifacts/17966718844)**。[UI検証](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52086450490)も合格。実通信は未確認。M3 Alpha 03（Code 19）はActionsの該当成功ビルドから取得する。

![固定署名更新の実績](docs/images/signed-update-test.svg)

### 実機で確認済み（利用者報告）

- [x] Alpha 02 → Alpha 03 をアンインストールなしで更新
- [x] 制限付き設定の再許可が不要
- [x] 通知アクセスの許可が維持された
- [x] Standard で純正島が表示された
- [x] Always-On で純正島が表示された

2026-12-27 の利用者報告。CIは [Alpha 02 / Code 6](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52064703360) と [Alpha 03 / Code 7](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52065343186) の両方で成功。設定済み公開証明書のピン照合、単独署名者、パッケージ名、APK整合性を検証した。2成果物の証明書ファイルの直接比較は未実施。Alpha 03 の実際の表示時間、その他の端末・ROM、復帰機能はこの報告の対象外。

署名鍵を再生成する必要はない。既存鍵とパスワードの安全なバックアップを保持し、追加したCLI認証が不要になったらログアウトする。制限付き設定はAndroidの保護機能であり、無断解除は行わない。今回の実機で設定が維持されたが、今後も全端末で維持される保証はない。

## LiquidDroid / 実際のライブラリ導入

![LiquidDroid 操作バー構成](docs/images/liquid-dock.svg)

[NiladriHazra/LiquidDroid](https://github.com/NiladriHazra/LiquidDroid) の portable 版の描画ソースをコミット `bea01534535a51bc8d9e0f2c680c5a12ee4fa8cb` に固定して組み込んだ。上流の [RuneBackdrop.kt](https://github.com/NiladriHazra/LiquidDroid/blob/bea01534535a51bc8d9e0f2c680c5a12ee4fa8cb/library/portable/src/main/kotlin/dev/liquiddroid/portable/RuneBackdrop.kt) と6件の GlassSampleTest を直接収録。既存のCompose 依存関係・SDK・JDK・ABI・アプリIDを維持する。Alpha 06のCIで既存のCompose環境とのコンパイル互換性を確認済み。フル版のRust/Runeエンジン、51種のコントロール、ネイティブAARは未導入。

操作バーをスクロールコンテンツの外側の兄弟レイヤーに配置し、`rememberRuneBackdrop`、`runeSource`、`runeGlass` で実際の背景をサンプリングする。API 33+ はGPUぼかしと屈折シェーダ、API 31〜32はぼかしと軽い拡大、API 30以下・ソフトウェア描画・OFF時は不透明フォールバック。初期設定ON、外観設定からOFFにでき、DataStoreに保存する。開始・停止の既存コールバックと有効条件、通知アクセス、純正通知・アイコン・復帰制御は維持。画面下部のバーの実測高さをスクロール余白に反映し、短い画面では従来のインライン操作を使用する。SystemUIの純正島には適用しない。

ライセンスは Apache-2.0。上流ソース・テストの出典、Git blob、ライセンスは [第三者ソフトウェア通知](docs/LIQUIDDROID.md) を参照。APK内にも元のライセンスを収録する。図は設計イメージで、端末の実測画像ではない。

### Alpha 07 / Liquid Glass の適用拡張

![UIとサンプリング構造](docs/images/liquid-design.svg)

独立したアプリ内のグラデーション背景を設定パネル6個とプレビューの本家 runeGlass でサンプリングし、下部操作バーは別のスクロールソースをサンプリングする。選択カードはMaterial3を維持し180msの選択色・枠線の遷移、プレビューは220msの状態遷移を追加。プレビューは通知要求状態であり純正アイランドの表示検出ではない。幅350dp未満またはフォント倍率1.5以上では選択肢を1列にし、高さ300dp未満・幅280dp未満・フォント倍率1.5超ではインライン開始停止を使用する。ガラスのON/OFFと不透明フォールバックを維持。CIで本家ソース、テスト、ライセンスのハッシュも固定照合する。通知・競合・復帰制御、署名、権限は変更しない。描画性能と実機動作は未確認。

### Alpha 08 / Apple HIG に沿った情報設計

![シンプルなホームと設定](docs/images/minimal-ui.svg)

[Apple HIG Materials](https://developer.apple.com/design/human-interface-guidelines/materials) の操作層とコンテンツ層の分離に従い、すべての設定パネルをガラスにする従来の方式を廃止。LiquidDroid の実際のレンズを下部タブのみに使い、内容は無彩色のグループリストとする。

- ホーム：表示要求状態、プレビュー、開始/停止、表示モードのみを中心に表示。
- 設定：モード・時間・アイコン・自動復帰・外観。
- 通知・診断：従来の権限操作、端末/ROM、競合・許可状態、観測記録、署名指紋を保存・表示。
- このアプリについて：OSSライセンスと出典。

[Apple HIG Color](https://developer.apple.com/design/human-interface-guidelines/color) の現行システム色（青 #0088FF / #0091FF、緑 #34C759 / #30D158、赤 #FF383C / #FF4245、システムグレー等）を適用。主要ボタンは高コントラスト青 #1E6EF4 / #5CB8FF。ライト/ダークに自動追従する。Appleのロゴ、SF Pro、SF Symbols、CoreGlyphs等の固有資産は配布権が確認できないため使用しない。Glasmioの実際の色トークンと文字スタイルソース、Inter可変フォント、Lucideのベクターを導入。日本語はAndroidのフォールバック。詳細は [設計出典とライセンス](docs/IOS_DESIGN_SOURCES.md)。

この変更はアプリのUIのみ。純正アイランドの外観をOS外から改変しない。競合判定、通知、復帰、権限、署名、DataStoreのキー・値は従来通り。CIで固定したデザイン資産も照合する。端末での表示・操作確認は未実施。

### Alpha 09 / 参考画像に基づくコントロールの再構築

![階層型設定とコントロールの設計図](docs/images/ios-controls.svg)

利用者が提示したiOS 27風設定画面5枚を優先的な視覚基準にし、[Apple HIG Buttons](https://developer.apple.com/design/human-interface-guidelines/buttons)、[Toggles](https://developer.apple.com/design/human-interface-guidelines/toggles)、[Lists and tables](https://developer.apple.com/design/human-interface-guidelines/lists-and-tables)、[Navigation and search](https://developer.apple.com/design/human-interface-guidelines/navigation-and-search) および [Glasmio design reference](https://github.com/NEORUAA/Glasmio/blob/9433e00dfbfe2170117728bb4117cca645619dce/docs/design-reference.md) に基づいて設定画面・操作部品を再構築。参考画像はAPKや公開リポジトリに収録せず、独自図解のみを追加。

- 設定一覧を短く整理し、モード・時間・アイコン・自動復帰・外観・診断・情報を個別の画面に分離。ヘッダーに中央揃えタイトル、44dp円形戻るボタン。既存のLiquidDroidを戻るボタンと下部タブに利用。
- 63×28dpのスイッチ、37×24dpの白い楕円ノブ、2dp内側余白。タップと横ドラッグ、押下時の形状変化、スプリングアニメーション、無効状態、RTL対応、Role.Switchを独自実装。Glasmioの公開測定値を参考にしたもので、本家スイッチソースやApple非公開実装の移植ではない。
- 50dpのカプセル型開始/停止ボタン、押下時縮小。52dp最小行高、20dp左右余白、0.5dp区切り線、26dpの連続曲率風コーナー。画面遷移は250msスライドとフェード。スクロール状態を画面ごとに保持。
- ナビゲーションヘッダーの実測高さに合わせてコンテンツ余白を調整。ホームの表示時間は直接時間設定へ移動。スイッチアニメーションの位置・伸びを描画範囲内に制限。
- スイッチ寸法、ドラッグ範囲、確定位置のJVMテスト3件を追加。実際のタッチ挙動・画面遷移・描画性能・参考画像との一致度は実機で確認する。

競合判定、通知送信、復帰、権限、保存設定、固定署名を変更しない。Inter、Lucide、Glasmioのトークン・文字スタイルとLiquidDroidの上流ソースを維持する。Appleの固有フォント・ロゴ・SF Symbols・壁紙は収録せず、完全なUIKitの再現を保証しない。

### Alpha 09 / Android UI 自動検証の追加

![UI自動検証の範囲](docs/images/ui-verification.svg)

従来のJVMテスト・Lint・署名ビルドに加えて、別の [Android UI interaction verification](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/workflows/ui-verification.yml) ワークフローを追加。Android 35の標準エミュレーターで、Compose UIのクリック、ドラッグ、無効状態、戻る、選択、設定保存とActivity再生成を検証する。実装済みのテストは9件。テスト用セマンティックタグを追加する以外、画面・動作・既存設定を変更しない。アプリのVersion Code 13は維持。

通常の署名ビルドから独立して動き、署名鍵や通知アクセス許可を使用しない。テスト環境の設定のみを書き換える。標準AndroidではHyperOS固有のFocusプロトコル・実際の純正島・端末GPUの描画性能を確認できないため、これらは引き続き実機検証が必要。Alpha 09のUIテスト9件は実際にAndroid 35エミュレーターで実行され、全件合格（run 52077836486）。Alpha 10の追加整列テスト3件を含む12件の結果は未確認。

参考：[Android Developers / Compose testing](https://developer.android.com/develop/ui/compose/testing) ・ [Android Emulator Runner](https://github.com/ReactiveCircus/android-emulator-runner/tree/a421e43855164a8197daf9d8d40fe71c6996bb0d)。

### Alpha 10 / タイポグラフィ・整列・アイコン

![整列と文字階層の修正図](docs/images/typography-alignment.svg)

2026-12-27の利用者画像から、値の長さや選択状態で矢印・チェックが移動する問題、ホームの準備完了が赤く表示される問題、文字の階層が弱い問題を確認した。共通のItemを再構築し、余白20dp、アイコン30dp、右端20dpアクセサリー枠を固定。値列は余白を詰めず右揃えとし、未選択でも同じチェック枠を確保。狭い幅・フォント倍率1.5以上ではラベルと値を上下に配置して読みやすさを優先する。アイコン付きグループの区切り線はラベル位置に合わせる。

[Apple HIG Typography](https://developer.apple.com/design/human-interface-guidelines/typography) の文字階層に沿い、34sp/Boldの大タイトル、17sp/Semiboldのナビゲーション・操作、17sp/Mediumの行ラベル、17sp/Regularの値、13sp/Mediumのセクション名を使用する。Glasmioの既存文字スタイルとInterを保持し、日本語はAndroidのフォールバック。数値は等幅数字を指定。正常状態は白/黒の文字と緑のチェック、待機・動作中等は状態に応じた小さなアイコンで区別。SurfaceのcontentColorを明示し、エラー色と面色の衝突を解消。

Apple HIGの現行システム色を参考に、モード・時間・アイコン・復帰・外観・診断・情報に意味のある30dpの色付きアイコンを追加。Lucideの同じ固定コミットから8個のベクターを追加（ISC / Feather MIT、既存ライセンス収録済み）。下部タブの選択背景を連続的に移動するスプリングに変更。通知用アイコンと元の描画エンジンは変更しない。Appleの非公開資産は収録しない。図は独自の設計イメージで実機キャプチャではない。

新規UIテスト3件で右端の一致、選択変更で位置が移動しないこと、文字倍率1.7時の表示を確認する構成。Alpha 10の実行結果は未確認。

## M2 / Live Label

![Live Label](docs/images/live-label.svg)

Always-Onで短いメッセージを設定し、次回の手動開始時に純正Focus通知のテキストへ渡す。最大12 Unicodeコードポイント、制御文字・改行・不正なUnicodeは拒否。空欄で従来の「待機」に戻る。端末内DataStoreに保存し、外部通信・新規権限・自動投稿は追加しない。個人情報の入力は避けること。実際の表示範囲はHyperOSが決定する。

StandardのTEST、競合判定、通知監視、復帰回数・期限、通知ID、署名、権限処理は維持。既存DisplayRunの状態遷移とProbeRuntimeは変更しない。表示オプションと通知の文字列のみ拡張。新規テストはJVM 7件、入力UI 3件、通知JSON 2件。エミュレーターのKVM準備に待機・アクセス確認とソフトウェアCPUエミュレーションへのフォールバックを追加。テスト結果は未確認。

## M2 Alpha 02 / Live Profiles

![Live Profiles / 設計図](docs/images/live-profiles.svg)

Always-Onの停止中に、ホームまたは設定の「プロファイル」から現在のひとこと・表示時間・アイコン・自動復帰を3つのスロットへ保存できる。保存済み設定を適用しても通知の送信は行わず、従来の開始ボタンを押した場合だけ既存のProbeRuntimeで表示を要求する。上書き・削除は確認ダイアログを経由する。適用はDataStoreの単一トランザクションで4項目をまとめて更新する。Standardでは非表示とし、保存層もStandardでの変更を拒否する。保存内容は端末内のみ、不正・未知のプロファイル形式は読み込まない。既存の設定値、通知、表示期限、競合判定、復帰処理、権限、署名は保持する。

JVMテスト4件（組み合わせの往復、破損データ、スロットキー、既存セッションポリシー）とAndroidテスト1件（保存・適用・上書き・削除・モード制限）を追加。既存の整列テストの行数も更新。UI検証ワークフローは次のpushで実行中の検証をキャンセルしない設定へ変更した。Alpha 01と02のCIおよび実機確認は記録時点では未完了。

## M3 Alpha 01 / Hyper Intelligence

![Hyper Intelligence / 操作フロー](docs/images/hyper-intelligence.svg)

ホーム・Intelligence・設定の3タブ構成。独自の状態連動オーブ、文字入力、音声入力を追加。音声はAndroidの [RecognizerIntent](https://developer.android.com/reference/android/speech/RecognizerIntent) を利用し、説明を確認してから認識サービスを起動する。オフライン優先フラグはサービスに無視される場合があり、音声が外部に送信されないとは保証できない。認識アプリがない場合は文字入力へフォールバックする。録音・入力履歴の独自保存、常時待受、バックグラウンド録音、新規権限、独自外部APIは追加しない。

初期版の解釈は生成AIではなく、対応する日本語を有限の型付きコマンドへ変換する端末内ルールベースエンジン。開始、停止、状態、ヘルプ、モード、10/30/60分、ひとこと、プロファイル1〜3に対応。引用符のない音声入力「ひとことを撮影中にして」にも対応。確認と実行を分離し、音声認識結果を自動実行しない。未対応命令は拒否する。音声起動時や入力上限超過時は古い入力と確認済みコマンドを破棄する。実行前に現在の状態を再確認し、開始・停止は既存ProbeRuntime、設定変更は既存DataStoreに委譲。既存競合判定・権限・通知・期限・復帰・署名を維持。実行受付は実際の純正描画成功を意味しない。

追加JVMテスト7件、Android UIテスト4件。確認前の実行防止、開始不可、編集・取消、Intelligenceタブからの復帰、音声向け構文を検証する。M2の失敗した選択アサーションは削除せず、セマンティクス反映待機を追加した。CIと実機は未確認。生成AI、音声読み上げ、ウェイクワード、純正アイランド上のAI専用表現は未実装。

## M3 Alpha 02 / 無料生成AI

![無料生成AIの接続と確認フロー](docs/images/free-generative-ai.svg)

AI操作タブから「AIと会話」を選び、[OpenRouter APIキー](https://openrouter.ai/keys) を利用者自身で発行・入力する。入力と直近会話の外部送信に同意した場合のみ送信する。キーはAPK・GitHub・DataStore・ログ・保存状態に記録せず、チャット画面のメモリのみで保持する。画面を離れると破棄する。

固定HTTPSエンドポイント chat/completions に openrouter/free のみを指定し、provider.max_price の prompt/completion/request/image を0、data_collection を deny に指定する。有料モデルへの代替、ツール・プラグイン、外部検索、アプリ側自動再試行は実装しない。無料枠の上限、提供元の稼働状況・データポリシー条件によっては応答できない。外部サービスの条件は変わり得るためキーの利用制限も確認する。無料利用のためにクレジットを購入する必要はない。

日本語会話、直近最大8メッセージの画面内履歴、1回1000 UTF-16コード単位の入力・最大768生成トークンを使用。通知、曲名、位置情報、端末状態をモデルへ自動送信しない。音声認識は従来の操作画面のみ。AIが提案した対応コマンドは厳格な最終行解析を通し、利用者が操作画面へ転送してから、既存の確認・実行ボタンを使用する。モデルが直接端末を操作する経路はない。切断・利用上限・未対応応答はエラー表示し、秘密をログに出さない。

追加する権限は通常権限 INTERNET のみ。初期競合判定、通知アクセス、自動復帰、固定署名を維持する。JVMテスト6件、Androidテスト7件（JSONと偽通信を利用）を追加。実通信、無料モデルとの互換性、CI、実機描画は未確認。キーをチャットやGitHubへ貼らないこと。

## M3 Alpha 03 / Voice Intelligence

![音声UIの状態遷移](docs/images/voice-intelligence.svg)

独自の画面端発光とオーブを待機・認識・生成・読み上げの4状態で切り替える。マイク認識のRMSに応じて発光を変化させる。認識は利用者の明示操作とRECORD_AUDIO許可後のみ、最大25秒。端末内認識を優先し、通常の認識サービスでは外部送信される可能性を説明する。初回許可後は再度マイクを押して開始する。認識文字は編集・送信操作までAIに送信しない。日本語の端末内音声が利用可能な場合のみ、明示的にオンにした読み上げを実施する。画面離脱・Activity一時停止時は音声処理を停止する設計。本文だけをスクロールし、入力欄とマイク・送信を下部固定し、IME余白を考慮する。APIキーは引き続き画面内メモリのみ。無料ルート・操作確認・純正島の競合判定は保持する。Apple非公開実装ではなくアプリ内独自描画。音声サービス互換性、画面端の品質、ライフサイクルとCIは未確認。

## M3 Alpha 04 / Gemini Popup

![Gemini popup](docs/images/gemini-popup.svg)

Alpha 03の署名CIとUI検証は合格。[署名APK](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52088529065/artifacts/17967836235)。

AIと会話から透明な前景Activityを起動し、画面上部の黒い角丸パネル内で入力・音声認識・回答・操作確認を完結させる。純正Focus通知の描画領域を拡張する機能ではなく、Androidの通常Activityであり、他アプリに対する常駐オーバーレイは使わない。Gemini 3.5 Flash-Lite固定のgenerateContentを使用し、有料モデルへのフォールバックや検索ツールは使用しない。課金設定は利用者のGoogleプロジェクトに依存するため課金無効のプロジェクトが必要。キーは初回保存時にAndroid KeystoreのAES-GCMで暗号化し、削除可能。会話は画面内メモリ。端末の写真・連絡先・メッセージの取得は未実装。既存の競合判定と実行制限を維持。実通信・CI・端末上の表示は未確認。

## M3 Alpha 05 / Island Launch

[署名APK（Code 21）](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52105566613/artifacts/17974158906) / [UI検証](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52105566583) はともに合格。Alpha 04で発生したMaterial3のDisplayModeとの衝突は明示importで解消。Always-Onの通知タップ先をポップアップへ変更し、待機時148dp、拡大時最大620dpの状態連動アニメーションと型付き操作カードを追加。既存競合判定、表示期限、署名、Standardは保持。純正アイランドのタップ実機挙動とGemini実通信は未確認。

## M3 Alpha 06 / Gemini Quick Setup

![初回登録と次回起動](docs/images/gemini-quick-setup.svg)

Google AI Studioの現行 AQ. 形式の認証キーおよび従来の AIza 形式を受け付ける構文検証をGemini専用に追加。従来OpenRouter用の入力検証がドットを拒否していた問題を修正。実際の認証はGoogleが行う。キーはコピーし、明示的な「キーを貼り付け」操作または通常の貼り付けで入力する。無料枠プロジェクトと送信への同意後、「保存して開始」を押すと同意とキーをAES-GCMで暗号化保存。次回は読み込んで接続設定を省略する。従来保存済みのキーは同意を再確認する。接続解除でキーと同意を削除できる。未同意・未保存・読込失敗時は通常の設定へ。自動リクエストは送らず、既存の明示操作でのみ送信する。キーや会話は公開ソース・APK・ログに埋め込まない。利用者のキーは利用・公開せず、テストは架空の文字列のみ。追加権限なし。生成AI利用は課金が有効でないプロジェクトを利用者が選択する必要がある。

参考: https://aistudio.google.com/docs/api-key
Alpha 06 (Code 22) の署名成果物は [Actions](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions) の成功後に取得する。CIおよび実通信は未確認。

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

### Alpha 05 / 独自待機アイコン

![独自アイコン一覧と表示の設計](docs/images/idle-icons.svg)

Always-On で Classic（実機成功済みの元画像）、Orbit、Pulse、Spark の4種類を選択できる。アプリ内のプレビューと実際の `miui.focus.pics` へ渡す画像は同一の Android drawable を参照する。新作3種類は背景透過の24dpベクター、白色の幾何学的デザイン。OSの縮小・配色・配置は制御できない。選択は既存 DataStore に保存し、古い設定や未知の値では Classic に戻る。実行中の変更は不可。同じセッションの復帰でも選んだ画像を保持する。Standard の画像・通知内容、通知ID、競合判定、復帰制御・期限処理、通知権限を変更しない。オーバーレイや新規権限は追加しない。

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
7. Alpha 05 の署名版を上書きし、Always-On の4種の画像をそれぞれ手動開始で検証。Classic と Standard の表示、再起動後の選択保持、復帰後の画像の一致も確認する。

[実機検証票](docs/DEVICE_ACCEPTANCE.md) · [技術参照](docs/REFERENCES.md)

## 06 / 開発・署名の維持

Kotlin / Jetpack Compose / JDK 17 / Android SDK 35 / Gradle 8.11.1 / AGP 8.9.2。CI は凍結ファイルの検証、JVMテスト、Debug/Release Lint、両APKのビルド、継続署名と証明書照合を実行する。新しい DisplayRun の単体テストで、期限、復帰上限、権限喪失、通知消去、既存モードの動作を確認する。

```sh
bash scripts/verify-frozen-core.sh
bash scripts/verify-liquiddroid.sh
bash scripts/verify-ios-assets.sh
$HOME/.local/gradle-8.11.1/bin/gradle :core:island:test :app:testDebugUnitTest :app:lintDebug :app:lintRelease :app:assembleDebug :app:assembleRelease
```

パッケージ名は `jp.keiphoto.hyperisland`、Version Code 22。固定署名は GitHub Actions Secrets の `HYPER_SIGNING_KEYSTORE` / `HYPER_SIGNING_PASSWORD` と変数 `HYPER_SIGNING_CERT_SHA256` を使用する。既存の署名を保持し、署名一致を確認した成果物だけを配布用とする。初回設定スクリプトは復旧用であり、通常の更新では実行しない。鍵とパスワードを公開しない。

過去の認証エラーと復旧は実機検証票およびGit履歴を参照。新しいコードが動作しない場合は Alpha 03 を基準に修正し、安易に競合判定を変更しない。Alpha 04〜07のCIは合格。Alpha 07の利用者画像でアプリ起動と表示要求を確認。完全な実機受入は未確認。Alpha 08の修正版CIは合格。Alpha 09の署名CIとUIテスト9件は合格、利用者画像で画面表示確認。Alpha 10の署名CIは合格、UIテストはKVM準備で停止。M2 Alpha 01/02の署名CIは合格。Alpha 02のUIは17/18合格、実機受入は未確認。M3 Alpha 01の署名CI・UI検証は合格。M3 Alpha 02の署名CI・UI検証は合格、実通信・実機受入は未確認。M3 Alpha 03のCI・実機受入は未確認。main への統合は検証後に判断する。
