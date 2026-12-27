# M0 実機検証票

## 端末条件

- 機種 / ROM 地域（CN・Global・JP 等） / OS ビルド：
- Android API / Focus protocol：
- アプリ通知 / 通知アクセス / Focus 許可：
- APK commit SHA / Actions run URL：

## 観測

| ID | 試験 | 合格条件 | 実測 / 判定 |
| --- | --- | --- | --- |
| M0-01 | 初回診断 | 対応可否と許可状態を実データで表示 | 未実施 |
| M0-02 | 許可拒否 | 送信なし・理由を表示 | 未実施 |
| M0-03 | 純正試験 | 手動送信後にパンチホール付近に純正島が表示 | 未実施 |
| M0-04 | タイムアウト | 60秒以内を目安に消失、勝手に再送しない | 未実施 |
| M0-05 | 音楽開始 | 競合を検知した場合、自分の試験通知のみ取り下げ | 未実施 |
| M0-06 | 音楽再生中に開始 | 競合候補がある限り送信を拒否 | 未実施 |
| M0-07 | 画面消灯 / ロック | 自分の通知を停止、ロック画面への表示なしを確認 | 未実施 |
| M0-08 | 監視解除 / 通知設定OFF | 試験停止・再送なし | 未実施 |
| M0-09 | 手動消去 / 停止 | 自分の通知だけ消去 | 未実施 |
| M0-10 | 回転・再起動 | 異常終了しない、保存した目視結果を復元。自動投稿はしない | 未実施 |
| M0-11 | 電源接続変化 | 試験停止・純正充電演出優先 | 未実施 |
| M0-12 | 非対応端末 | 権限・互換性に応じ送信を停止 | 未実施 |

M0-03 の実機目視成功と拒否・停止テストが M1 着手のゲート。M1 では企画書の競合各10回・24時間待機試験・電力比較を追加する。

## 診断の範囲

OS が描く島の画面状態は取得していない。通知のカテゴリ/Focus拡張/一部の既知システムパッケージの進行中通知/AudioManager/MediaSession の観測から競合を推定する。通知の存在だけで音楽再生とは判定しない。画面録画、認証、テザリング等の全機種完全検知を保証しないため、M1 の実機検証で対象を拡張する。許可状態が不明なときは表示しない。

## M1 Alpha 01 regression and update acceptance

2026-12-27: restored M0 TEST observed on home screen. M1 checks are pending.

| Test | Acceptance |
|---|---|
| M1-01 | Standard matches v0.0.1 on home screen |
| M1-02 | Always-On submits finite 600s request; record actual OS display time |
| M1-03 | Initial conflict and cancellation behavior unchanged |
| M1-04 | Mode preference persists, no automatic repost |
| M1-05 | Fixed certificate matches across two signed builds |
| M1-06 | In-place update succeeds; notification access and saved settings checked |
| M1-07 | No automatic bypass of restricted settings |

## M1 Alpha 02 / update diagnostics

Alpha 01 CI passed (run 52058749741); persistent signing was not configured and the signed-update artifact was not produced. Alpha 02 acceptance pending.

| Test | Acceptance |
|---|---|
| M1-08 | Version and public certificate SHA-256 agree with apksigner output |
| M1-09 | Existing notification access grant is distinguished from live listener connection |
| M1-10 | No signed artifact unless pinned certificate verification succeeds |
| M1-11 | Signing setup never silently overwrites an existing remote key |

## Alpha 02 CI and signing follow-up

- Run 52060200767 (fa7625a): initial frozen-core hashes, JVM tests, both lint variants and APK builds passed. Persistent signing was not configured in that run. No signed-update artifact was published.
- Owner subsequently reported completing signing setup. A new push rechecks signing without changing application features or version.
- Signed publication additionally checks exactly one signer, certificate pin, zip alignment and package identity, and includes public APK integrity metadata. This is not an in-place installation test.

- Run 52061165109 (fac8378): all application build checks passed; signed artifact skipped because signing was not configured. User's 2026-12-27 14:19 JST terminal screenshot shows HTTP 403 Resource not accessible by integration during Actions secret listing with the default Codespaces GITHUB_TOKEN. No key generation was reached in that invocation. Owner-authorized CLI web login and explicit per-command environment exclusion are documented. Signed APK and permission retention remain unverified.

- Run 52062411781 (37f82fa) completed at 14:26 JST: frozen core and application checks passed; signed artifact skipped. A later screenshot at 14:43 JST showed successful owner CLI browser authentication, not completed signing setup. CI now fails explicitly when required signing configuration is missing on develop/m0 push or workflow_dispatch, and reports names only. Setup verifies registered names and public pin. Signed build, in-place installation and permission retention remain pending. No changes to Android source or version.

## First persistent-signature build — 2026-12-27 14:50 JST

[Run 52064703360](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52064703360), a36b515: all frozen core, JVM, debug/release lint and build, persistent signing, single signer, certificate pin, APK alignment and package checks passed. The signed-update artifact 17957727193 is available (7,096,465 bytes). Package jp.keiphoto.hyperisland, versionCode 6, versionName 0.1.0-m1-alpha02. No private signing values are recorded here.

Alpha 03 increments the versionCode to 7 and updates the version label only; no feature or permission changes. It is intended for the in-place update test, not a new feature release. Its build and actual installation have not yet been verified.

| Test | Result / next step |
|---|---|
| Persistent signing and registered certificate match | Alpha 02 CI passed |
| Signed artifact present | Alpha 02 verified |
| Alpha 02 vs Alpha 03 public certificate SHA-256 | Compare the two certificate reports; pending |
| In-place update 6 to 7 | Pending device test |
| Retained mode, notification access and restricted settings | Pending device test |
| Standard and Always-On actual native duration | Pending device test |

## Alpha 03 device acceptance and Alpha 04 plan — 2026-12-27

- [Alpha 03 CI](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52065343186), 30eee65, completed successfully at 14:56 JST. Frozen core, unit tests, debug/release lint and builds, configured certificate pin and signed artifact publication passed. Version code 7, artifact 17958182680.
- User explicitly confirmed all five device checks: in-place update without uninstalling, no restricted-setting reauthorization, notification access retained, Standard native display, Always-On native display. These are user-observed results, not automated device instrumentation. Exact displayed duration was not reported. Separate certificate report files were not directly compared.
- Alpha 04 (code 8) adds finite idle duration choices and optional restore after the original NATIVE_RESERVED decision. The three frozen files and the ProbeRuntime decision evaluator remain unchanged. Recovery is opt-in, max three, same deadline. User stop, lock/screen off, power transitions, permission loss, unknown state, notification removal and expiry terminate. No auto start after process death or reboot.

| ID | Alpha 04 device acceptance (pending) |
|---|---|
| M1-12 | Code 7 to 8 in-place update with settings and access retained |
| M1-13 | Standard and default Always-On regression |
| M1-14 | 10/30/60-minute requests and actual displayed durations recorded separately |
| M1-15 | Restore ON: yield to detected native reservation, then restore only after READY and fresh permission |
| M1-16 | Restore OFF: end on conflict as before |
| M1-17 | At most three restores; original deadline not extended |
| M1-18 | Manual stop, dismissal, power event, lock, denied/unknown permission prevent restoration |
| M1-19 | Setting persistence and no auto start on app/process restart |

CI and physical-device verification for Alpha 04 are pending.

## Alpha 04 CI and Alpha 05 icon experiment

- [Run 52067787080](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52067787080) (aa0f3c0), completed 15:20 JST on 2026-12-27: all frozen-core, unit, lint, APK, signature pin and signed artifact checks passed. Version code 8, artifact 17959048312. Device timing and recovery remain pending.
- Alpha 05 (code 9) adds three original 24dp vector icons and the unchanged Classic resource for Always-On only. Preview and native picture use the same drawable. The selected icon is saved and captured in the session options. Standard always uses the previous Classic resource. The runtime, decision evaluator, listener, permission reader, arbitration, recovery transitions, notification identifiers and JSON payload are unchanged. Five added tests cover fallback, round-trip, Standard isolation and restoration retaining the selected icon.
- Device checks pending: Alpha 05 in-place update, each of four icons actually rendered by HyperOS, Classic/Standard regression, saved selection, restored image, all Alpha 04 duration/recovery tests. No permanent display or new permission in this release.

## Alpha 06 — LiquidDroid portable integration

- Alpha 05 signed CI 52070295107 was still in progress at the time of this entry. Do not treat this as device verification.
- Version code 10. Imported upstream RuneBackdrop.kt and GlassSampleTest.kt at bea01534535a51bc8d9e0f2c680c5a12ee4fa8cb, Apache-2.0. Added a real sampled sibling backdrop and an opt-out appearance preference. No new Android permissions or changes to native notification code, runtime, arbitration, signing identity or OS rendering. CI now runs app:testDebugUnitTest, including the upstream geometry tests.
- Pending: fixed-signature build; in-place update; verify moving underlying content is actually refracted and text stays readable; light/dark; toggle off and persistence; short landscape layout, large text, last scroll item and Snackbar visibility; Android 12 blur and older opaque fallback; start/stop unchanged, Standard and Always-On regression. Physical frame timing and GPU compatibility are unmeasured. The full LiquidDroid Rust/Rune control set is not included.

## Alpha 07 / UI expansion

Alpha 05 run 52070295107 and Alpha 06 run 52071231239 passed all CI stages, including fixed signing; Alpha 06 includes upstream GlassSampleTest. Device rendering not measured. Alpha 07 code 11 uses independent scene and scroll sources, native Compose choice controls with 180ms animation and a 220ms request preview, compact/large-font layout fallback, and a pinned source/license check. Pending: build, in-place update, light/dark, glass toggle, scrolling, orientation, large text, GPU performance, native display and recovery regression. No native notification, arbitration, permission or runtime changes.

## Alpha 07 / Alpha 08 minimal iOS-inspired presentation

- Alpha 07 [run 52072290894](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52072290894) succeeded, signed artifact 17961311880. User screenshot shows the running Alpha 07-style activity, API 36, protocol 3, Focus permission granted, and a 3573-second remaining request. This is not proof of actual native island visibility or measured shader performance. User feedback: technical details overwhelm the main screen.
- Alpha 08 (code 12) rebuilds presentation into Home and Settings tabs, separate notification diagnostics and licenses. App-owned original assets and native notification implementation preserved. Apple HIG system palette and grouped information hierarchy; actual Glasmio typography and color token code (adapted for host Compose), original Inter variable font and converted Lucide SVG vectors with notices. No proprietary Apple assets. Real upstream LiquidDroid retained for floating navigation only; grouped content is opaque. No SDK, ABI, appId, signing, native logic or preference changes.
- Pending: build and signature, updatable install, light/dark and fonts including Japanese fallback, all settings and permission links, Home start/stop, native display and restore regression, scrolling and compact layout, Android back, accessibility, tab glass and OFF fallback. No permanent display or full Glasmio / LiquidDroid native bundles.

## Alpha 08 compilation repair

Initial [CI run 52074549863](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52074549863), commit aded947, failed in compileDebugKotlin and compileReleaseKotlin. Frozen M0 and pinned LiquidDroid / design asset checks succeeded. Material3 and the application core expose two DisplayMode types; simultaneous wildcard imports caused ambiguous references and cascading unresolved STANDARD, ALWAYS_ON, entries and composable inference errors. The repair replaces wildcard core imports with explicit types in MainActivity.kt and IosPages.kt. No changes to runtime, decisions, permission logic, signing, font assets, visual design, or version code (12). This version was not published by the failed run. The repaired CI and physical device acceptance remain pending.

## Alpha 08 repaired build and Alpha 09 control redesign

- [Alpha 08 repair CI 52075012693](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52075012693), c66752d: all frozen-core and pinned design checks, JVM tests, Debug/Release lint/builds and persistent-signature publication passed. Signed artifact 17961818806, code 12. Device acceptance not reported.
- Alpha 09 (code 13): nested settings, circular back with real portable glass, measured header inset, saved scroll positions, 250 ms slide and fade transitions, custom pressable capsule and 63×28 / 37×24 switch with drag and accessibility semantics. Three geometry tests added. Home duration shortcut now opens duration settings directly. Animation bounds clamped. Native runtime, decision and permission implementation and signing are unchanged.
- Pending CI and device checks: in-place update, all pages and back destinations, system back, large fonts and landscape, scrolling to first and last rows, switch tap/drag and disabled states, RTL, repeated navigation, light/dark, glass OFF and persistence, actual GPU frame time, Standard/Always-On and restore regression. Screenshot references were user-provided; only original diagrams are committed. Visual fidelity and touch behavior are not verified by JVM tests.

## Alpha 09 instrumentation expansion

Added nine Compose instrumentation tests: six isolated component checks (toggle tap/drag/disabled, start/back, disabled start, duration radio selection) and three activity checks (home mode/duration navigation and DataStore, appearance persistence after recreation, diagnostics/about access). Added stable test tags and test-only dependencies, versionCode unchanged (13). Separate read-only CI on stock Android API 35 uses a pinned Android Emulator Runner revision; reports are uploaded even on failure. No signing secrets, notification access or simulated Xiaomi permissions. The stock emulator cannot validate actual HyperOS Focus rendering, arbitration under real media, or device GPU fidelity. Instrumentation compilation and execution pending.

## Alpha 10 typography and alignment

Alpha 09 (e8e2193): signed build [52077836189](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52077836189) passed, artifact 17963810800. Actual stock Android 35 emulator run [52077836486](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52077836486) ran and passed all nine instrumentation tests. Four user-provided screenshots show the Home, Settings and both mode choices on the device, and show incorrect trailing alignment and red Ready text. They do not confirm native island rendering or full device acceptance. Screenshots remain private to the conversation.

Alpha 10 (code 14) adds a fixed trailing accessory slot, fully allocated right-aligned values, adaptive stacked labels, icon-aligned separators, explicit semantic foreground colors and type weights, status glyphs, eight licensed Lucide icons and a sliding tab selection. Error container is distinct from surface; normal text uses onSurface explicitly. New tests verify 7/5 setting accessory/value edges, stable mode selection alignment and large text. Pending: 12 instrumentation test results, signed build, update install, actual visual comparison and native Focus regression. Native runtime, conflict logic, permissions, Focus assets, existing settings and signature are unchanged.

## M2 Alpha 01 / Live Label

Alpha 10 signed build succeeded (52079850688, artifact 17964022941). UI workflow 52079850591 failed before tests at KVM setup. M2 extends saved idle options with an optional normalized label and notification text fields only; no change to ProbeRuntime, original arbitration, or DisplayRun lifecycle. Manual start only, blank defaults to legacy title, Standard ignores label. Added 7 JVM and 5 instrumentation tests. KVM setup now waits for udev and attempts software CPU emulation if unavailable. Pending CI, in-place update, real native label rendering, empty-label regression, restoration, and UI tests.

## M2 Alpha 02 / Live Profiles

- Alpha 01 signed build 52083045114 and emulator run 52083045130 were in progress at the time of this entry; frozen source checks and emulator acceleration setup succeeded. No result or artifact claimed.
- Code 16 adds three local profile slots with explicit save/apply and confirmed overwrite/delete. A versioned codec validates label, enums and restore flag. Each apply is a single DataStore edit, only in Always-On; no automatic post or change to session lifecycle, notification payload, signing or permissions. Existing mode, label, duration, icon and restore keys are reused. UI is editable only while stopped and not saving/refreshing.
- Four JVM tests and one Android storage test added. The alignment test count is adjusted for the extra Settings row. UI workflow cancellation of in-progress jobs disabled. Pending: signed build, emulator tests, real-device update; save two distinct profiles, switch between them, verify all four settings and restart persistence, confirm overwrite/delete and no notification on apply; manually start and verify native rendering and conflict behavior. Device rendering is not inferred from app preview.

## M3 Alpha 01 / Hyper Intelligence

M2 Alpha 02 [signed build 52083520656](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52083520656) passed; artifact 17966210322. [UI run 52083520675](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52083520675) ran 18 tests, 17 passed. SettingsNavigationUiTest.homeModeAndDurationShortcutsSaveAndReturnToHome failed a Selected=true assertion. Retained assertions and added explicit semantics waits; asynchronous propagation is a hypothesis pending rerun.

Code 17 introduces the independent Intelligence tab, original responsive orb, bounded typed command parsing, explicit review/execution, Android RecognizerIntent with consent, Japanese recognition, offline preference (not guaranteed), and text fallback. Clears stale draft and pending command before a voice request and on oversized text. No stored transcripts, new permissions, background microphone, external LLM or generative model. Start/stop and settings delegate to unchanged ProbeRuntime and ProbeStore. Seven JVM and four instrumentation cases added. Pending CI, update install, real speech recognition, cancellation, review gates, settings, navigation and HyperOS native display. Do not infer rendering from an accepted request.

## M3 Alpha 02 / Free generative AI

Alpha 01 signed build [52085436837](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52085436837) and emulator workflow [52085436885](https://github.com/keiphotojapan-gif/HyperIslandPlus/actions/runs/52085436885) both succeeded. Signed artifact 17966024019. Code 18 adds OpenRouter free-only HTTPS chat, session-memory key, explicit consent, bounded history, zero price caps, provider data_collection deny, no paid fallback or tools. The only manifest addition is INTERNET. Existing native conflict, runtime, notification, permissions and signing source remains unchanged. Model proposals are validated and copied into the existing local confirmation UI; no direct execution. Six JVM, five protocol instrumentation and two fake-transport UI tests added. Pending CI, signed APK, live API test with user-owned key, free-provider availability, consent and error paths, context, screen exit and device acceptance. No real credentials or requests used in CI.

## M3 Alpha 03
Alpha 02 signed build 52086450360 and UI verification 52086450490 succeeded; artifact 17966718844. Live API remains untested. Code 19 adds foreground speech recognition, explicit mic consent, 25-second timeout, optional local Japanese TTS, original edge/orb state animation, fixed bottom composer with IME padding. No automatic transcript submission. Pending CI, microphone permission and denial, service availability, lifecycle cancellation, local TTS, actual API, native island regression. Key remains memory only. Existing fake-transport UI tests adapt to fixed composer tags.

## M3 Alpha 04
Alpha 03 signed build and UI verification passed. Code 20: Gemini fixed-model transport, encrypted user key vault, translucent foreground popup and explicit in-panel confirmation. Billing disabled project required; API does not enforce account tier. Pending CI, device layout, key restore/delete, microphone/TTS, actual Gemini request and native Focus regression.

## M3 Alpha 05 / 06
Alpha 05 signed build 52105566613 and UI run 52105566583 succeeded; artifact 17974158906. Alpha 06 uses a Gemini-specific syntax validator for AQ. and AIza, explicit clipboard paste, AES-GCM-encrypted credential plus opt-in consent, restore on subsequent sessions, and disconnect. Existing encrypted raw keys migrate with consent=false. Fake-key tests cover accepted and rejected formats, persisted consent and revocation; no real key is used. Pending CI, physical restore, live Gemini API, HyperOS notification tap. Billing-disabled project required. No conflict policy changes.
