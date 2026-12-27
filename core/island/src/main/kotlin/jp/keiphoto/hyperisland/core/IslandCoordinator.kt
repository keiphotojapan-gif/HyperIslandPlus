package jp.keiphoto.hyperisland.core

/** Android-independent fail-closed arbitration. No notification contents are needed. */
enum class FocusAccess { GRANTED, DENIED, UNKNOWN }
enum class Conflict { CLEAR, RESERVED, UNKNOWN }
enum class Decision { READY, UNSUPPORTED, FOCUS_DENIED, FOCUS_UNKNOWN, NOTIFICATIONS_OFF, OBSERVER_UNAVAILABLE, NATIVE_RESERVED, NATIVE_UNKNOWN, SCREEN_UNAVAILABLE }
data class CapabilityProfile(val vendorSupported: Boolean, val protocol: Int, val focus: FocusAccess, val notifications: Boolean)
data class IslandInputs(val capability: CapabilityProfile, val observerConnected: Boolean, val conflict: Conflict, val screenAvailable: Boolean)
object IslandCoordinator {
    fun decide(input: IslandInputs): Decision = with(input) {
        when {
            !capability.vendorSupported || capability.protocol < 3 -> Decision.UNSUPPORTED
            capability.focus == FocusAccess.DENIED -> Decision.FOCUS_DENIED
            capability.focus == FocusAccess.UNKNOWN -> Decision.FOCUS_UNKNOWN
            !capability.notifications -> Decision.NOTIFICATIONS_OFF
            !observerConnected -> Decision.OBSERVER_UNAVAILABLE
            !screenAvailable -> Decision.SCREEN_UNAVAILABLE
            conflict == Conflict.RESERVED -> Decision.NATIVE_RESERVED
            conflict == Conflict.UNKNOWN -> Decision.NATIVE_UNKNOWN
            else -> Decision.READY
        }
    }
}
/** M0: a manually started, finite test. Never re-post automatically. */
object ProbePolicy {
    const val DURATION_SECONDS = 60
    fun canContinue(decision: Decision, elapsedMs: Long, userStopped: Boolean): Boolean =
        decision == Decision.READY && !userStopped && elapsedMs >= 0 && elapsedMs < DURATION_SECONDS * 1000L
}
