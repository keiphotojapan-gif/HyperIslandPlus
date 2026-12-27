package jp.keiphoto.hyperisland.core
import org.junit.Assert.*
import org.junit.Test
class IslandCoordinatorTest {
    private val good = IslandInputs(CapabilityProfile(true, 3, FocusAccess.GRANTED, true), true, Conflict.CLEAR, true)
    @Test fun ready() { assertEquals(Decision.READY, IslandCoordinator.decide(good)) }
    @Test fun denied() { assertEquals(Decision.FOCUS_DENIED, IslandCoordinator.decide(good.copy(capability = good.capability.copy(focus = FocusAccess.DENIED)))) }
    @Test fun unknownPermission() { assertEquals(Decision.FOCUS_UNKNOWN, IslandCoordinator.decide(good.copy(capability = good.capability.copy(focus = FocusAccess.UNKNOWN)))) }
    @Test fun nonHyperOs() { assertEquals(Decision.UNSUPPORTED, IslandCoordinator.decide(good.copy(capability = good.capability.copy(vendorSupported = false)))) }
    @Test fun oldProtocol() { assertEquals(Decision.UNSUPPORTED, IslandCoordinator.decide(good.copy(capability = good.capability.copy(protocol = 2)))) }
    @Test fun disabledNotifications() { assertEquals(Decision.NOTIFICATIONS_OFF, IslandCoordinator.decide(good.copy(capability = good.capability.copy(notifications = false)))) }
    @Test fun mediaAndNativeReservation() { assertEquals(Decision.NATIVE_RESERVED, IslandCoordinator.decide(good.copy(conflict = Conflict.RESERVED))) }
    @Test fun unknownConflict() { assertEquals(Decision.NATIVE_UNKNOWN, IslandCoordinator.decide(good.copy(conflict = Conflict.UNKNOWN))) }
    @Test fun observerDisconnected() { assertEquals(Decision.OBSERVER_UNAVAILABLE, IslandCoordinator.decide(good.copy(observerConnected = false))) }
    @Test fun lockedOrScreenOff() { assertEquals(Decision.SCREEN_UNAVAILABLE, IslandCoordinator.decide(good.copy(screenAvailable = false))) }
    @Test fun finiteProbe() { assertTrue(ProbePolicy.canContinue(Decision.READY, 59999, false)); assertFalse(ProbePolicy.canContinue(Decision.READY, 60000, false)); assertFalse(ProbePolicy.canContinue(Decision.READY, 1, true)); assertFalse(ProbePolicy.canContinue(Decision.NATIVE_RESERVED, 1, false)); assertFalse(ProbePolicy.canContinue(Decision.READY, -1, false)) }
}
