package jp.keiphoto.hyperisland

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import jp.keiphoto.hyperisland.core.*
import jp.keiphoto.hyperisland.island.ProbeRuntime
import jp.keiphoto.hyperisland.platform.ProbeStore
import jp.keiphoto.hyperisland.ui.*
import kotlinx.coroutines.launch

/** Foreground translucent Activity, not a system overlay or replacement for the native island. */
class IntelligencePopupActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = ProbeStore(applicationContext)
        ProbeRuntime.initialize(this)
        setContent {
            HyperTheme(true) {
                val state by ProbeRuntime.state.collectAsState()
                val mode by store.displayMode.collectAsState(initial = DisplayMode.STANDARD)
                val idle by store.idleSettings.collectAsState(initial = IdleSettings())
                val profiles by store.profiles.collectAsState(initial = emptyMap())
                val scope = rememberCoroutineScope()
                var saving by remember { mutableStateOf(false) }
                var failure by remember { mutableStateOf<String?>(null) }
                var phase by remember { mutableStateOf(IntelligencePhase.IDLE) }
                var level by remember { mutableFloatStateOf(0f) }
                var entered by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { entered = true }
                val progress by animateFloatAsState(if (entered) 1f else 0f, tween(250), label = "popup")
                fun execute(raw: String): Boolean {
                    val command = AssistantParser.parse(raw) ?: return false
                    val now = ProbeRuntime.state.value
                    val availability = AssistantAvailability(mode, !now.running && !now.refreshPending && !saving,
                        now.decision == Decision.READY && !now.running && !now.refreshPending && !saving,
                        (now.running || now.refreshPending) && !saving, profiles.keys)
                    if (!availability.allows(command)) return false
                    when (command) {
                        AssistantCommand.Start -> ProbeRuntime.start(this@IntelligencePopupActivity, DisplayOptions.from(mode, idle))
                        AssistantCommand.Stop -> ProbeRuntime.stop(this@IntelligencePopupActivity)
                        AssistantCommand.Status, AssistantCommand.Help -> return false
                        else -> {
                            saving = true
                            failure = null
                            scope.launch {
                                try {
                                    when (command) {
                                        is AssistantCommand.Mode -> store.saveMode(command.mode)
                                        is AssistantCommand.Duration -> store.saveIdleDuration(command.duration)
                                        is AssistantCommand.Label -> store.saveIdleLabel(command.label)
                                        is AssistantCommand.Profile -> store.applyProfile(command.slot)
                                        else -> Unit
                                    }
                                } catch (_: Exception) { failure = "設定を保存できませんでした。" }
                                finally { saving = false }
                            }
                        }
                    }
                    return true
                }
                BoxWithConstraints(Modifier.fillMaxSize().imePadding().safeDrawingPadding()) {
                    Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = .18f))
                        .clickable { finish() })
                    val panelHeight = minOf(maxHeight * .86f, 620.dp).coerceAtLeast(0.dp)
                    Box(Modifier.align(Alignment.TopCenter).padding(horizontal = 10.dp, vertical = 6.dp)
                        .widthIn(max = 520.dp).fillMaxWidth().height(panelHeight)
                        .graphicsLayer { alpha = progress; translationY = -24.dp.toPx() * (1f-progress); scaleX = .96f+.04f*progress }
                        .clip(IosContinuousShape(34.dp)).background(Color.Black)) {
                        Column(Modifier.fillMaxSize().padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                IntelligenceOrb(phase, level, Modifier.size(36.dp))
                                Text("Hyper Intelligence", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = Color.White)
                                TextButton(onClick = { finish() }) { Text("閉じる") }
                            }
                            failure?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            Box(Modifier.weight(1f)) {
                                FreeChatPage(onReview = {}, onPhase = { p, l -> phase = p; level = l },
                                    popup = true, onExecute = { execute(it) })
                            }
                        }
                        IntelligenceEdge(phase, level, Modifier.matchParentSize())
                    }
                }
            }
        }
    }
    override fun onResume() { super.onResume(); ProbeRuntime.refresh(this) }
}
