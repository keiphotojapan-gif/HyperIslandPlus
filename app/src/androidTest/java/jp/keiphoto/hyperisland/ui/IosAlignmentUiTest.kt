package jp.keiphoto.hyperisland.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import jp.keiphoto.hyperisland.core.DisplayMode
import jp.keiphoto.hyperisland.core.IdleSettings
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class IosAlignmentUiTest {
    @get:Rule val compose = createComposeRule()

    private fun rights(tag: String) = compose.onAllNodesWithTag(tag, useUnmergedTree = true)
        .fetchSemanticsNodes().map { it.boundsInRoot.right }

    private fun assertSharedRightEdge(edges: List<Float>, expected: Int) {
        assertEquals(expected, edges.size)
        assertTrue("Trailing slots differ: $edges", edges.maxOrNull()!! - edges.minOrNull()!! <= 2f)
    }

    @Test fun settingsValuesAndChevronsShareRightEdges() {
        compose.setContent {
            HyperTheme(true) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    SettingsPage(DisplayMode.ALWAYS_ON, IdleSettings(), true) {}
                }
            }
        }
        assertSharedRightEdge(rights("ios_row_accessory"), 8)
        assertSharedRightEdge(rights("ios_row_value"), 6)
    }

    @Test fun checkingAnotherModeDoesNotMoveTrailingSlots() {
        compose.setContent {
            var mode by remember { mutableStateOf(DisplayMode.STANDARD) }
            HyperTheme(true) {
                Column(Modifier.fillMaxWidth()) {
                    PreferencePage("mode", mode, IdleSettings(), true, true, true,
                        { mode = it }, {}, {}, {}, {})
                }
            }
        }
        assertSharedRightEdge(rights("ios_row_accessory"), 2)
        assertSharedRightEdge(rights("ios_row_value"), 2)
        val before = rights("ios_row_accessory")
        compose.onNodeWithText("Always-On").performClick().assertIsSelected()
        assertSharedRightEdge(rights("ios_row_accessory"), 2)
        assertEquals(before, rights("ios_row_accessory"))
        compose.onNodeWithText("Standard").assertIsNotSelected()
    }

    @Test fun largeFontKeepsModeChoicesAndValuesAccessible() {
        compose.setContent {
            val current = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(current.density, 1.7f)) {
                HyperTheme(false) {
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                        PreferencePage("mode", DisplayMode.STANDARD, IdleSettings(), false, true, true,
                            {}, {}, {}, {}, {})
                    }
                }
            }
        }
        compose.onNodeWithText("Standard").assertIsDisplayed().assertIsSelected()
        compose.onNodeWithText("Always-On").assertIsDisplayed()
        assertSharedRightEdge(rights("ios_row_accessory"), 2)
        assertEquals(2, rights("ios_row_value").size)
    }
}
