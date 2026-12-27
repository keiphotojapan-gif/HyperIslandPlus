# 参考仕様と実装方針

2026-12-27 の確認資料。

- Xiaomi 開発ガイド: https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2131 — ローカル通知、param_v2、画像Bundle、Focusプロトコル。
- Xiaomi FAQ: https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2146 — canShowFocus、権限申請、通知パラメータ上限、タイムアウト。
- Xiaomi 表示ガイド: https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2144 — 表示順位と既定の消失時間。永久表示や連続再投稿を前提にしない。
- HyperBridge v0.5.0 発表: https://github.com/D4vidDf/HyperBridge/discussions/194 — Native Live Updates と ROM 差異の参考。
- HyperBridge v0.5.0 変更履歴: https://github.com/D4vidDf/HyperBridge/compare/v0.4.2...v0.5.0 — バージョン指定の参考。
- HyperBridge 常時表示に関する議論: https://github.com/D4vidDf/HyperBridge/discussions/98 — 空の通知と既存表示との競合の考え方。
- HyperBridge 重複通知: https://github.com/D4vidDf/HyperBridge/issues/146 — 競合設計の参考。
- Android NotificationListenerService: https://developer.android.com/reference/android/service/notification/NotificationListenerService
- Android MediaSessionManager: https://developer.android.com/reference/android/media/session/MediaSessionManager

HyperBridge は Apache-2.0。本版は公開仕様と上記資料に基づく独自実装で、HyperBridge のコード・UI・アイコンは再利用していない。将来コードを採用する場合、対象コミット SHA とファイルを固定・記録し、Apache-2.0 のライセンス/著作権表示/必要な NOTICE/変更表示を維持する。Gradle 依存については各プロジェクトのライセンスに従う。

## Alpha 04 timing / recovery references

- Xiaomi guide https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2131 : islandTimeout in seconds (default 3600); native cancellation. Read 2026-12-27.
- Xiaomi FAQ https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2146 : notification timeout in minutes, islandTimeout in seconds. Neither guarantees permanent display.
- Alibaba Cloud EMAS integration guide https://help.aliyun.com/en/document_detail/3037956.html : updatable and reopen for requesting display again after cancelling the same notification ID. The optional recovery mode uses these documented parameters; local notification behavior requires device testing.

## Alpha 06 LiquidDroid

- https://github.com/NiladriHazra/LiquidDroid/tree/bea01534535a51bc8d9e0f2c680c5a12ee4fa8cb/library/portable — Apache-2.0 standalone Compose source, real recorded backdrop, runtime shader and fallback.
- https://github.com/NiladriHazra/LiquidDroid/blob/bea01534535a51bc8d9e0f2c680c5a12ee4fa8cb/docs/local-bundle.md — full bundle requirements (JDK 21, SDK 37.1, arm64), not adopted here.
- https://developer.android.com/reference/kotlin/androidx/compose/ui/draw/CacheDrawScope — obtainGraphicsLayer API added in Compose 1.7.0. Actual compatibility with the current project is gated by CI.

## M3 Alpha 01

- https://developer.android.com/reference/android/speech/RecognizerIntent — Android speech result activity, language, offline preference (may be ignored by implementation), missing handler fallback.
- https://developer.android.com/develop/ui/compose/testing/synchronization — external data loading and waitUntil synchronization, with original selection assertions retained.

## M3 Alpha 02

- https://openrouter.ai/openrouter/free — free model router.
- https://openrouter.ai/docs/api_reference/limits — free rate limits.
- https://openrouter.ai/docs/guides/routing/provider-selection — provider price caps and data policy routing.
- https://openrouter.ai/keys — user-managed credentials.

## M3 Alpha 03
- https://developer.android.com/reference/android/speech/SpeechRecognizer — recognition lifecycle, RMS callbacks, on-device availability.
- https://developer.android.com/reference/android/speech/tts/TextToSpeech — local voice selection and utterance callbacks.
