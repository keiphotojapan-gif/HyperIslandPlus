package jp.keiphoto.hyperisland

import android.Manifest
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.liquiddroid.portable.rememberRuneBackdrop
import dev.liquiddroid.portable.runeSource
import jp.keiphoto.hyperisland.core.Decision
import jp.keiphoto.hyperisland.core.DisplayMode
import jp.keiphoto.hyperisland.core.DisplayOptions
import jp.keiphoto.hyperisland.core.IdleSettings
import jp.keiphoto.hyperisland.island.ProbeRuntime
import jp.keiphoto.hyperisland.platform.BuildIdentity
import jp.keiphoto.hyperisland.platform.IslandListener
import jp.keiphoto.hyperisland.platform.ProbeStore
import jp.keiphoto.hyperisland.ui.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var listenerGranted by mutableStateOf<Boolean?>(null)
    private fun refreshListenerGrant() {
        listenerGranted = runCatching {
            requireNotNull(getSystemService(NotificationManager::class.java))
                .isNotificationListenerAccessGranted(ComponentName(this, IslandListener::class.java))
        }.getOrNull()
    }
    private val requestNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ProbeRuntime.refresh(this) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))
        ProbeRuntime.initialize(this)
        val store = ProbeStore(applicationContext)
        val identity = BuildIdentity.read(applicationContext)
        refreshListenerGrant()
        setContent {
            val dark = isSystemInDarkTheme()
            HyperTheme(dark) {
                val state by ProbeRuntime.state.collectAsState()
                val observation by store.observation.collectAsState(initial = "読み込み中")
                val selectedMode by store.displayMode.collectAsState(initial = DisplayMode.STANDARD)
                val idleSettings by store.idleSettings.collectAsState(initial = IdleSettings())
                val glass by store.liquidGlass.collectAsState(initial = false)
                var page by rememberSaveable { mutableStateOf("home") }
                var saving by remember { mutableStateOf(false) }
                val scope = rememberCoroutineScope()
                val snackbar = remember { SnackbarHostState() }
                val density = LocalDensity.current
                val backdrop = rememberRuneBackdrop()
                var tabHeightPx by remember { mutableIntStateOf(0) }
                val tabHeight = if (tabHeightPx > 0) with(density) { tabHeightPx.toDp() } else 94.dp
                fun save(action: suspend () -> Unit) {
                    if (saving) return
                    saving = true
                    scope.launch {
                        try { action() }
                        catch (_: Exception) { snackbar.showSnackbar("保存できませんでした") }
                        finally { saving = false }
                    }
                }
                val canStart = state.decision == Decision.READY && !state.running && !state.refreshPending && !saving
                val canStop = state.running || state.refreshPending
                val editable = !state.running && !state.refreshPending && !saving
                val start = { ProbeRuntime.start(this@MainActivity, DisplayOptions.from(selectedMode, idleSettings)) }
                val stop = { ProbeRuntime.stop(this@MainActivity) }
                val refresh = { refreshListenerGrant(); ProbeRuntime.refresh(this@MainActivity) }
                val navigateBack = { page = if (page == "settings") "home" else "settings" }
                BackHandler(page != "home") { navigateBack() }
                Scaffold(containerColor = MaterialTheme.colorScheme.background) { insets ->
                    BoxWithConstraints(Modifier.fillMaxSize().padding(insets).clipToBounds()) {
                        val floating = maxHeight >= 320.dp && maxWidth >= 280.dp && density.fontScale <= 1.5f
                        val tabsVisible = page == "home" || page == "settings"
                        val showFloating = floating && tabsVisible
                        val lens = glass && Build.VERSION.SDK_INT >= 31 && showFloating
                        val source = if (lens) Modifier.runeSource(backdrop) else Modifier
                        Box(Modifier.fillMaxSize().then(source).background(MaterialTheme.colorScheme.background)) {
                            key(page) {
                                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp)
                                    .padding(top = 14.dp, bottom = if (showFloating) tabHeight + 20.dp else 28.dp),
                                    verticalArrangement = Arrangement.spacedBy(20.dp)) {
                                    if (tabsVisible && !floating) {
                                        IosTabs(page, { page = it }, null, Modifier.fillMaxWidth())
                                    }
                                    when (page) {
                                        "home" -> HomePage(state, selectedMode, idleSettings, canStart, canStop,
                                            start, stop, { page = "settings" }, { page = "diagnostics" })
                                        "settings" -> SettingsPage(selectedMode, idleSettings, glass, editable, !saving,
                                            { mode -> save { store.saveMode(mode) } },
                                            { duration -> save { store.saveIdleDuration(duration) } },
                                            { icon -> save { store.saveIdleIcon(icon) } },
                                            { enabled -> save { store.saveAutoResume(enabled) } },
                                            { enabled -> save { store.saveLiquidGlass(enabled) } },
                                            { page = "diagnostics" }, { page = "about" })
                                        "diagnostics" -> DiagnosticsPage(
                                            state = state, listenerGranted = listenerGranted,
                                            observation = observation, identity = identity, packageName = packageName,
                                            back = navigateBack, refresh = refresh,
                                            appNotifications = {
                                                if (Build.VERSION.SDK_INT >= 33 && state.capability?.notifications != true)
                                                    requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                else openSettings(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                            },
                                            listenerSettings = { openSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
                                            appInfo = { openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) },
                                            focusSettings = { openSettings(Settings.ACTION_APP_NOTIFICATION_SETTINGS) },
                                            record = { visible -> save { store.record(visible) } },
                                            clear = { save { store.clear() } }
                                        )
                                        else -> AboutPage(identity?.versionName ?: "取得不可", navigateBack)
                                    }
                                }
                            }
                        }
                        if (showFloating) IosTabs(page, { page = it }, if (lens) backdrop else null,
                            Modifier.align(Alignment.BottomCenter).fillMaxWidth().onSizeChanged { tabHeightPx = it.height }
                                .padding(horizontal = 28.dp, vertical = 9.dp))
                        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter)
                            .padding(bottom = if (showFloating) tabHeight else 0.dp))
                    }
                }
            }
        }
    }
    override fun onResume() { super.onResume(); refreshListenerGrant(); ProbeRuntime.refresh(this) }
    private fun openSettings(action: String) {
        val intent = Intent(action).apply {
            if (action == Settings.ACTION_APP_NOTIFICATION_SETTINGS) putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            if (action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS) data = Uri.parse("package:$packageName")
        }
        runCatching { startActivity(intent) }.onFailure {
            runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) }
        }
    }
}
