package jp.keiphoto.hyperisland.platform

import androidx.test.platform.app.InstrumentationRegistry
import jp.keiphoto.hyperisland.core.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/** Restore the original local settings and slot contents even if a test fails. */
class LiveProfileStoreTest {
    private val store get() = ProbeStore(InstrumentationRegistry.getInstrumentation().targetContext.applicationContext)

    private suspend fun configure(value: IdleSettings) {
        store.saveIdleDuration(value.duration)
        store.saveIdleIcon(value.icon)
        store.saveAutoResume(value.autoResume)
        store.saveIdleLabel(value.label)
    }

    @Test fun saveApplyOverwriteDeleteAndModeIsolation() = runBlocking {
        val previousMode = store.displayMode.first()
        val previousSettings = store.idleSettings.first()
        val previousProfiles = store.profiles.first()
        val slot = ProfileSlot.FIRST
        try {
            store.saveMode(DisplayMode.ALWAYS_ON)
            store.deleteProfile(slot)
            val one = IdleSettings(IdleDuration.THIRTY, true, IdleIcon.PULSE, "撮影中")
            val two = IdleSettings(IdleDuration.TEN, false, IdleIcon.ORBIT, "")
            configure(one)
            store.saveProfile(slot)
            configure(two)
            assertEquals(one, store.profiles.first()[slot])
            assertTrue(runCatching { store.saveProfile(slot) }.isFailure)
            store.applyProfile(slot)
            assertEquals(one, store.idleSettings.first())
            configure(two)
            store.saveProfile(slot, overwrite = true)
            configure(one)
            store.applyProfile(slot)
            assertEquals(two, store.idleSettings.first())
            store.saveMode(DisplayMode.STANDARD)
            assertTrue(runCatching { store.applyProfile(slot) }.isFailure)
            assertEquals(DisplayMode.STANDARD, store.displayMode.first())
            store.saveMode(DisplayMode.ALWAYS_ON)
            store.deleteProfile(slot)
            assertFalse(store.profiles.first().containsKey(slot))
            assertEquals(two, store.idleSettings.first())
        } finally {
            store.saveMode(DisplayMode.ALWAYS_ON)
            store.deleteProfile(slot)
            previousProfiles[slot]?.let { configure(it); store.saveProfile(slot) }
            configure(previousSettings)
            store.saveMode(previousMode)
        }
    }
}
