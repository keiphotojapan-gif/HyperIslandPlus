package jp.keiphoto.hyperisland.platform

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import java.security.MessageDigest

/** Reads only this APK's public signing certificates. No secrets or network access. */
data class BuildIdentity(
    val versionName: String,
    val versionCode: Long,
    val debuggable: Boolean,
    val certificateSha256: List<String>
) {
    companion object {
        @Suppress("DEPRECATION")
        fun read(context: Context): BuildIdentity? = runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val certificates = info.signingInfo?.apkContentsSigners.orEmpty().map { certificate ->
                MessageDigest.getInstance("SHA-256").digest(certificate.toByteArray())
                    .joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
            }.sorted()
            BuildIdentity(
                info.versionName ?: "取得不可",
                info.longVersionCode,
                context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0,
                certificates
            )
        }.getOrNull()
    }
}
