package jp.keiphoto.hyperisland.ai

import jp.keiphoto.hyperisland.core.ChatMessage
import jp.keiphoto.hyperisland.core.ChatRole
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class OpenRouterProtocolTest {
    @Test fun requestHasOnlyFreeRouteAndZeroPriceCaps() {
        val body = OpenRouterProtocol.request(listOf(ChatMessage(ChatRole.USER, "こんにちは")))
        assertEquals("openrouter/free", body.getString("model"))
        assertFalse(body.has("models"))
        assertFalse(body.has("tools"))
        assertFalse(body.has("plugins"))
        assertFalse(body.getBoolean("stream"))
        val provider = body.getJSONObject("provider")
        assertEquals("deny", provider.getString("data_collection"))
        val price = provider.getJSONObject("max_price")
        for (field in listOf("prompt", "completion", "request", "image")) assertEquals(0, price.getInt(field))
        assertEquals("こんにちは", body.getJSONArray("messages").getJSONObject(1).getString("content"))
    }
    @Test fun parsesTextAndValidProposalWithoutExecuting() {
        val body = JSONObject("""{"choices":[{"message":{"content":"確認してください。\n操作候補: 30分にして"}}]}""")
        val answer = OpenRouterProtocol.answer(body)
        assertEquals("30分にして", answer.proposal)
        assertEquals("確認してください。", answer.text)
    }
    @Test(expected = java.io.IOException::class)
    fun refusesToolCalls() {
        OpenRouterProtocol.answer(JSONObject("""{"choices":[{"message":{"content":"hello","tool_calls":[{}]}}]}"""))
    }
    @Test fun truncatedResponseCannotProposeAnAction() {
        val body = JSONObject("""{"choices":[{"finish_reason":"length","message":{"content":"操作候補: 開始して","tool_calls":[]}}]}""")
        assertNull(OpenRouterProtocol.answer(body).proposal)
    }
    @Test fun quotaErrorDoesNotSuggestPaidFallback() {
        assertTrue(OpenRouterProtocol.errorText(402).contains("切り替えません"))
        assertTrue(OpenRouterProtocol.errorText(429).contains("無料枠"))
    }
}
