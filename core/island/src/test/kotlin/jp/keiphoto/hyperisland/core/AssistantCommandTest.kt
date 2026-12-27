package jp.keiphoto.hyperisland.core

import org.junit.Assert.*
import org.junit.Test

class AssistantCommandTest {
    @Test fun explicitStartStopAndReadOnlyCommands() {
        assertEquals(AssistantCommand.Start, AssistantParser.parse("アイランドを開始して。"))
        assertEquals(AssistantCommand.Stop, AssistantParser.parse("停止して"))
        assertEquals(AssistantCommand.Status, AssistantParser.parse("状態を教えて"))
        assertEquals(AssistantCommand.Help, AssistantParser.parse("help"))
    }
    @Test fun supportedSettingsAndFullWidthDigits() {
        assertEquals(AssistantCommand.Mode(DisplayMode.ALWAYS_ON), AssistantParser.parse("常時表示にして"))
        assertEquals(AssistantCommand.Mode(DisplayMode.STANDARD), AssistantParser.parse("STANDARD"))
        assertEquals(AssistantCommand.Duration(IdleDuration.THIRTY), AssistantParser.parse("表示時間を３０分にして"))
        assertEquals(AssistantCommand.Profile(ProfileSlot.SECOND), AssistantParser.parse("プロファイル２を適用"))
    }
    @Test fun labelsAreValidatedAndPreserved() {
        assertEquals(AssistantCommand.Label("撮影中"), AssistantParser.parse("ひとことを「撮影中」にして"))
        assertEquals(AssistantCommand.Label("Ａ|Ｂ"), AssistantParser.parse("ひとこと Ａ|Ｂ"))
        assertEquals(AssistantCommand.Label(""), AssistantParser.parse("ひとことを消して"))
        assertNull(AssistantParser.parse("ひとこと abcdefghijklm"))
    }
    @Test fun spokenLabelDoesNotNeedQuotationMarks() {
        assertEquals(AssistantCommand.Label("撮影中"), AssistantParser.parse("ひとことを撮影中にして"))
        assertEquals(AssistantCommand.Label("移動中"), AssistantParser.parse("ひとことを移動中に設定して"))
        assertEquals(AssistantCommand.Mode(DisplayMode.ALWAYS_ON), AssistantParser.parse("オールウェイズオンにして"))
        assertNull(AssistantParser.parse("ひとことを撮影中にしないで"))
    }
    @Test fun refusesAmbiguousNegatedOrUnsupportedCommands() {
        for (value in listOf("開始しないで", "停止してから開始", "アプリを削除して", "15分にして", "プロファイル4を適用",
            "開始\n停止", "開始\u202e", "あ".repeat(257), ""))
            assertNull(AssistantParser.parse(value))
    }
    @Test fun respectsReadyModeAndExistingProfile() {
        val ready = AssistantAvailability(DisplayMode.ALWAYS_ON, true, true, false, setOf(ProfileSlot.FIRST))
        assertTrue(ready.allows(AssistantCommand.Start))
        assertFalse(ready.allows(AssistantCommand.Stop))
        assertTrue(ready.allows(AssistantCommand.Profile(ProfileSlot.FIRST)))
        assertFalse(ready.allows(AssistantCommand.Profile(ProfileSlot.THIRD)))
        val standard = ready.copy(mode = DisplayMode.STANDARD)
        assertFalse(standard.allows(AssistantCommand.Duration(IdleDuration.TEN)))
        assertFalse(standard.allows(AssistantCommand.Label("撮影中")))
        assertFalse(standard.allows(AssistantCommand.Profile(ProfileSlot.FIRST)))
    }
    @Test fun runningOrUnavailableDoesNotChangeSettings() {
        val running = AssistantAvailability(DisplayMode.ALWAYS_ON, false, false, true, setOf(ProfileSlot.FIRST))
        assertTrue(running.allows(AssistantCommand.Stop))
        assertFalse(running.allows(AssistantCommand.Start))
        assertFalse(running.allows(AssistantCommand.Mode(DisplayMode.STANDARD)))
        assertFalse(running.allows(AssistantCommand.Label("撮影中")))
        assertFalse(running.allows(AssistantCommand.Profile(ProfileSlot.FIRST)))
        assertTrue(running.allows(AssistantCommand.Status))
    }
}
