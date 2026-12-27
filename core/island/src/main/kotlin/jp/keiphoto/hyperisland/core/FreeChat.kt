package jp.keiphoto.hyperisland.core

enum class ChatRole(val wire: String) { USER("user"), ASSISTANT("assistant") }
data class ChatMessage(val role: ChatRole, val text: String)
data class ChatAnswer(val text: String, val proposal: String? = null)

object FreeChat {
    const val MODEL = "openrouter/free"
    const val MAX_INPUT = 1000
    const val MAX_REPLY = 4000
    const val MAX_HISTORY = 8
    const val PREFIX = "操作候補: "

    fun validKey(key: String): Boolean = key.length in 20..256 &&
        key.all { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == '-' || it == '_' }

    /** Keep complete turns, starting with a user message and ending with the current user input. */
    fun requestHistory(previous: List<ChatMessage>, input: String): List<ChatMessage> {
        require(input.isNotBlank() && input.length <= MAX_INPUT)
        val past = previous.takeLast(MAX_HISTORY - 2).dropWhile { it.role != ChatRole.USER }
        return past + ChatMessage(ChatRole.USER, input)
    }

    /** Untrusted model output never becomes an executable action. Only an explicit, valid final-line
     * proposal can be copied into the existing local confirmation screen. */
    fun parseAnswer(raw: String): ChatAnswer {
        val text = raw.trim()
        require(text.isNotEmpty() && text.length <= MAX_REPLY)
        val last = text.substringAfterLast('\n').trim()
        if (!last.startsWith(PREFIX)) return ChatAnswer(text)
        val candidate = last.removePrefix(PREFIX).trim()
        val command = AssistantParser.parse(candidate) ?: return ChatAnswer(text)
        if (command == AssistantCommand.Help || command == AssistantCommand.Status) return ChatAnswer(text)
        val body = text.substringBeforeLast('\n', "").trim().ifEmpty { "操作の候補を提案しました。" }
        return ChatAnswer(body, candidate)
    }
}
