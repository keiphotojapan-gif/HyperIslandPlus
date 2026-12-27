package jp.keiphoto.hyperisland.island

import android.content.Intent
import androidx.test.platform.app.InstrumentationRegistry
import jp.keiphoto.hyperisland.IntelligencePopupActivity
import jp.keiphoto.hyperisland.MainActivity
import jp.keiphoto.hyperisland.core.DisplayMode
import org.junit.Assert.*
import org.junit.Test

class FocusLaunchIntentTest {
    private val engine get() = FocusNotificationEngine(InstrumentationRegistry.getInstrumentation().targetContext)

    @Test fun standardKeepsOriginalDestination() {
        assertEquals(MainActivity::class.java.name, engine.openIntent(DisplayMode.STANDARD).component?.className)
    }
    @Test fun alwaysOnUsesExplicitPopupActivity() {
        val intent = engine.openIntent(DisplayMode.ALWAYS_ON)
        assertEquals(IntelligencePopupActivity::class.java.name, intent.component?.className)
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_SINGLE_TOP != 0)
        assertNull(intent.data)
    }
}
