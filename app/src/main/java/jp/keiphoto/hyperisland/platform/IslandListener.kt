package jp.keiphoto.hyperisland.platform

import android.app.Notification
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.content.ContextCompat
import jp.keiphoto.hyperisland.core.Conflict
import jp.keiphoto.hyperisland.island.FocusNotificationEngine
import jp.keiphoto.hyperisland.island.ProbeRuntime

/** Observe metadata only. Never mirror, dismiss, or modify another app's notification. */
class IslandListener : NotificationListenerService() {
    private val main = Handler(Looper.getMainLooper())
    private var registered = false
    private val powerEvents = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF || intent.action == Intent.ACTION_POWER_CONNECTED || intent.action == Intent.ACTION_POWER_DISCONNECTED) {
                ProbeRuntime.stopForSystemEvent(this@IslandListener, intent.action.orEmpty())
            } else ProbeRuntime.signal(this@IslandListener)
        }
    }
    override fun onListenerConnected() {
        super.onListenerConnected()
        if (!registered) {
            val filter = IntentFilter().apply { addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_USER_PRESENT); addAction(Intent.ACTION_POWER_CONNECTED); addAction(Intent.ACTION_POWER_DISCONNECTED) }
            ContextCompat.registerReceiver(this, powerEvents, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            registered = true
        }
        ProbeRuntime.connect(this)
    }
    override fun onListenerDisconnected() {
        ProbeRuntime.disconnect(this)
        unregisterPowerEvents()
        super.onListenerDisconnected()
    }
    override fun onDestroy() {
        ProbeRuntime.disconnect(this)
        unregisterPowerEvents()
        super.onDestroy()
    }
    private fun unregisterPowerEvents() { if (registered) { unregisterReceiver(powerEvents); registered = false } }
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != packageName) main.post { ProbeRuntime.signal(this) }
    }
    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        main.post {
            if (sbn.packageName == packageName && sbn.id == FocusNotificationEngine.ID) ProbeRuntime.ownRemoved(this)
            else if (sbn.packageName != packageName) ProbeRuntime.signal(this)
        }
    }
    fun observe(): Conflict = runCatching {
        val audio = requireNotNull(getSystemService(AudioManager::class.java))
        if (audio.mode != AudioManager.MODE_NORMAL) return@runCatching Conflict.RESERVED
        val notifications = activeNotifications ?: return@runCatching Conflict.UNKNOWN
        val nativeCandidate = notifications.any { sbn ->
            if (sbn.packageName == packageName) false else {
                val n = sbn.notification
                val focus = n.extras?.containsKey("miui.focus.param") == true || n.extras?.containsKey("miui.focus.param.custom") == true || n.extras?.containsKey("miui.focus.rv") == true
                val reservedCategory = n.category in setOf(Notification.CATEGORY_CALL, Notification.CATEGORY_ALARM, Notification.CATEGORY_NAVIGATION)
                val nativeOngoing = sbn.isOngoing && sbn.packageName in setOf("com.android.deskclock", "com.miui.clock", "com.android.phone", "com.miui.screenrecorder", "com.android.screenrecorder") && n.category != Notification.CATEGORY_TRANSPORT
                focus || reservedCategory || nativeOngoing
            }
        }
        if (nativeCandidate) return@runCatching Conflict.RESERVED
        val sessions = requireNotNull(getSystemService(MediaSessionManager::class.java)).getActiveSessions(ComponentName(this, IslandListener::class.java))
        val states = sessions.map { it.playbackState?.state }
        val active = setOf(PlaybackState.STATE_PLAYING, PlaybackState.STATE_BUFFERING, PlaybackState.STATE_CONNECTING, PlaybackState.STATE_FAST_FORWARDING, PlaybackState.STATE_REWINDING, PlaybackState.STATE_SKIPPING_TO_NEXT, PlaybackState.STATE_SKIPPING_TO_PREVIOUS, PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM)
        when {
            states.any { it in active } -> Conflict.RESERVED
            states.any { it == null || it == PlaybackState.STATE_ERROR } -> Conflict.UNKNOWN
            else -> Conflict.CLEAR
        }
    }.getOrDefault(Conflict.UNKNOWN)
}
