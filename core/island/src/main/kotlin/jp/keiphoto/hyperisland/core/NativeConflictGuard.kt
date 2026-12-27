package jp.keiphoto.hyperisland.core

/** Coarse diagnostic categories only: no package names, titles, or playback metadata. */
enum class ConflictReason {
    CLEAR, AUDIO_ACTIVE, CALL_OR_AUDIO_MODE, MEDIA_NOTIFICATION, MEDIA_SESSION,
    NATIVE_FOCUS, SYSTEM_EVENT, OBSERVATION_UNAVAILABLE, SETTLING, MEDIA_IDLE
}
data class ConflictReport(val conflict: Conflict, val reason: ConflictReason) {
    companion object {
        fun clear() = ConflictReport(Conflict.CLEAR, ConflictReason.CLEAR)
        fun reserved(reason: ConflictReason) = ConflictReport(Conflict.RESERVED, reason)
        fun unknown() = ConflictReport(Conflict.UNKNOWN, ConflictReason.OBSERVATION_UNAVAILABLE)
    }
}

/** Never immediately interpret a transient absence of evidence as a free island.
 *  A monotonic clock is injected by the platform. No automatic publication.
 */
class NativeConflictGuard {
    companion object { const val SETTLE_MS = 2000L }
    private var clearSince: Long? = null
    fun reset() { clearSince = null }
    fun evaluate(raw: ConflictReport, nowMs: Long): ConflictReport {
        if (raw.conflict != Conflict.CLEAR) {
            reset()
            return raw
        }
        val previous = clearSince
        if (previous == null || nowMs < previous) clearSince = nowMs
        return if (nowMs - requireNotNull(clearSince) >= SETTLE_MS) raw
        else ConflictReport(Conflict.UNKNOWN, ConflictReason.SETTLING)
    }
}

/** Retained media cards alone are not proof of an occupied native island.
 *  Reserve active playback and wait briefly after an inactive/retained signal.
 *  Explicit native Focus notifications are evaluated separately by the platform.
 */
enum class MediaEvidence { ACTIVE, INACTIVE, NO_SIGNAL, UNKNOWN }
class MediaReservationPolicy {
    companion object { const val RETAINED_GRACE_MS = 3000L }
    private var retainedSinceMs: Long? = null

    fun reset() { retainedSinceMs = null }

    fun evaluate(audioActive: Boolean, mediaNotification: Boolean, sessions: List<MediaEvidence>, nowMs: Long): ConflictReport {
        if (audioActive || sessions.any { it == MediaEvidence.ACTIVE }) {
            reset()
            return ConflictReport.reserved(if (audioActive) ConflictReason.AUDIO_ACTIVE else ConflictReason.MEDIA_SESSION)
        }
        if (sessions.any { it == MediaEvidence.UNKNOWN }) {
            reset()
            return ConflictReport.unknown()
        }
        if (!mediaNotification && sessions.none { it == MediaEvidence.INACTIVE }) {
            reset()
            return ConflictReport.clear()
        }
        val previous = retainedSinceMs
        if (previous == null || nowMs < previous) retainedSinceMs = nowMs
        return if (nowMs - requireNotNull(retainedSinceMs) < RETAINED_GRACE_MS)
            ConflictReport.reserved(ConflictReason.MEDIA_NOTIFICATION)
        else ConflictReport(Conflict.CLEAR, ConflictReason.MEDIA_IDLE)
    }
}
