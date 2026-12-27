package jp.keiphoto.hyperisland.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import jp.keiphoto.hyperisland.core.ChatAnswer
import jp.keiphoto.hyperisland.core.ChatMessage
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Uses an injected fake, never network or a real API key. */
class FreeChatUiTest {
    @get:Rule val compose = createComposeRule()
    private val fakeKey = "sk-or-v1-" + "a".repeat(64)
    private fun send() = compose.onNode(hasText("送信") and hasClickAction())

    @Test fun explicitConsentAndValidKeyAreRequiredBeforeAnyRequest() {
        var calls = 0
        compose.setContent {
            HyperTheme(true) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    FreeChatPage({}, { _, _ -> calls++; ChatAnswer("回答") })
                }
            }
        }
        compose.onNodeWithTag("free_chat_input").performScrollTo().performTextInput("こんにちは")
        send().assertIsNotEnabled()
        compose.onNodeWithTag("free_chat_key").performScrollTo().performTextInput(fakeKey)
        send().assertIsNotEnabled()
        compose.runOnIdle { assertEquals(0, calls) }
        compose.onNodeWithTag("free_chat_consent").performScrollTo().performClick()
        send().performScrollTo().assertIsEnabled().performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("回答").fetchSemanticsNodes().size == 1 }
        compose.runOnIdle { assertEquals(1, calls) }
    }

    @Test fun conversationContextAndProposalTransferAreExplicit() {
        val requests = mutableListOf<List<ChatMessage>>()
        var candidate: String? = null
        compose.setContent {
            HyperTheme(false) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    FreeChatPage({ candidate = it }, { _, messages ->
                        requests += messages
                        if (requests.size == 1) ChatAnswer("こんにちは。")
                        else ChatAnswer("30分の操作を提案します。", "30分にして")
                    })
                }
            }
        }
        compose.onNodeWithTag("free_chat_key").performScrollTo().performTextInput(fakeKey)
        compose.onNodeWithTag("free_chat_consent").performScrollTo().performClick()
        compose.onNodeWithTag("free_chat_input").performScrollTo().performTextInput("こんにちは")
        send().performScrollTo().performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("こんにちは。").fetchSemanticsNodes().size == 1 }
        compose.onNodeWithTag("free_chat_input").performScrollTo().performTextInput("30分でお願い")
        send().performScrollTo().performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("AIの操作候補").fetchSemanticsNodes().size == 1 }
        compose.runOnIdle {
            assertEquals(2, requests.size)
            assertEquals(listOf("こんにちは", "こんにちは。", "30分でお願い"), requests.last().map { it.text })
            assertNull(candidate)
        }
        compose.onNode(hasText("操作画面で確認") and hasClickAction()).performScrollTo().performClick()
        compose.runOnIdle { assertEquals("30分にして", candidate) }
    }
}
