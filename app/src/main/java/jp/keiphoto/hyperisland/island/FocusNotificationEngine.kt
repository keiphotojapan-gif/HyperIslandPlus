package jp.keiphoto.hyperisland.island

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import android.graphics.drawable.Icon
import android.os.Bundle
import jp.keiphoto.hyperisland.MainActivity
import jp.keiphoto.hyperisland.IntelligencePopupActivity
import jp.keiphoto.hyperisland.R
import jp.keiphoto.hyperisland.core.DisplayMode
import jp.keiphoto.hyperisland.core.DisplayOptions
import jp.keiphoto.hyperisland.core.LiveLabel
import org.json.JSONObject

class FocusNotificationEngine(private val context: Context) {
    companion object { const val CHANNEL = "island_probe_v1"; const val ID = 12001; private const val PIC = "miui.focus.pic_probe" }
    private val manager get() = requireNotNull(context.getSystemService(NotificationManager::class.java))
    fun createChannel() {
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "純正アイランド技術検証", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "手動で開始した期限付きの純正アイランド確認"; setSound(null, null); enableVibration(false); setShowBadge(false); lockscreenVisibility = Notification.VISIBILITY_SECRET
        })
    }
    private fun obj(vararg pairs: Pair<String, Any>): JSONObject = JSONObject().apply { pairs.forEach { (key, value) -> put(key, value) } }
    fun payload(options: DisplayOptions, seconds: Int = options.durationSeconds): String {
        require(seconds in 1..options.durationSeconds)
        val mode = options.mode
        val picture = obj("type" to 1, "pic" to PIC)
        val left = obj("type" to 1, "picInfo" to picture, "textInfo" to obj("title" to LiveLabel.title(mode, options.label), "useHighLight" to false))
        val island = obj("islandProperty" to 1, "islandTimeout" to seconds, "bigIslandArea" to obj("imageTextInfoLeft" to left, "picInfo" to picture), "smallIslandArea" to obj("picInfo" to picture))
        // Xiaomi documented protocol 1 template usable on OS3; protocol capability is checked separately.
        return obj("param_v2" to obj("protocol" to 1, "business" to "hyper_island_plus_probe", "islandFirstFloat" to false, "enableFloat" to false, "updatable" to options.autoResume, "timeout" to ((seconds + 59) / 60), "filterWhenNoPermission" to true, "param_island" to island, "baseInfo" to obj("title" to "Hyper Island+", "content" to if (mode == DisplayMode.STANDARD) "純正表示テスト" else options.label.ifEmpty { "待機表示試験" }, "type" to 2)).apply { if (options.autoResume) put("reopen", "reopen") }).toString().also { require(it.toByteArray(Charsets.UTF_8).size <= 3072) }
    }
    // Only an explicit notification tap opens AI. Focus payload and conflict policy stay unchanged.
    internal fun openIntent(mode: DisplayMode): Intent = Intent(context,
        if (mode == DisplayMode.ALWAYS_ON) IntelligencePopupActivity::class.java else MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
    fun post(options: DisplayOptions, seconds: Int = options.durationSeconds) {
        require(seconds in 1..options.durationSeconds)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            throw SecurityException("Notification permission not granted")
        }
        check(manager.areNotificationsEnabled() && manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE)
        val extras = Bundle().apply {
            putString("miui.focus.param", payload(options, seconds))
            putBundle("miui.focus.pics", Bundle().apply { putParcelable(PIC, Icon.createWithResource(context, options.icon.drawableId())) })
        }
        val open = PendingIntent.getActivity(context, if (options.mode == DisplayMode.ALWAYS_ON) 1 else 0,
            openIntent(options.mode), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = Notification.Builder(context, CHANNEL).setSmallIcon(R.drawable.ic_island)
            .setContentTitle("Hyper Island+ · テスト").setContentText(options.label.ifEmpty { "純正表示を目視で確認してください" })
            .setContentIntent(open).setTimeoutAfter(seconds * 1000L).setVisibility(Notification.VISIBILITY_SECRET)
            .setOnlyAlertOnce(true).setShowWhen(false).setLocalOnly(true).addExtras(extras).build()
        manager.notify(ID, notification)
    }
    fun cancel() { manager.cancel(ID) }
    fun hasOwnNotification(): Boolean = manager.activeNotifications.any { it.id == ID }
}
