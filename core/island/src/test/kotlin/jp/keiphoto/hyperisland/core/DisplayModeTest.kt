package jp.keiphoto.hyperisland.core

import org.junit.Assert.*
import org.junit.Test

class DisplayModeTest {
    @Test fun standardIsIdenticalToM0() {
        for (decision in Decision.entries) for (elapsed in listOf(-1L, 0L, 59999L, 60000L, 600000L)) for (stopped in listOf(false, true)) {
            assertEquals(ProbePolicy.canContinue(decision, elapsed, stopped), DisplayMode.STANDARD.canContinue(decision, elapsed, stopped))
        }
    }
    @Test fun extendedDurationIsFinite() {
        assertTrue(DisplayMode.ALWAYS_ON.canContinue(Decision.READY, 599999L, false))
        assertFalse(DisplayMode.ALWAYS_ON.canContinue(Decision.READY, 600000L, false))
        assertFalse(DisplayMode.ALWAYS_ON.canContinue(Decision.READY, -1L, false))
    }
    @Test fun allOriginalBlockingDecisionsStillBlock() {
        for (decision in Decision.entries.filter { it != Decision.READY }) {
            assertFalse(DisplayMode.ALWAYS_ON.canContinue(decision, 0L, false))
        }
        assertFalse(DisplayMode.ALWAYS_ON.canContinue(Decision.READY, 0L, true))
    }
}
