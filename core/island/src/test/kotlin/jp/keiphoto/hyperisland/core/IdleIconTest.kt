package jp.keiphoto.hyperisland.core

import org.junit.Assert.*
import org.junit.Test

class IdleIconTest {
    @Test fun oldPreferencesAndUnknownNamesKeepClassic() {
        assertEquals(IdleIcon.CLASSIC, IdleIcon.fromPreference(null))
        assertEquals(IdleIcon.CLASSIC, IdleIcon.fromPreference("NOT_SUPPORTED"))
        assertEquals(IdleIcon.CLASSIC, DisplayOptions.from(DisplayMode.ALWAYS_ON).icon)
    }
    @Test fun allSavedNamesRoundTrip() {
        for (icon in IdleIcon.entries) assertEquals(icon, IdleIcon.fromPreference(icon.name))
    }
    @Test fun standardAlwaysUsesOriginalIcon() {
        for (icon in IdleIcon.entries) {
            val opts = DisplayOptions.from(DisplayMode.STANDARD, IdleSettings(IdleDuration.SIXTY, true, icon))
            assertEquals(IdleIcon.CLASSIC, opts.icon)
            assertEquals(60, opts.durationSeconds)
            assertFalse(opts.autoResume)
        }
    }
    @Test(expected = IllegalArgumentException::class)
    fun directStandardOptionsRejectNewIcon() {
        DisplayOptions(DisplayMode.STANDARD, 60, false, IdleIcon.SPARK)
    }
    @Test fun restoreKeepsChosenIconWithoutChangingDeadline() {
        for (icon in IdleIcon.entries) {
            val opts = DisplayOptions.from(DisplayMode.ALWAYS_ON, IdleSettings(IdleDuration.TEN, true, icon))
            val run = DisplayRun(opts, 0)
            assertEquals(RunAction.YIELD, run.evaluate(Decision.NATIVE_RESERVED, 1000).action)
            assertEquals(RunAction.RESTORE, run.evaluate(Decision.READY, 2000, true).action)
            assertEquals(icon, run.options.icon)
            assertEquals(598, run.remainingSeconds(2000))
            assertEquals(RunEnd.TIMEOUT, run.evaluate(Decision.READY, 600000).end)
        }
    }
}
