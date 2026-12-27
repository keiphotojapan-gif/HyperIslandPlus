package jp.keiphoto.hyperisland.island

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import jp.keiphoto.hyperisland.core.*
import jp.keiphoto.hyperisland.platform.CapabilityReader
import jp.keiphoto.hyperisland.platform.IslandListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** M1 session lifecycle, using the unchanged M0 decision and listener. */
object ProbeRuntime {
    data class Snapshot(
        val capability: CapabilityProfile? = null,
        val connected: Boolean = false,
        val conflict: Conflict = Conflict.UNKNOWN,
        val screenAvailable: Boolean = false,
        val decision: Decision? = null,
        val running: Boolean = false,
        val mode: DisplayMode = DisplayMode.STANDARD,
        val sessionDurationSeconds: Int = ProbePolicy.DURATION_SECONDS,
        val waitingForRestore: Boolean = false,
        val restoreCount: Int = 0,
        val secondsRemaining: Int = 0,
        val status: String = "未実行",
        val refreshPending: Boolean = false,
        val canRecordResult: Boolean = false
    )
    private val mutable = MutableStateFlow(Snapshot())
    val state = mutable.asStateFlow()
    private val main = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var listener: IslandListener? = null
    private var run: DisplayRun? = null
    private var starting = false
    private var appContext: Context? = null
    private var refreshGeneration = 0
    private var lastProbePermissionCheck = 0L
    private val ticker = object : Runnable {
        override fun run() {
            val ctx = appContext ?: return
            val current = run ?: return
            evaluate(ctx)
            advance(ctx, false)
            if (run !== current) return
            if (current.phase == RunPhase.POSTED && !ownPresent(ctx)) {
                finish(ctx, "通知が消去されたため終了")
                return
            }
            val s = mutable.value
            val recoveryReady = current.phase == RunPhase.YIELDED && s.decision == Decision.READY
            if (!s.refreshPending && (recoveryReady || SystemClock.elapsedRealtime() - lastProbePermissionCheck >= 5000L)) refresh(ctx)
            if (run === current) main.postDelayed(this, 1000L)
        }
    }
    fun initialize(context: Context) {
        appContext = context.applicationContext
        FocusNotificationEngine(context.applicationContext).createChannel()
    }
    fun connect(service: IslandListener) {
        initialize(service)
        if (listener !== service) {
            if (run != null || starting) finish(service, "監視サービスが変化したため停止")
            else runCatching { FocusNotificationEngine(service).cancel() }
        }
        listener = service
        evaluate(service)
        refresh(service)
    }
    fun disconnect(service: IslandListener) {
        if (listener !== service) return
        listener = null
        if (run != null || starting || mutable.value.refreshPending) finish(service, "通知監視との接続が切断されたため停止")
        evaluate(service)
    }
    fun signal(service: IslandListener) {
        if (listener !== service) return
        evaluate(service)
        advance(service, false)
        if (run?.phase == RunPhase.YIELDED && mutable.value.decision == Decision.READY && !mutable.value.refreshPending) refresh(service)
    }
    fun stopForSystemEvent(service: IslandListener, action: String) {
        if (listener !== service) return
        if (run != null || starting) finish(service, if (action == android.content.Intent.ACTION_SCREEN_OFF) "画面消灯により停止" else "電源接続状態の変化により停止")
        evaluate(service)
    }
    fun ownRemoved(service: IslandListener) {
        if (listener !== service || run?.phase != RunPhase.POSTED) return
        if (ownPresent(service)) return
        finish(service, "通知の消去またはOSのタイムアウトにより終了")
    }
    fun refresh(context: Context) {
        initialize(context)
        if (mutable.value.refreshPending) return
        val ctx = context.applicationContext
        val generation = ++refreshGeneration
        mutable.value = mutable.value.copy(refreshPending = true)
        scope.launch {
            val cap = withContext(Dispatchers.IO) { runCatching { CapabilityReader.read(ctx) }.getOrNull() }
            if (generation != refreshGeneration) return@launch
            lastProbePermissionCheck = SystemClock.elapsedRealtime()
            mutable.value = mutable.value.copy(capability = cap, refreshPending = false)
            evaluate(ctx)
            advance(ctx, true)
        }
    }
    fun start(context: Context, options: DisplayOptions) {
        if (run != null || starting || mutable.value.refreshPending) return
        initialize(context)
        val ctx = context.applicationContext
        val generation = ++refreshGeneration
        starting = true
        mutable.value = mutable.value.copy(refreshPending = true, status = "送信前に権限を再確認中", canRecordResult = false, restoreCount = 0)
        scope.launch {
            val cap = withContext(Dispatchers.IO) { runCatching { CapabilityReader.read(ctx) }.getOrNull() }
            if (generation != refreshGeneration) return@launch
            starting = false
            mutable.value = mutable.value.copy(capability = cap, refreshPending = false)
            evaluate(ctx)
            val decision = mutable.value.decision
            if (decision != Decision.READY) {
                mutable.value = mutable.value.copy(status = "送信しません：${decision?.label() ?: "権限確認不可"}")
                return@launch
            }
            try {
                FocusNotificationEngine(ctx).post(options)
                val now = SystemClock.elapsedRealtime()
                run = DisplayRun(options, now)
                lastProbePermissionCheck = now
                mutable.value = mutable.value.copy(running = true, mode = options.mode, sessionDurationSeconds = options.durationSeconds,
                    waitingForRestore = false, restoreCount = 0, secondsRemaining = options.durationSeconds,
                    status = "OSへ通知を送信済み。アイランドを目視確認してください。", canRecordResult = true)
                main.removeCallbacks(ticker)
                main.postDelayed(ticker, 1000L)
            } catch (_: Exception) {
                finish(ctx, "通知送信失敗。権限・端末設定を確認してください。")
            }
        }
    }
    fun stop(context: Context) {
        finish(context, "ユーザーが停止")
        refresh(context)
    }
    private fun ownPresent(context: Context): Boolean = runCatching { FocusNotificationEngine(context).hasOwnNotification() }.getOrDefault(false)
    private fun advance(context: Context, freshPermission: Boolean) {
        val current = run ?: return
        val now = SystemClock.elapsedRealtime()
        val decision = mutable.value.decision
        // Do not treat an already dismissed notification as a resumable native conflict.
        if (current.phase == RunPhase.POSTED && current.options.autoResume &&
            decision == Decision.NATIVE_RESERVED && !ownPresent(context)) {
            finish(context, "通知が消去されたため終了")
            return
        }
        val step = current.evaluate(decision, now, freshPermission)
        when (step.action) {
            RunAction.STOP -> {
                val reason = when (step.end) {
                    RunEnd.TIMEOUT -> "表示試験の期限終了"
                    RunEnd.CONFLICT, RunEnd.UNAVAILABLE -> "純正優先で停止：${decision?.label() ?: "権限確認不可"}"
                    RunEnd.RESTORE_LIMIT -> "復帰回数の上限に到達しました"
                    RunEnd.REMOVED -> "通知が消去されたため終了"
                    null -> "表示を停止"
                }
                finish(context, reason)
                return
            }
            RunAction.YIELD -> {
                if (runCatching { FocusNotificationEngine(context).cancel() }.isFailure) {
                    finish(context, "通知の取り下げに失敗したため復帰を中止")
                    return
                }
                mutable.value = mutable.value.copy(status = "純正優先：競合終了まで待機")
            }
            RunAction.RESTORE -> {
                // Only a fresh permission read + original READY may reach here.
                val left = current.remainingSeconds(SystemClock.elapsedRealtime())
                if (left <= 0) { finish(context, "表示試験の期限終了"); return }
                try {
                    FocusNotificationEngine(context).post(current.options, left)
                    mutable.value = mutable.value.copy(status = "純正機能終了後に復帰通知を送信済み。描画は目視確認してください。", canRecordResult = true)
                } catch (_: Exception) {
                    finish(context, "復帰通知の送信失敗")
                    return
                }
            }
            RunAction.NONE -> Unit
        }
        if (run === current) mutable.value = mutable.value.copy(waitingForRestore = current.phase == RunPhase.YIELDED,
            restoreCount = current.restores, secondsRemaining = current.remainingSeconds(SystemClock.elapsedRealtime()))
    }
    private fun finish(context: Context, message: String) {
        run = null
        starting = false
        ++refreshGeneration
        main.removeCallbacks(ticker)
        runCatching { FocusNotificationEngine(context).cancel() }
        mutable.value = mutable.value.copy(running = false, waitingForRestore = false, refreshPending = false, secondsRemaining = 0, status = message)
    }
    private fun evaluate(context: Context) {
        val previous = mutable.value
        val observer = listener
        val conflict = observer?.observe() ?: Conflict.UNKNOWN
        val screen = runCatching { requireNotNull(context.getSystemService(PowerManager::class.java)).isInteractive && !requireNotNull(context.getSystemService(KeyguardManager::class.java)).isKeyguardLocked }.getOrDefault(false)
        val cap = previous.capability?.let {
            val nm = requireNotNull(context.getSystemService(NotificationManager::class.java))
            it.copy(notifications = nm.areNotificationsEnabled() && nm.getNotificationChannel(FocusNotificationEngine.CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE)
        }
        val decision = cap?.let { IslandCoordinator.decide(IslandInputs(it, observer != null, conflict, screen)) }
        mutable.value = previous.copy(capability = cap, connected = observer != null, conflict = conflict, screenAvailable = screen, decision = decision)
    }
}
fun Decision.label(): String = when (this) {
    Decision.READY -> "送信条件を満たしています"
    Decision.UNSUPPORTED -> "メーカーまたはFocusプロトコル非対応"
    Decision.FOCUS_DENIED -> "Focus通知が許可されていません"
    Decision.FOCUS_UNKNOWN -> "Focus通知の許可状態を取得できません"
    Decision.NOTIFICATIONS_OFF -> "通知または通知チャンネルが無効"
    Decision.OBSERVER_UNAVAILABLE -> "通知アクセス未接続"
    Decision.NATIVE_RESERVED -> "純正機能・競合候補の動作を検知"
    Decision.NATIVE_UNKNOWN -> "競合状態を取得できません"
    Decision.SCREEN_UNAVAILABLE -> "画面消灯またはロック中"
}
