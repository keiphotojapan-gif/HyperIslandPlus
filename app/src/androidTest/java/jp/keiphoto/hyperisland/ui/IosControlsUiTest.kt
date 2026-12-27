package jp.keiphoto.hyperisland.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import jp.keiphoto.hyperisland.R
import jp.keiphoto.hyperisland.core.DisplayMode
import jp.keiphoto.hyperisland.core.IdleDuration
import jp.keiphoto.hyperisland.core.IdleSettings
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class IosControlsUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun toggleTapsAndCallsBackExactlyOncePerTap() {
        var calls = 0
        compose.setContent {
            var checked by remember { mutableStateOf(false) }
            HyperTheme(true) { IosToggleRow("自動復帰", checked, true) { checked = it; calls++ } }
        }
        val row = compose.onNodeWithTag("ios_toggle_row")
        row.assertIsOff().performClick().assertIsOn()
        row.performClick().assertIsOff()
        compose.runOnIdle { assertEquals(2, calls) }
    }

    @Test fun toggleDragChangesStateInBothDirections() {
        var calls = 0
        compose.setContent {
            var checked by remember { mutableStateOf(false) }
            HyperTheme(false) { IosToggleRow("Liquid Glass", checked, true) { checked = it; calls++ } }
        }
        val track = compose.onNodeWithTag("ios_toggle_track", useUnmergedTree = true)
        val row = compose.onNodeWithTag("ios_toggle_row")
        track.performTouchInput { swipe(Offset(width * .12f, center.y), Offset(width * .88f, center.y), 300) }
        row.assertIsOn()
        track.performTouchInput { swipe(Offset(width * .88f, center.y), Offset(width * .12f, center.y), 300) }
        row.assertIsOff()
        compose.runOnIdle { assertEquals(2, calls) }
    }

    @Test fun disabledToggleIgnoresPhysicalTapAndDrag() {
        var calls = 0
        compose.setContent { HyperTheme(true) { IosToggleRow("自動復帰", false, false) { calls++ } } }
        compose.onNodeWithTag("ios_toggle_row").assertIsNotEnabled().assertIsOff().performTouchInput { click() }
        compose.onNodeWithTag("ios_toggle_track", useUnmergedTree = true).performTouchInput {
            swipe(Offset(width * .12f, center.y), Offset(width * .88f, center.y), 300)
        }
        compose.onNodeWithTag("ios_toggle_row").assertIsOff()
        compose.runOnIdle { assertEquals(0, calls) }
    }

    @Test fun actionButtonAndBackHaveWorkingSemantics() {
        var starts = 0
        var backs = 0
        compose.setContent {
            HyperTheme(true) {
                Column(Modifier.fillMaxWidth()) {
                    IosNavigationBar("外観", { backs++ }, null)
                    IosActionButton("開始", R.drawable.ic_ui_power, true, true, { starts++ })
                }
            }
        }
        compose.onNodeWithText("外観").assertIsDisplayed()
        compose.onNodeWithTag("ios_action").assertIsEnabled().performClick()
        compose.onNodeWithTag("ios_back").performClick()
        compose.runOnIdle { assertEquals(1, starts); assertEquals(1, backs) }
    }

    @Test fun disabledActionDoesNotCallStart() {
        var starts = 0
        compose.setContent {
            HyperTheme(false) {
                IosActionButton("開始", R.drawable.ic_ui_power, false, true, { starts++ })
            }
        }
        compose.onNodeWithTag("ios_action").assertIsNotEnabled().performTouchInput { click() }
        compose.runOnIdle { assertEquals(0, starts) }
    }

    @Test fun durationSelectionKeepsOnlyOneRadioSelected() {
        compose.setContent {
            var idle by remember { mutableStateOf(IdleSettings()) }
            HyperTheme(true) {
                Column {
                    PreferencePage("duration", DisplayMode.ALWAYS_ON, idle, true, true, true,
                        {}, { idle = idle.copy(duration = it) }, {}, {}, {})
                }
            }
        }
        compose.onNodeWithText("10分").assertIsSelected()
        compose.onNodeWithText("30分").performClick().assertIsSelected()
        compose.onNodeWithText("10分").assertIsNotSelected()
        compose.onNodeWithText("60分").assertIsNotSelected()
    }
}
