package jp.keiphoto.hyperisland.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import jp.keiphoto.hyperisland.core.AssistantAvailability
import jp.keiphoto.hyperisland.core.AssistantCommand
import jp.keiphoto.hyperisland.core.DisplayMode
import jp.keiphoto.hyperisland.core.IdleDuration
import jp.keiphoto.hyperisland.core.IdleSettings
import jp.keiphoto.hyperisland.island.ProbeRuntime
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class IntelligenceUiTest {
    @get:Rule val compose = createComposeRule()
    private val ready = AssistantAvailability(DisplayMode.ALWAYS_ON, true, true, false, emptySet())
    private fun click(text: String) {
        compose.onNode(hasText(text) and hasClickAction()).performScrollTo().performClick()
    }

    @Test fun typingAndReviewDoNotExecuteUntilExplicitConfirmation() {
        var result: AssistantCommand? = null
        compose.setContent { HyperTheme(true) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                IntelligencePage(ProbeRuntime.Snapshot(), IdleSettings(), ready) { result = it; true }
            }
        } }
        compose.onNodeWithTag("assistant_input").performTextInput("30分にして")
        compose.runOnIdle { assertNull(result) }
        click("確認")
        compose.onNodeWithTag("assistant_review").assertExists()
        compose.runOnIdle { assertNull(result) }
        click("実行")
        compose.runOnIdle { assertEquals(AssistantCommand.Duration(IdleDuration.THIRTY), result) }
    }

    @Test fun startIsBlockedWhenRuntimeIsNotReady() {
        var calls = 0
        compose.setContent { HyperTheme(false) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                IntelligencePage(ProbeRuntime.Snapshot(), IdleSettings(), ready.copy(canStart = false)) { calls++; true }
            }
        } }
        compose.onNodeWithTag("assistant_input").performTextInput("開始して")
        click("確認")
        compose.onNode(hasText("実行") and hasClickAction()).assertIsNotEnabled()
        compose.runOnIdle { assertEquals(0, calls) }
    }

    @Test fun cancelAndEditInvalidateReviewedCommand() {
        var calls = 0
        compose.setContent { HyperTheme(true) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                IntelligencePage(ProbeRuntime.Snapshot(), IdleSettings(), ready) { calls++; true }
            }
        } }
        val input = compose.onNodeWithTag("assistant_input")
        input.performTextInput("開始して")
        click("確認")
        click("キャンセル")
        compose.onNodeWithTag("assistant_review").assertDoesNotExist()
        click("確認")
        input.performScrollTo().performTextReplacement("停止して")
        compose.onNodeWithTag("assistant_review").assertDoesNotExist()
        compose.runOnIdle { assertEquals(0, calls) }
    }
}
