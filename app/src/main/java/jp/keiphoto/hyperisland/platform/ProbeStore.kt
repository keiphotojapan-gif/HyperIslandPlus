package jp.keiphoto.hyperisland.platform

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.catch
import androidx.datastore.preferences.core.emptyPreferences
import java.io.IOException
import java.time.Instant
import jp.keiphoto.hyperisland.core.DisplayMode
import jp.keiphoto.hyperisland.core.IdleDuration
import jp.keiphoto.hyperisland.core.IdleSettings
import jp.keiphoto.hyperisland.core.IdleIcon
import jp.keiphoto.hyperisland.core.LiveLabel
import jp.keiphoto.hyperisland.core.LiveProfileCodec
import jp.keiphoto.hyperisland.core.ProfileSlot
import androidx.datastore.preferences.core.booleanPreferencesKey

private val Context.probePreferences by preferencesDataStore("probe_results")
class ProbeStore(private val context: Context) {
    private val result = stringPreferencesKey("last_observation")
    private val modeKey = stringPreferencesKey("display_mode")
    private val durationKey = stringPreferencesKey("idle_duration")
    private val restoreKey = booleanPreferencesKey("idle_auto_restore")
    private val iconKey = stringPreferencesKey("idle_icon")
    private val labelKey = stringPreferencesKey("idle_live_label")
    private val liquidGlassKey = booleanPreferencesKey("liquid_glass")
    val liquidGlass = context.probePreferences.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }.map { it[liquidGlassKey] ?: true }
    suspend fun saveLiquidGlass(enabled: Boolean) { context.probePreferences.edit { it[liquidGlassKey] = enabled } }
    private fun readIdle(prefs: Preferences) =
        IdleSettings(prefs[durationKey]?.let { runCatching { IdleDuration.valueOf(it) }.getOrNull() } ?: IdleDuration.TEN, prefs[restoreKey] ?: false, IdleIcon.fromPreference(prefs[iconKey]), LiveLabel.normalize(prefs[labelKey] ?: "") ?: "")
    val idleSettings = context.probePreferences.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }.map { readIdle(it) }
    private fun profileKey(slot: ProfileSlot) = stringPreferencesKey(slot.key)
    val profiles = context.probePreferences.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }.map { prefs ->
        ProfileSlot.entries.mapNotNull { slot ->
            LiveProfileCodec.decode(prefs[profileKey(slot)])?.let { slot to it }
        }.toMap()
    }
    /** Snapshot existing settings atomically, without changing the active configuration. */
    suspend fun saveProfile(slot: ProfileSlot, overwrite: Boolean = false) {
        context.probePreferences.edit { prefs ->
            check(prefs[modeKey] == DisplayMode.ALWAYS_ON.name)
            check(overwrite || LiveProfileCodec.decode(prefs[profileKey(slot)]) == null)
            prefs[profileKey(slot)] = LiveProfileCodec.encode(readIdle(prefs))
        }
    }
    /** Apply all four settings in one transaction. Does not start, stop or resume a session. */
    suspend fun applyProfile(slot: ProfileSlot) {
        context.probePreferences.edit { prefs ->
            check(prefs[modeKey] == DisplayMode.ALWAYS_ON.name)
            val profile = requireNotNull(LiveProfileCodec.decode(prefs[profileKey(slot)]))
            prefs[durationKey] = profile.duration.name
            prefs[iconKey] = profile.icon.name
            prefs[restoreKey] = profile.autoResume
            if (profile.label.isEmpty()) prefs.remove(labelKey) else prefs[labelKey] = profile.label
        }
    }
    suspend fun deleteProfile(slot: ProfileSlot) {
        context.probePreferences.edit { prefs ->
            check(prefs[modeKey] == DisplayMode.ALWAYS_ON.name)
            prefs.remove(profileKey(slot))
        }
    }
    suspend fun saveIdleLabel(raw: String) {
        val label = requireNotNull(LiveLabel.normalize(raw)) { "Invalid Live Label" }
        context.probePreferences.edit { if (label.isEmpty()) it.remove(labelKey) else it[labelKey] = label }
    }
    suspend fun saveIdleDuration(duration: IdleDuration) { context.probePreferences.edit { it[durationKey] = duration.name } }
    suspend fun saveIdleIcon(icon: IdleIcon) { context.probePreferences.edit { it[iconKey] = icon.name } }
    suspend fun saveAutoResume(enabled: Boolean) { context.probePreferences.edit { it[restoreKey] = enabled } }
    val displayMode = context.probePreferences.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }.map { prefs ->
        prefs[modeKey]?.let { runCatching { DisplayMode.valueOf(it) }.getOrNull() } ?: DisplayMode.STANDARD
    }
    suspend fun saveMode(mode: DisplayMode) { context.probePreferences.edit { it[modeKey] = mode.name } }
    val observation = context.probePreferences.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }.map { it[result] ?: "未記録" }
    suspend fun record(visible: Boolean) {
        context.probePreferences.edit { it[result] = "${if (visible) "純正表示を確認" else "純正表示なし"} / ${Instant.now()}" }
    }
    suspend fun clear() { context.probePreferences.edit { it.remove(result) } }
}
