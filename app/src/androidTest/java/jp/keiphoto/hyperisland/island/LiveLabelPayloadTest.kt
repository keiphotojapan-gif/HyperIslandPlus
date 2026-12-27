package jp.keiphoto.hyperisland.island

import androidx.test.platform.app.InstrumentationRegistry
import jp.keiphoto.hyperisland.core.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class LiveLabelPayloadTest {
    private val engine get() = FocusNotificationEngine(InstrumentationRegistry.getInstrumentation().targetContext)
    private fun param(options: DisplayOptions, remaining: Int = options.durationSeconds) =
        JSONObject(engine.payload(options, remaining)).getJSONObject("param_v2")
    private fun title(p: JSONObject) = p.getJSONObject("param_island").getJSONObject("bigIslandArea")
        .getJSONObject("imageTextInfoLeft").getJSONObject("textInfo").getString("title")

    @Test fun standardAndBlankLabelKeepPreviousPayload() {
        val standard = param(DisplayOptions.from(DisplayMode.STANDARD, IdleSettings(label = "撮影中")))
        assertEquals("TEST", title(standard))
        assertEquals("純正表示テスト", standard.getJSONObject("baseInfo").getString("content"))
        assertFalse(standard.getBoolean("updatable"))
        val idle = param(DisplayOptions.from(DisplayMode.ALWAYS_ON))
        assertEquals("待機", title(idle))
        assertEquals("待機表示試験", idle.getJSONObject("baseInfo").getString("content"))
        assertEquals(600, idle.getJSONObject("param_island").getInt("islandTimeout"))
    }

    @Test fun customLabelOnlyChangesTextFields() {
        val base = param(DisplayOptions.from(DisplayMode.ALWAYS_ON, IdleSettings(autoResume = true)), 359)
        val text = "撮影\"中"
        val custom = param(DisplayOptions.from(DisplayMode.ALWAYS_ON, IdleSettings(autoResume = true, label = text)), 359)
        assertEquals(text, title(custom))
        assertEquals(text, custom.getJSONObject("baseInfo").getString("content"))
        custom.getJSONObject("param_island").getJSONObject("bigIslandArea").getJSONObject("imageTextInfoLeft")
            .getJSONObject("textInfo").put("title", "待機")
        custom.getJSONObject("baseInfo").put("content", "待機表示試験")
        assertEquals(base.toString(), custom.toString())
    }
}
