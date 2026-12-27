package jp.keiphoto.hyperisland.core

import org.junit.Assert.assertEquals
import org.junit.Test

class NativeConflictGuardTest {
    @Test fun activeAudioWithoutSessionReserves() {
        assertEquals(ConflictReason.AUDIO_ACTIVE, MediaReservationPolicy.evaluate(true, false, emptyList()).reason)
    }
    @Test fun retainedMediaCardReservesWithoutPlayback() {
        assertEquals(ConflictReason.MEDIA_NOTIFICATION, MediaReservationPolicy.evaluate(false, true, emptyList()).reason)
    }
    @Test fun retainedPausedSessionReserves() {
        assertEquals(ConflictReason.MEDIA_SESSION, MediaReservationPolicy.evaluate(false, false, listOf(MediaEvidence.ACTIVE_OR_RETAINED)).reason)
    }
    @Test fun unknownSessionDoesNotClear() {
        assertEquals(Conflict.UNKNOWN, MediaReservationPolicy.evaluate(false, false, listOf(MediaEvidence.UNKNOWN)).conflict)
    }
    @Test fun knownSignalWinsOverUnknown() {
        assertEquals(Conflict.RESERVED, MediaReservationPolicy.evaluate(false, false, listOf(MediaEvidence.UNKNOWN, MediaEvidence.ACTIVE_OR_RETAINED)).conflict)
    }
    @Test fun absenceOfSignalsCanClear() {
        assertEquals(Conflict.CLEAR, MediaReservationPolicy.evaluate(false, false, listOf(MediaEvidence.NO_SIGNAL)).conflict)
    }
    @Test fun clearMustRemainStable() {
        val guard = NativeConflictGuard()
        assertEquals(ConflictReason.SETTLING, guard.evaluate(ConflictReport.clear(), 100).reason)
        assertEquals(Conflict.UNKNOWN, guard.evaluate(ConflictReport.clear(), 2099).conflict)
        assertEquals(Conflict.CLEAR, guard.evaluate(ConflictReport.clear(), 2100).conflict)
    }
    @Test fun anyNewReservationResetsStability() {
        val guard = NativeConflictGuard()
        guard.evaluate(ConflictReport.clear(), 0)
        assertEquals(Conflict.CLEAR, guard.evaluate(ConflictReport.clear(), 2000).conflict)
        assertEquals(Conflict.RESERVED, guard.evaluate(ConflictReport.reserved(ConflictReason.NATIVE_FOCUS), 2001).conflict)
        assertEquals(Conflict.UNKNOWN, guard.evaluate(ConflictReport.clear(), 2002).conflict)
        assertEquals(Conflict.CLEAR, guard.evaluate(ConflictReport.clear(), 4002).conflict)
    }
    @Test fun unknownOrClockRollbackResetsStability() {
        val guard = NativeConflictGuard()
        guard.evaluate(ConflictReport.clear(), 5000)
        guard.evaluate(ConflictReport.clear(), 7000)
        assertEquals(Conflict.UNKNOWN, guard.evaluate(ConflictReport.clear(), 10).conflict)
        guard.evaluate(ConflictReport.unknown(), 20)
        assertEquals(Conflict.UNKNOWN, guard.evaluate(ConflictReport.clear(), 30).conflict)
        assertEquals(Conflict.CLEAR, guard.evaluate(ConflictReport.clear(), 2030).conflict)
    }
}
