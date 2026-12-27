package jp.keiphoto.hyperisland.core

import org.junit.Assert.*
import org.junit.Test

class DisplayRunTest {
    private fun run(resume: Boolean = true, duration: IdleDuration = IdleDuration.TEN) =
        DisplayRun(DisplayOptions.from(DisplayMode.ALWAYS_ON, IdleSettings(duration, resume)), 0)
    @Test fun standardCannotEnableRecoveryOrLongerDuration() {
        val options = DisplayOptions.from(DisplayMode.STANDARD, IdleSettings(IdleDuration.SIXTY, true))
        assertEquals(60, options.durationSeconds)
        assertFalse(options.autoResume)
        val r = DisplayRun(options, 0)
        assertEquals(RunEnd.CONFLICT, r.evaluate(Decision.NATIVE_RESERVED, 1).end)
    }
    @Test fun defaultAlwaysOnKeepsOriginalDurationAndStop() {
        val r = DisplayRun(DisplayOptions.from(DisplayMode.ALWAYS_ON), 0)
        assertEquals(600, r.remainingSeconds(0))
        assertEquals(RunEnd.CONFLICT, r.evaluate(Decision.NATIVE_RESERVED, 1).end)
    }
    @Test fun eachDurationExpiresExactlyAtOriginalDeadline() {
        for (duration in IdleDuration.entries) {
            val r = run(duration = duration)
            val end = duration.seconds * 1000L
            assertEquals(1, r.remainingSeconds(end - 1))
            assertEquals(RunAction.NONE, r.evaluate(Decision.READY, end - 1).action)
            assertEquals(RunEnd.TIMEOUT, r.evaluate(Decision.READY, end).end)
        }
    }
    @Test fun knownConflictYieldsOnce() {
        val r = run()
        assertEquals(RunAction.YIELD, r.evaluate(Decision.NATIVE_RESERVED, 100).action)
        assertEquals(RunPhase.YIELDED, r.phase)
        assertEquals(RunAction.NONE, r.evaluate(Decision.NATIVE_RESERVED, 1000).action)
    }
    @Test fun freshReadyRequiredBeforeRestore() {
        val r = run()
        r.evaluate(Decision.NATIVE_RESERVED, 10)
        assertEquals(RunAction.NONE, r.evaluate(Decision.READY, 20).action)
        assertEquals(RunAction.RESTORE, r.evaluate(Decision.READY, 30, true).action)
        assertEquals(RunAction.NONE, r.evaluate(Decision.READY, 40, true).action)
        assertEquals(1, r.restores)
    }
    @Test fun originalDeadlineNotExtendedByRestore() {
        val r = run()
        r.evaluate(Decision.NATIVE_RESERVED, 100)
        r.evaluate(Decision.READY, 599000, true)
        assertEquals(1, r.remainingSeconds(599000))
        assertEquals(RunEnd.TIMEOUT, r.evaluate(Decision.READY, 600000).end)
    }
    @Test fun noRestoreAfterDeadlineWhileYielded() {
        val r = run()
        r.evaluate(Decision.NATIVE_RESERVED, 10)
        assertEquals(RunEnd.TIMEOUT, r.evaluate(Decision.READY, 600000, true).end)
    }
    @Test fun unknownAndPermissionFailuresNeverRestore() {
        for (d in Decision.entries.filter { it != Decision.READY && it != Decision.NATIVE_RESERVED }) {
            val r = run()
            r.evaluate(Decision.NATIVE_RESERVED, 10)
            assertEquals(RunEnd.UNAVAILABLE, r.evaluate(d, 20, true).end)
            assertEquals(RunAction.NONE, r.evaluate(Decision.READY, 30, true).action)
        }
    }
    @Test fun restoreLimit() {
        val r = run()
        repeat(3) { i ->
            assertEquals(RunAction.YIELD, r.evaluate(Decision.NATIVE_RESERVED, i * 100L + 1).action)
            assertEquals(RunAction.RESTORE, r.evaluate(Decision.READY, i * 100L + 2, true).action)
        }
        r.evaluate(Decision.NATIVE_RESERVED, 401)
        assertEquals(RunEnd.RESTORE_LIMIT, r.evaluate(Decision.READY, 402, true).end)
    }
    @Test fun ownRemovalIsTerminalExceptForExpectedYieldCancellation() {
        val r = run()
        assertEquals(RunEnd.REMOVED, r.removed().end)
        assertEquals(RunAction.NONE, r.evaluate(Decision.READY, 100, true).action)
        val y = run()
        y.evaluate(Decision.NATIVE_RESERVED, 1)
        assertEquals(RunAction.NONE, y.removed().action)
        assertEquals(RunPhase.YIELDED, y.phase)
    }
    @Test fun negativeClockIsNotAllowed() {
        val r = run()
        assertEquals(RunEnd.TIMEOUT, r.evaluate(Decision.READY, -1, true).end)
    }
}
