package jp.keiphoto.hyperisland.platform

import android.app.NotificationManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import jp.keiphoto.hyperisland.core.CapabilityProfile
import jp.keiphoto.hyperisland.core.FocusAccess
import jp.keiphoto.hyperisland.island.FocusNotificationEngine
import java.util.Locale

object CapabilityReader {
    fun read(context: Context): CapabilityProfile {
        val vendor = Build.MANUFACTURER.lowercase(Locale.ROOT) in setOf("xiaomi", "redmi", "poco")
        val protocol = runCatching { Settings.System.getInt(context.contentResolver, "notification_focus_protocol", 0) }.getOrDefault(0)
        // Documented Xiaomi provider. A provider failure is not a permission grant.
        val focus = if (!vendor || protocol < 3) FocusAccess.UNKNOWN else runCatching {
            val result = context.contentResolver.call(Uri.parse("content://miui.statusbar.notification.public"), "canShowFocus", null,
                Bundle().apply { putString("package", context.packageName) })
            when {
                result == null || !result.containsKey("canShowFocus") -> FocusAccess.UNKNOWN
                result.getBoolean("canShowFocus", false) -> FocusAccess.GRANTED
                else -> FocusAccess.DENIED
            }
        }.getOrDefault(FocusAccess.UNKNOWN)
        val nm = requireNotNull(context.getSystemService(NotificationManager::class.java))
        val channel = nm.getNotificationChannel(FocusNotificationEngine.CHANNEL)
        return CapabilityProfile(vendor, protocol, focus, nm.areNotificationsEnabled() && channel?.importance != NotificationManager.IMPORTANCE_NONE)
    }
}
