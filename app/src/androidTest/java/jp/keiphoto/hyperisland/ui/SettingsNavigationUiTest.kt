package jp.keiphoto.hyperisland.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import jp.keiphoto.hyperisland.MainActivity
import jp.keiphoto.hyperisland.core.DisplayMode
import jp.keiphoto.hyperisland.core.IdleDuration
import jp.keiphoto.hyperisland.platform.ProbeStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Stock Android: never request notification access or simulate Xiaomi Focus capabilities. */
class SettingsNavigationUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val store get() = ProbeStore(InstrumentationRegistry.getInstrumentation().targetContext.applicationContext)

    @Before fun setDefaults() {
        runBlocking {
            store.saveMode(DisplayMode.STANDARD)
            store.saveIdleDuration(IdleDuration.TEN)
            store.saveAutoResume(false)
            store.saveLiquidGlass(true)
        }
        compose.waitForIdle()
    }

    private fun clickText(text: String) {
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText(text) and hasClickAction() and isEnabled()).fetchSemanticsNodes().size == 1
        }
        compose.onNode(hasText(text) and hasClickAction() and isEnabled()).performClick()
        compose.waitForIdle()
    }
    private fun back() {
        compose.onNodeWithTag("ios_back").assertIsDisplayed().performClick()
        compose.waitForIdle()
    }
    private fun settingsTab() {
        compose.onNodeWithTag("tab_settings").performClick()
        compose.waitForIdle()
    }

    @Test fun homeModeAndDurationShortcutsSaveAndReturnToHome() {
        clickText("表示モード")
        clickText("Always-On")
        compose.waitUntil(10_000) { runBlocking { store.displayMode.first() == DisplayMode.ALWAYS_ON } }
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText("Always-On") and isSelected()).fetchSemanticsNodes().size == 1
        }
        compose.onNodeWithText("Always-On").assertIsSelected()
        back()
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasTestTag("tab_home") and isSelected()).fetchSemanticsNodes().size == 1
        }
        compose.onNodeWithTag("tab_home").assertIsSelected()
        clickText("表示時間")
        clickText("30分")
        compose.waitUntil(10_000) { runBlocking { store.idleSettings.first().duration == IdleDuration.THIRTY } }
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText("30分") and isSelected()).fetchSemanticsNodes().size == 1
        }
        compose.onNodeWithText("30分").assertIsSelected()
        back()
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasTestTag("tab_home") and isSelected()).fetchSemanticsNodes().size == 1
        }
        compose.onNodeWithTag("tab_home").assertIsSelected()
        compose.onNodeWithText("30分").assertIsDisplayed()
    }

    @Test fun intelligenceTabAndBackReturnToHomeWithoutRunningCommand() {
        compose.onNodeWithTag("tab_intelligence").performClick()
        compose.onNodeWithTag("tab_intelligence").assertIsSelected()
        compose.onNodeWithText("Hyper Intelligence").assertIsDisplayed()
        compose.onNodeWithTag("tab_home").performClick()
        compose.onNodeWithTag("tab_home").assertIsSelected()
    }

    @Test fun appearanceTogglePersistsAcrossActivityRecreationAndReturnsToSettings() {
        settingsTab()
        clickText("外観")
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasTestTag("ios_toggle_row") and isOn() and isEnabled()).fetchSemanticsNodes().size == 1
        }
        compose.onNodeWithTag("ios_toggle_row").performClick()
        compose.waitUntil(10_000) { runBlocking { !store.liquidGlass.first() } }
        compose.onNodeWithTag("ios_toggle_row").assertIsOff()
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        compose.onNodeWithTag("ios_toggle_row").assertIsOff()
        back()
        compose.onNodeWithTag("tab_settings").assertIsSelected()
        compose.onNodeWithText("不透明").assertIsDisplayed()
    }

    @Test fun diagnosticsAndAboutAreReachableWithoutGrantingPermissions() {
        settingsTab()
        clickText("通知・診断")
        compose.onNodeWithText("Focusプロトコル").assertIsDisplayed()
        back()
        clickText("このアプリについて")
        compose.onNodeWithText("Hyper Island+").assertIsDisplayed()
        back()
        compose.onNodeWithTag("tab_settings").assertIsSelected()
    }
}
