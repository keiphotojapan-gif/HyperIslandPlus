package jp.keiphoto.hyperisland.core

import org.junit.Assert.*
import org.junit.Test

class LiveProfileTest {
    @Test fun everyValidConfigurationRoundTrips() {
        for (duration in IdleDuration.entries)
            for (icon in IdleIcon.entries)
                for (resume in listOf(false, true))
                    for (label in listOf("", "撮影中", "a|b", "📷"))
                        IdleSettings(duration, resume, icon, label).let {
                            assertEquals(it, LiveProfileCodec.decode(LiveProfileCodec.encode(it)))
                        }
    }
    @Test fun rejectsCorruptionAndUnknownVersions() {
        for (value in listOf(null, "", "2|TEN|CLASSIC|0|", "1|UNKNOWN|CLASSIC|0|",
            "1|TEN|UNKNOWN|0|", "1|TEN|CLASSIC|2|", "1|TEN|CLASSIC|0", "1|TEN|CLASSIC|0| a ",
            "1|TEN|CLASSIC|0|a\nb", "1|TEN|CLASSIC|0|abcdefghijklm"))
            assertNull(LiveProfileCodec.decode(value))
    }
    @Test fun slotKeysAreUniqueAndStable() {
        assertEquals(listOf("profile_slot_1", "profile_slot_2", "profile_slot_3"), ProfileSlot.entries.map { it.key })
    }
    @Test fun appliedProfileStillUsesExistingSessionPolicy() {
        val profile = IdleSettings(IdleDuration.THIRTY, true, IdleIcon.PULSE, "撮影中")
        val options = DisplayOptions.from(DisplayMode.ALWAYS_ON, LiveProfileCodec.decode(LiveProfileCodec.encode(profile))!!)
        val run = DisplayRun(options, 0)
        assertEquals(RunAction.YIELD, run.evaluate(Decision.NATIVE_RESERVED, 100).action)
        assertEquals(RunAction.NONE, run.evaluate(Decision.READY, 200).action)
        assertEquals(RunAction.RESTORE, run.evaluate(Decision.READY, 300, true).action)
        assertEquals("撮影中", run.options.label)
        assertEquals(RunEnd.TIMEOUT, run.evaluate(Decision.READY, 1800000).end)
    }
}
