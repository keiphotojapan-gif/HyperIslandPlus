package jp.keiphoto.hyperisland.core

import org.junit.Assert.*
import org.junit.Test

class LiveLabelTest {
    @Test fun defaultAndTrim() {
        assertEquals("", LiveLabel.normalize("   "))
        assertEquals("撮影中", LiveLabel.normalize("  撮影中  "))
        assertEquals("待機", LiveLabel.title(DisplayMode.ALWAYS_ON, ""))
    }
    @Test fun unicodeLimitCountsCodePoints() {
        assertEquals("📷".repeat(12), LiveLabel.normalize("📷".repeat(12)))
        assertNull(LiveLabel.normalize("📷".repeat(13)))
        assertNull(LiveLabel.normalize("あ".repeat(13)))
    }
    @Test fun rejectsControlsAndInvalidUnicode() {
        for (value in listOf("a\nb", "a\u0000b", "a\u202Eb", "a\u2028b", "\uD800"))
            assertNull(LiveLabel.normalize(value))
    }
    @Test fun standardNeverUsesPersonalText() {
        val opts = DisplayOptions.from(DisplayMode.STANDARD, IdleSettings(label = "撮影中"))
        assertEquals("", opts.label)
        assertEquals("TEST", LiveLabel.title(opts.mode, opts.label))
        assertEquals(60, opts.durationSeconds)
    }
    @Test fun restoredSessionKeepsLabelAndOriginalDeadline() {
        val opts = DisplayOptions.from(DisplayMode.ALWAYS_ON, IdleSettings(autoResume = true, label = "撮影中"))
        val session = DisplayRun(opts, 0)
        assertEquals(RunAction.YIELD, session.evaluate(Decision.NATIVE_RESERVED, 100).action)
        assertEquals(RunAction.RESTORE, session.evaluate(Decision.READY, 1000, true).action)
        assertEquals("撮影中", session.options.label)
        assertEquals(599, session.remainingSeconds(1000))
        assertEquals(RunEnd.TIMEOUT, session.evaluate(Decision.READY, 600000).end)
    }
    @Test(expected = IllegalArgumentException::class)
    fun directStandardOptionsRejectCustomText() {
        DisplayOptions(DisplayMode.STANDARD, 60, false, label = "撮影中")
    }
    @Test fun invalidSavedValueFallsBackToLegacyTitle() {
        val opts = DisplayOptions.from(DisplayMode.ALWAYS_ON, IdleSettings(label = "あ".repeat(13)))
        assertEquals("", opts.label)
        assertEquals("待機", LiveLabel.title(opts.mode, opts.label))
    }
}
