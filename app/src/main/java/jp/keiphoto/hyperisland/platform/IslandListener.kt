package jp.keiphoto.hyperisland.platform

import android.app.Notification
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.content.ContextCompat
import jp.keiphoto.hyperisland.core.*
import jp.keiphoto.hyperisland.island.FocusNotificationEngine
import jp.keiphoto.hyperisland.island.ProbeRuntime

/** Observe only metadata / playback state. Never alter other apps' notifications. */
class IslandListener : NotificationListenerService() {
    private val main = Handler(Looper.getMainLooper())
    private val guard = NativeConflictGuard()
    private val mediaPolicy = MediaReservationPolicy()
    private var connected = false
    private var registered = false
    private var sessionsRegistered = false
    private var audioRegistered = false
    private val controllers = mutableMapOf<MediaSession.Token, MediaController>()
    private val manager get() = requireNotNull(getSystemService(MediaSessionManager::class.java))
    private val audio get() = requireNotNull(getSystemService(AudioManager::class.java))
    private val component get() = ComponentName(this, IslandListener::class.java)
    private val settleCheck = Runnable { if (connected) ProbeRuntime.signal(this) }
    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) { if (connected) ProbeRuntime.signal(this@IslandListener) }
        override fun onSessionDestroyed() {
            if (connected) {
                runCatching { updateControllers(manager.getActiveSessions(component)) }
                ProbeRuntime.signal(this@IslandListener)
            }
        }
    }
    private val sessionsChanged = MediaSessionManager.OnActiveSessionsChangedListener { current ->
        if (connected) {
            runCatching { updateControllers(current.orEmpty()) }
            ProbeRuntime.signal(this)
        }
    }
    private val playbackCallback = object : AudioManager.AudioPlaybackCallback() {
        override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) {
            if (connected) ProbeRuntime.signal(this@IslandListener)
        }
    }
    private val powerEvents = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action in setOf(Intent.ACTION_SCREEN_OFF, Intent.ACTION_POWER_CONNECTED, Intent.ACTION_POWER_DISCONNECTED)) {
                guard.reset()
                mediaPolicy.reset()
                ProbeRuntime.stopForSystemEvent(this@IslandListener, intent.action.orEmpty())
            } else ProbeRuntime.signal(this@IslandListener)
        }
    }
    override fun onListenerConnected() {
        super.onListenerConnected()
        connected = true
        guard.reset()
        mediaPolicy.reset()
        if (!registered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_POWER_CONNECTED); addAction(Intent.ACTION_POWER_DISCONNECTED)
                addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            }
            ContextCompat.registerReceiver(this, powerEvents, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            registered = true
        }
        if (!sessionsRegistered) {
            sessionsRegistered = runCatching { manager.addOnActiveSessionsChangedListener(sessionsChanged, component, main); true }.getOrDefault(false)
        }
        if (!audioRegistered) {
            audioRegistered = runCatching { audio.registerAudioPlaybackCallback(playbackCallback, main); true }.getOrDefault(false)
        }
        runCatching { updateControllers(manager.getActiveSessions(component)) }
        ProbeRuntime.connect(this)
    }
    override fun onListenerDisconnected() {
        disconnectObservers()
        ProbeRuntime.disconnect(this)
        super.onListenerDisconnected()
    }
    override fun onDestroy() {
        disconnectObservers()
        ProbeRuntime.disconnect(this)
        super.onDestroy()
    }
    private fun disconnectObservers() {
        connected = false
        guard.reset()
        mediaPolicy.reset()
        main.removeCallbacks(settleCheck)
        if (registered) { runCatching { unregisterReceiver(powerEvents) }; registered = false }
        if (sessionsRegistered) { runCatching { manager.removeOnActiveSessionsChangedListener(sessionsChanged) }; sessionsRegistered = false }
        if (audioRegistered) { runCatching { audio.unregisterAudioPlaybackCallback(playbackCallback) }; audioRegistered = false }
        controllers.values.forEach { runCatching { it.unregisterCallback(callback) } }
        controllers.clear()
    }
    private fun updateControllers(current: List<MediaController>) {
        val tokens = current.map { it.sessionToken }.toSet()
        controllers.keys.filter { it !in tokens }.forEach { token ->
            controllers.remove(token)?.let { runCatching { it.unregisterCallback(callback) } }
        }
        current.forEach { controller ->
            if (controller.sessionToken !in controllers) {
                controller.registerCallback(callback, main)
                controllers[controller.sessionToken] = controller
            }
        }
    }
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (connected && sbn.packageName != packageName) ProbeRuntime.signal(this)
    }
    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (!connected) return
        if (sbn.packageName == packageName && sbn.id == FocusNotificationEngine.ID) ProbeRuntime.ownRemoved(this)
        else if (sbn.packageName != packageName) ProbeRuntime.signal(this)
    }
    private fun rawObservation(nowMs: Long): ConflictReport = runCatching {
        if (!connected) return@runCatching ConflictReport.unknown()
        if (audio.mode != AudioManager.MODE_NORMAL) return@runCatching ConflictReport.reserved(ConflictReason.CALL_OR_AUDIO_MODE)
        if (audio.isMusicActive) return@runCatching mediaPolicy.evaluate(true, false, emptyList(), nowMs)
        val notifications = activeNotifications ?: return@runCatching ConflictReport.unknown()
        var mediaNotification = false
        for (sbn in notifications) {
            if (sbn.packageName == packageName) continue
            val n = sbn.notification
            val e = n.extras
            if (e?.containsKey("miui.focus.param") == true || e?.containsKey("miui.focus.param.custom") == true || e?.containsKey("miui.focus.rv") == true)
                return@runCatching ConflictReport.reserved(ConflictReason.NATIVE_FOCUS)
            if (n.category in setOf(Notification.CATEGORY_CALL, Notification.CATEGORY_ALARM, Notification.CATEGORY_NAVIGATION))
                return@runCatching ConflictReport.reserved(ConflictReason.SYSTEM_EVENT)
            if (sbn.isOngoing && sbn.packageName in setOf("com.android.deskclock", "com.miui.clock", "com.android.phone", "com.miui.screenrecorder", "com.android.screenrecorder"))
                return@runCatching ConflictReport.reserved(ConflictReason.SYSTEM_EVENT)
            if (n.category == Notification.CATEGORY_TRANSPORT || e?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true ||
                e?.getString(Notification.EXTRA_TEMPLATE)?.contains("MediaStyle", ignoreCase = true) == true) mediaNotification = true
        }
        val sessions = manager.getActiveSessions(component)
        updateControllers(sessions)
        val evidence = sessions.filter { it.packageName != packageName }.map {
            when (it.playbackState?.state) {
                PlaybackState.STATE_NONE -> MediaEvidence.NO_SIGNAL
                PlaybackState.STATE_PAUSED, PlaybackState.STATE_STOPPED -> MediaEvidence.INACTIVE
                PlaybackState.STATE_PLAYING, PlaybackState.STATE_BUFFERING, PlaybackState.STATE_CONNECTING,
                PlaybackState.STATE_FAST_FORWARDING, PlaybackState.STATE_REWINDING,
                PlaybackState.STATE_SKIPPING_TO_PREVIOUS, PlaybackState.STATE_SKIPPING_TO_NEXT,
                PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM -> MediaEvidence.ACTIVE
                else -> MediaEvidence.UNKNOWN
            }
        }
        mediaPolicy.evaluate(false, mediaNotification, evidence, nowMs)
    }.getOrElse { ConflictReport.unknown() }

    fun observe(): ConflictReport {
        val now = SystemClock.elapsedRealtime()
        val raw = rawObservation(now)
        if (raw.reason in setOf(ConflictReason.CALL_OR_AUDIO_MODE, ConflictReason.NATIVE_FOCUS,
                ConflictReason.SYSTEM_EVENT, ConflictReason.OBSERVATION_UNAVAILABLE)) mediaPolicy.reset()
        val report = guard.evaluate(raw, now)
        // Recheck retained-card grace and stable-clear intervals without requiring a new notification.
        if (report.reason == ConflictReason.MEDIA_NOTIFICATION || report.reason == ConflictReason.SETTLING) {
            if (!main.hasCallbacks(settleCheck)) main.postDelayed(settleCheck, 1000L)
        } else main.removeCallbacks(settleCheck)
        return report
    }
}
