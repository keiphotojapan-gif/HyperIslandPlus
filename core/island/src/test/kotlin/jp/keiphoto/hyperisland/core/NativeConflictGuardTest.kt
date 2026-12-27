package jp.keiphoto.hyperisland.core

import org.junit.Assert.assertEquals
import org.junit.Test

class NativeConflictGuardTest {
    @Test fun activeAudioWithoutSessionReserves() {
        assertEquals(ConflictReason.AUDIO_ACTIVE, MediaReservationPolicy().evaluate(true, false, emptyList(), 0).reason)
    }
    @Test fun retainedNotificationExpiresWithoutNewEvent() {
        val policy = MediaReservationPolicy()
        assertEquals(Conflict.RESERVED, policy.evaluate(false, true, emptyList(), 100).conflict)
        assertEquals(Conflict.RESERVED, policy.evaluate(false, true, emptyList(), 3099).conflict)
        assertEquals(ConflictReason.MEDIA_IDLE, policy.evaluate(false, true, emptyList(), 3100).reason)
        assertEquals(Conflict.CLEAR, policy.evaluate(false, true, emptyList(), 9000).conflict)
    }
    @Test fun pausedOrStoppedSessionExpires() {
        val policy = MediaReservationPolicy()
        assertEquals(Conflict.RESERVED, policy.evaluate(false, true, listOf(MediaEvidence.INACTIVE), 0).conflict)
        assertEquals(Conflict.CLEAR, policy.evaluate(false, true, listOf(MediaEvidence.INACTIVE), 3000).conflict)
    }
    @Test fun activeSessionNeverExpiresEvenWithoutAudio() {
        val policy = MediaReservationPolicy()
        assertEquals(ConflictReason.MEDIA_SESSION, policy.evaluate(false, true, listOf(MediaEvidence.ACTIVE), 0).reason)
        assertEquals(Conflict.RESERVED, policy.evaluate(false, true, listOf(MediaEvidence.ACTIVE), 10000).conflict)
    }
    @Test fun unknownSessionDoesNotClear() {
        val policy = MediaReservationPolicy()
        assertEquals(Conflict.UNKNOWN, policy.evaluate(false, true, listOf(MediaEvidence.UNKNOWN), 0).conflict)
        assertEquals(Conflict.UNKNOWN, policy.evaluate(false, true, listOf(MediaEvidence.UNKNOWN), 9000).conflict)
    }
    @Test fun knownSignalWinsOverUnknown() {
        assertEquals(Conflict.RESERVED, MediaReservationPolicy().evaluate(false, false, listOf(MediaEvidence.UNKNOWN, MediaEvidence.ACTIVE), 0).conflict)
    }
    @Test fun absenceOfSignalsCanClear() {
        assertEquals(Conflict.CLEAR, MediaReservationPolicy().evaluate(false, false, listOf(MediaEvidence.NO_SIGNAL), 0).conflict)
    }
    @Test fun resumedPlaybackResetsRetainedGrace() {
        val policy = MediaReservationPolicy()
        policy.evaluate(false, true, emptyList(), 0)
        assertEquals(Conflict.CLEAR, policy.evaluate(false, true, emptyList(), 3000).conflict)
        assertEquals(Conflict.RESERVED, policy.evaluate(true, true, emptyList(), 3100).conflict)
        assertEquals(Conflict.RESERVED, policy.evaluate(false, true, emptyList(), 3200).conflict)
        assertEquals(Conflict.CLEAR, policy.evaluate(false, true, emptyList(), 6200).conflict)
    }
    @Test fun clearedCardStartsNewGraceWhenItReturns() {
        val policy = MediaReservationPolicy()
        policy.evaluate(false, true, emptyList(), 0)
        policy.evaluate(false, true, emptyList(), 3000)
        policy.evaluate(false, false, emptyList(), 3100)
        assertEquals(Conflict.RESERVED, policy.evaluate(false, true, emptyList(), 3200).conflict)
    }
    @Test fun clockRollbackDoesNotBypassGrace() {
        val policy = MediaReservationPolicy()
        policy.evaluate(false, true, emptyList(), 5000)
        assertEquals(Conflict.CLEAR, policy.evaluate(false, true, emptyList(), 8000).conflict)
        assertEquals(Conflict.RESERVED, policy.evaluate(false, true, emptyList(), 100).conflict)
    }
    @Test fun retainedMediaThenStableClearAllowsReady() {
        val policy = MediaReservationPolicy()
        val guard = NativeConflictGuard()
        fun at(now: Long) = guard.evaluate(policy.evaluate(false, true, emptyList(), now), now)
        assertEquals(Conflict.RESERVED, at(0).conflict)
        assertEquals(Conflict.UNKNOWN, at(3000).conflict)
        assertEquals(Conflict.UNKNOWN, at(4999).conflict)
        assertEquals(Conflict.CLEAR, at(5000).conflict)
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
