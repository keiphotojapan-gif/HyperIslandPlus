package jp.keiphoto.hyperisland.core

/** Coarse diagnostic categories only: no package names, titles, or playback metadata. */
enum class ConflictReason {
    CLEAR, AUDIO_ACTIVE, CALL_OR_AUDIO_MODE, MEDIA_NOTIFICATION, MEDIA_SESSION,
    NATIVE_FOCUS, SYSTEM_EVENT, OBSERVATION_UNAVAILABLE, SETTLING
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

/** A media notification or a retained paused session can still occupy the native island.
 *  Do not claim this means audio is playing; reserve it conservatively.
 */
enum class MediaEvidence { ACTIVE_OR_RETAINED, NO_SIGNAL, UNKNOWN }
object MediaReservationPolicy {
    fun evaluate(audioActive: Boolean, mediaNotification: Boolean, sessions: List<MediaEvidence>): ConflictReport = when {
        audioActive -> ConflictReport.reserved(ConflictReason.AUDIO_ACTIVE)
        mediaNotification -> ConflictReport.reserved(ConflictReason.MEDIA_NOTIFICATION)
        sessions.any { it == MediaEvidence.ACTIVE_OR_RETAINED } -> ConflictReport.reserved(ConflictReason.MEDIA_SESSION)
        sessions.any { it == MediaEvidence.UNKNOWN } -> ConflictReport.unknown()
        else -> ConflictReport.clear()
    }
}
