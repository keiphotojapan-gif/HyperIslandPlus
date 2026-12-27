package jp.keiphoto.hyperisland.ai

import jp.keiphoto.hyperisland.core.ChatMessage
import jp.keiphoto.hyperisland.core.ChatRole
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class GeminiProtocolTest {
    @Test fun fixedModelAndNoPaidTools() {
        assertEquals("gemini-3.5-flash-lite", GeminiProtocol.MODEL)
        val body = GeminiProtocol.request(listOf(ChatMessage(ChatRole.USER,"質問"), ChatMessage(ChatRole.ASSISTANT,"回答"), ChatMessage(ChatRole.USER,"続き")))
        assertFalse(body.has("tools"))
        assertFalse(body.has("cachedContent"))
        assertEquals("model", body.getJSONArray("contents").getJSONObject(1).getString("role"))
        assertEquals(1024, body.getJSONObject("generationConfig").getInt("maxOutputTokens"))
    }
    @Test fun completeProposalIsOnlyText() {
        val body = JSONObject("""{"candidates":[{"finishReason":"STOP","content":{"parts":[{"thought":true,"text":"hidden"},{"text":"確認してください。\n操作候補: 30分にして"}]}}]}""")
        val result = GeminiProtocol.answer(body)
        assertEquals("確認してください。", result.text)
        assertEquals("30分にして",result.proposal)
    }
    @Test fun truncatedCannotProposeAction() {
        val body = JSONObject("""{"candidates":[{"finishReason":"MAX_TOKENS","content":{"parts":[{"text":"操作候補: 開始して"}]}}]}""")
        assertNull(GeminiProtocol.answer(body).proposal)
    }
    @Test(expected = java.io.IOException::class)
    fun rejectsFunctionResponse() {
        GeminiProtocol.answer(JSONObject("""{"candidates":[{"finishReason":"STOP","content":{"parts":[{"functionCall":{}}]}}]}"""))
    }
}
