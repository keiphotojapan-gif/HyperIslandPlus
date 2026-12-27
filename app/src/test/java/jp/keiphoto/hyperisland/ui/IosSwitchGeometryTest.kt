package jp.keiphoto.hyperisland.ui

import org.junit.Assert.*
import org.junit.Test

class IosSwitchGeometryTest {
    @Test fun restingThumbFitsBothEnds() {
        assertEquals(22f, IosSwitchGeometry.TRAVEL, 0.001f)
        assertEquals(63f, IosSwitchGeometry.INSET * 2 + IosSwitchGeometry.THUMB_WIDTH + IosSwitchGeometry.TRAVEL, 0.001f)
    }
    @Test fun dragsClampAndUseMidpoint() {
        assertEquals(0f, IosSwitchGeometry.dragFraction(.5f, -100f), .001f)
        assertEquals(1f, IosSwitchGeometry.dragFraction(.5f, 100f), .001f)
        assertFalse(IosSwitchGeometry.selected(.49f))
        assertTrue(IosSwitchGeometry.selected(.5f))
    }
    @Test fun tapIsNotNeededForDragAcrossTrack() {
        assertTrue(IosSwitchGeometry.selected(IosSwitchGeometry.dragFraction(0f, 16f)))
        assertFalse(IosSwitchGeometry.selected(IosSwitchGeometry.dragFraction(1f, -16f)))
    }
}
