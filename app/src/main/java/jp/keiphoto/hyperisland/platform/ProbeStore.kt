package jp.keiphoto.hyperisland.platform

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.catch
import androidx.datastore.preferences.core.emptyPreferences
import java.io.IOException
import java.time.Instant
import jp.keiphoto.hyperisland.core.DisplayMode

private val Context.probePreferences by preferencesDataStore("probe_results")
class ProbeStore(private val context: Context) {
    private val result = stringPreferencesKey("last_observation")
    private val modeKey = stringPreferencesKey("display_mode")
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
