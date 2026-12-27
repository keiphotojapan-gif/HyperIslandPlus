package jp.keiphoto.hyperisland.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LiveLabelUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun explicitSaveAndClear() {
        var saved = ""
        compose.setContent {
            var label by remember { mutableStateOf("") }
            HyperTheme(true) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    LiveLabelPage(label, true) { saved = it; label = it }
                }
            }
        }
        val input = compose.onNodeWithTag("live_label_input")
        val save = compose.onNodeWithTag("ios_action")
        save.assertIsNotEnabled()
        input.performTextInput("撮影中")
        save.assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals("撮影中", saved) }
        input.performTextClearance()
        save.assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals("", saved) }
    }

    @Test fun overLimitAndRunningSessionDisableSave() {
        var calls = 0
        compose.setContent {
            var editable by remember { mutableStateOf(true) }
            HyperTheme(false) {
                Column {
                    LiveLabelPage("", editable) { calls++ }
                }
            }
        }
        compose.onNodeWithTag("live_label_input").performTextInput("abcdefghijklm")
        compose.onNodeWithTag("ios_action").assertIsNotEnabled()
        compose.runOnIdle { assertEquals(0, calls) }
    }

    @Test fun runningSessionDoesNotAllowEdits() {
        compose.setContent {
            HyperTheme(true) { Column { LiveLabelPage("撮影中", false) {} } }
        }
        compose.onNodeWithTag("live_label_input").assertIsNotEnabled()
        compose.onNodeWithTag("ios_action").assertIsNotEnabled()
    }
}
