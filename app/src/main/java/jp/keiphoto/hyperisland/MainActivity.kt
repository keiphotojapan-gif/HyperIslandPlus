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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.liquiddroid.portable.rememberRuneBackdrop
import dev.liquiddroid.portable.runeSource
import jp.keiphoto.hyperisland.core.AssistantAvailability
import jp.keiphoto.hyperisland.core.AssistantCommand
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
                val profiles by store.profiles.collectAsState(initial = emptyMap())
                var page by rememberSaveable { mutableStateOf("home") }
                var parent by rememberSaveable { mutableStateOf("settings") }
                var assistantDraft by remember { mutableStateOf("") }
                var intelligencePhase by remember { mutableStateOf(IntelligencePhase.IDLE) }
                var microphoneLevel by remember { mutableFloatStateOf(0f) }
                val pageState = rememberSaveableStateHolder()
                fun openDetail(destination: String) {
                    parent = if (page == "home" || page == "intelligence") page else "settings"
                    page = destination
                }
                var saving by remember { mutableStateOf(false) }
                val scope = rememberCoroutineScope()
                val snackbar = remember { SnackbarHostState() }
                val density = LocalDensity.current
                val backdrop = rememberRuneBackdrop()
                var headerHeightPx by remember { mutableIntStateOf(0) }
                val headerHeight = if (headerHeightPx > 0) with(density) { headerHeightPx.toDp() } else 76.dp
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
                val availability = AssistantAvailability(selectedMode, editable, canStart, canStop && !saving, profiles.keys)
                fun executeAssistant(command: AssistantCommand): Boolean {
                    // Re-read the runtime guard at confirmation time. Runtime itself still rechecks Focus permission.
                    val now = ProbeRuntime.state.value
                    val latest = AssistantAvailability(selectedMode,
                        !now.running && !now.refreshPending && !saving,
                        now.decision == Decision.READY && !now.running && !now.refreshPending && !saving,
                        (now.running || now.refreshPending) && !saving, profiles.keys)
                    if (!latest.allows(command)) return false
                    when (command) {
                        AssistantCommand.Start -> start()
                        AssistantCommand.Stop -> stop()
                        AssistantCommand.Status, AssistantCommand.Help -> return false
                        is AssistantCommand.Mode -> save { store.saveMode(command.mode) }
                        is AssistantCommand.Duration -> save { store.saveIdleDuration(command.duration) }
                        is AssistantCommand.Label -> save { store.saveIdleLabel(command.label) }
                        is AssistantCommand.Profile -> save { store.applyProfile(command.slot) }
                    }
                    return true
                }
                val roots = setOf("home", "intelligence", "settings")
                val navigateBack = { page = if (page in roots) "home" else parent }
                BackHandler(page != "home") { navigateBack() }
                Scaffold(containerColor = MaterialTheme.colorScheme.background) { insets ->
                    BoxWithConstraints(Modifier.fillMaxSize().padding(insets).imePadding().clipToBounds()) {
                        val floating = maxHeight >= 320.dp && maxWidth >= 280.dp && density.fontScale <= 1.5f
                        val tabsVisible = page in roots
                        val showFloating = floating && tabsVisible
                        val lens = glass && Build.VERSION.SDK_INT >= 31 && (showFloating || !tabsVisible)
                        val source = if (lens) Modifier.runeSource(backdrop) else Modifier
                        Box(Modifier.fillMaxSize().then(source).background(MaterialTheme.colorScheme.background)) {
                            AnimatedContent(targetState = page, modifier = Modifier.fillMaxSize(),
                                transitionSpec = {
                                    val fromRoot = initialState in roots
                                    val toRoot = targetState in roots
                                    when {
                                        fromRoot && !toRoot -> (slideInHorizontally(tween(250)) { it } + fadeIn(tween(180)))
                                            .togetherWith(slideOutHorizontally(tween(250)) { -it / 4 } + fadeOut(tween(180)))
                                        !fromRoot && toRoot -> (slideInHorizontally(tween(250)) { -it / 4 } + fadeIn(tween(180)))
                                            .togetherWith(slideOutHorizontally(tween(250)) { it } + fadeOut(tween(180)))
                                        else -> fadeIn(tween(180)).togetherWith(fadeOut(tween(150)))
                                    }
                                }, label = "iosNavigation") { destination ->
                              pageState.SaveableStateProvider(destination) {
                                val rootPage = destination in roots
                                Column(Modifier.fillMaxSize().then(if (destination == "chat") Modifier else Modifier.verticalScroll(rememberScrollState()))
                                    .padding(horizontal = 16.dp)
                                    .padding(top = if (rootPage) 14.dp else headerHeight + 12.dp,
                                        bottom = if (destination == "chat") 8.dp else if (rootPage && floating) tabHeight + 20.dp else 28.dp),
                                    verticalArrangement = Arrangement.spacedBy(24.dp)) {
                                    if (rootPage && !floating) {
                                        IosTabs(destination, { page = it }, null, Modifier.fillMaxWidth())
                                    }
                                    when (destination) {
                                        "home" -> HomePage(state, selectedMode, idleSettings, canStart, canStop,
                                            start, stop, { openDetail("mode") }, { openDetail("duration") }, { openDetail("diagnostics") }, { openDetail("label") }, { openDetail("profiles") })
                                        "intelligence" -> IntelligencePage(state, idleSettings, availability,
                                            initialDraft = assistantDraft, onOpenChat = { startActivity(Intent(this@MainActivity, IntelligencePopupActivity::class.java)) },
                                            onDraftConsumed = { assistantDraft = "" }, onExecute = { executeAssistant(it) })
                                        "chat" -> FreeChatPage(onReview = { candidate ->
                                            assistantDraft = candidate
                                            page = "intelligence"
                                        }, onPhase = { phase, level ->
                                            intelligencePhase = phase
                                            microphoneLevel = level
                                        }, active = page == "chat")
                                        "settings" -> SettingsPage(selectedMode, idleSettings, glass, { openDetail(it) })
                                        "mode", "duration", "icons", "recovery", "appearance" -> PreferencePage(
                                            destination, selectedMode, idleSettings, glass, editable, !saving,
                                            { mode -> save { store.saveMode(mode) } },
                                            { duration -> save { store.saveIdleDuration(duration) } },
                                            { icon -> save { store.saveIdleIcon(icon) } },
                                            { enabled -> save { store.saveAutoResume(enabled) } },
                                            { enabled -> save { store.saveLiquidGlass(enabled) } })
                                        "label" -> LiveLabelPage(idleSettings.label, editable && selectedMode == DisplayMode.ALWAYS_ON) { label ->
                                            save { store.saveIdleLabel(label) }
                                        }
                                        "profiles" -> LiveProfilesPage(
                                            idleSettings, profiles, editable && selectedMode == DisplayMode.ALWAYS_ON,
                                            onSave = { slot, overwrite -> save { store.saveProfile(slot, overwrite) } },
                                            onApply = { slot -> save { store.applyProfile(slot) } },
                                            onDelete = { slot -> save { store.deleteProfile(slot) } }
                                        )
                                        "diagnostics" -> DiagnosticsPage(
                                            state = state, listenerGranted = listenerGranted,
                                            observation = observation, identity = identity, packageName = packageName,
                                            refresh = refresh,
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
                                        else -> AboutPage(identity?.versionName ?: "取得不可")
                                    }
                                }
                              }
                            }
                        }
                        if (!tabsVisible) IosNavigationBar(
                            title = when (page) {
                                "chat" -> "Intelligence"
                                "mode" -> "表示モード"
                                "duration" -> "表示時間"
                                "icons" -> "アイコン"
                                "label" -> "Live Label"
                                "profiles" -> "プロファイル"
                                "recovery" -> "自動復帰"
                                "appearance" -> "外観"
                                "diagnostics" -> "通知・診断"
                                else -> "このアプリについて"
                            }, back = navigateBack, backdrop = if (lens) backdrop else null,
                            modifier = Modifier.align(Alignment.TopCenter).onSizeChanged { headerHeightPx = it.height })
                        if (showFloating) IosTabs(page, { page = it }, if (lens) backdrop else null,
                            Modifier.align(Alignment.BottomCenter).fillMaxWidth().onSizeChanged { tabHeightPx = it.height }
                                .padding(horizontal = 28.dp, vertical = 9.dp))
                        if (page == "chat") IntelligenceEdge(intelligencePhase, microphoneLevel, Modifier.matchParentSize())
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
