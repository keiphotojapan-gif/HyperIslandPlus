import jp.keiphoto.hyperisland.core.*
fun main() {
    val good = IslandInputs(CapabilityProfile(true, 3, FocusAccess.GRANTED, true), true, Conflict.CLEAR, true)
    val cases = listOf(
        good to Decision.READY,
        good.copy(capability=good.capability.copy(vendorSupported=false)) to Decision.UNSUPPORTED,
        good.copy(capability=good.capability.copy(protocol=2)) to Decision.UNSUPPORTED,
        good.copy(capability=good.capability.copy(focus=FocusAccess.DENIED)) to Decision.FOCUS_DENIED,
        good.copy(capability=good.capability.copy(focus=FocusAccess.UNKNOWN)) to Decision.FOCUS_UNKNOWN,
        good.copy(capability=good.capability.copy(notifications=false)) to Decision.NOTIFICATIONS_OFF,
        good.copy(observerConnected=false) to Decision.OBSERVER_UNAVAILABLE,
        good.copy(conflict=Conflict.RESERVED) to Decision.NATIVE_RESERVED,
        good.copy(conflict=Conflict.UNKNOWN) to Decision.NATIVE_UNKNOWN,
        good.copy(screenAvailable=false) to Decision.SCREEN_UNAVAILABLE
    )
    cases.forEach { (input, expected) -> check(IslandCoordinator.decide(input)==expected) { "$input -> expected $expected" } }
    val boundaries = listOf(
        ProbePolicy.canContinue(Decision.READY, 0, false),
        ProbePolicy.canContinue(Decision.READY, 59999, false),
        !ProbePolicy.canContinue(Decision.READY, 60000, false),
        !ProbePolicy.canContinue(Decision.READY, -1, false),
        !ProbePolicy.canContinue(Decision.READY, 1, true),
        !ProbePolicy.canContinue(Decision.NATIVE_RESERVED, 1, false),
        !ProbePolicy.canContinue(Decision.NATIVE_UNKNOWN, 1, false),
        !ProbePolicy.canContinue(Decision.FOCUS_DENIED, 1, false),
        !ProbePolicy.canContinue(Decision.OBSERVER_UNAVAILABLE, 1, false)
    )
    check(boundaries.all { it })
    println("PASS: ${cases.size} arbitration cases + ${boundaries.size} timeout/stop cases = ${cases.size+boundaries.size} checks")
}
