package jp.keiphoto.hyperisland.core

import org.junit.Assert.*
import org.junit.Test

class FreeChatTest {
    @Test fun historyKeepsRecentCompleteTurnsAndCurrentInput() {
        val history = (1..8).flatMap { listOf(ChatMessage(ChatRole.USER, "u$it"), ChatMessage(ChatRole.ASSISTANT, "a$it")) }
        val result = FreeChat.requestHistory(history, "次")
        assertEquals(7, result.size)
        assertEquals("u6", result.first().text)
        assertEquals(ChatMessage(ChatRole.USER, "次"), result.last())
    }
    @Test fun normalAnswerHasNoProposal() {
        assertEquals(ChatAnswer("こんにちは"), FreeChat.parseAnswer("こんにちは"))
    }
    @Test fun proposalNeedsValidSingleFinalCommand() {
        assertEquals(ChatAnswer("確認してください。", "30分にして"),
            FreeChat.parseAnswer("確認してください。\n操作候補: 30分にして"))
        assertNull(FreeChat.parseAnswer("操作候補: 開始して\n説明").proposal)
        assertNull(FreeChat.parseAnswer("操作候補: 開始してから停止して").proposal)
        assertNull(FreeChat.parseAnswer("操作候補: 端末を初期化して").proposal)
        assertNull(FreeChat.parseAnswer("操作候補: 状態を教えて").proposal)
    }
    @Test fun rejectsInvalidKeyAndHeaderInjection() {
        assertTrue(FreeChat.validKey("sk-or-v1-" + "a".repeat(64)))
        assertFalse(FreeChat.validKey("sk-or-v1-" + "a".repeat(64) + "\r\nX: test"))
        assertFalse(FreeChat.validKey(""))
    }
    @Test(expected = IllegalArgumentException::class)
    fun refusesOversizedInput() { FreeChat.requestHistory(emptyList(), "a".repeat(1001)) }
    @Test(expected = IllegalArgumentException::class)
    fun refusesOversizedResponse() { FreeChat.parseAnswer("a".repeat(4001)) }
}
