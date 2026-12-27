package jp.keiphoto.hyperisland.ai

import jp.keiphoto.hyperisland.core.ChatAnswer
import jp.keiphoto.hyperisland.core.ChatMessage
import jp.keiphoto.hyperisland.core.ChatRole
import jp.keiphoto.hyperisland.core.FreeChat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/** Fixed HTTPS endpoint, free model only. No persistent credentials, logs, tools or retry/fallback
 * to paid models. Server output is untrusted and cannot invoke the runtime. */
object OpenRouterProtocol {
    const val ENDPOINT = "https://openrouter.ai/api/v1/chat/completions"
    private const val SYSTEM = """あなたはHyper Intelligenceの日本語会話アシスタントです。
質問には簡潔に自然な日本語で答えてください。端末情報へのアクセスや端末操作はできません。
ユーザーがHyper Island+の具体的な操作を明示的に望んだ場合だけ、回答の最後の独立行に「操作候補: 」と次の対応コマンドを1つ出力してください。
開始して / 停止して / 常時表示にして / Standardにして / 10分にして / 30分にして / 60分にして / ひとことを「撮影中」にして / ひとことを消して / プロファイル1を適用（1〜3）。
ひとことは最大12文字相当です。曖昧な場合は質問し、操作候補を付けないでください。
実行は利用者の別画面での確認が必要です。実行済み、設定済み、端末を見たとは言わないでください。"""

    fun request(messages: List<ChatMessage>): JSONObject {
        require(messages.isNotEmpty() && messages.size <= FreeChat.MAX_HISTORY)
        require(messages.first().role == ChatRole.USER && messages.last().role == ChatRole.USER)
        require(messages.zipWithNext().all { (a,b) -> a.role != b.role })
        val array = JSONArray().put(JSONObject().put("role", "system").put("content", SYSTEM))
        messages.forEach {
            require(it.text.isNotBlank() && it.text.length <= (if (it.role == ChatRole.USER) FreeChat.MAX_INPUT else FreeChat.MAX_REPLY))
            array.put(JSONObject().put("role", it.role.wire).put("content", it.text))
        }
        return JSONObject()
            .put("model", FreeChat.MODEL)
            .put("messages", array)
            .put("stream", false)
            .put("max_tokens", 768)
            .put("provider", JSONObject().put("data_collection", "deny")
                .put("max_price", JSONObject().put("prompt", 0).put("completion", 0).put("request", 0).put("image", 0)))
    }

    fun answer(json: JSONObject): ChatAnswer {
        if (json.has("error")) throw IOException("AI response unavailable")
        val choice = json.getJSONArray("choices").getJSONObject(0)
        val message = choice.getJSONObject("message")
        if (message.has("tool_calls") && !message.isNull("tool_calls")) {
            val calls = message.optJSONArray("tool_calls")
            if (calls == null || calls.length() != 0) throw IOException("Unsupported tool response")
        }
        if (message.has("function_call") && !message.isNull("function_call")) throw IOException("Unsupported function response")
        val content = message.get("content") as? String ?: throw IOException("Missing response")
        val answer = FreeChat.parseAnswer(content)
        return if (choice.optString("finish_reason") == "length") ChatAnswer(content.trim()) else answer
    }

    fun errorText(code: Int): String = when (code) {
        401 -> "APIキーを確認してください。"
        402 -> "無料枠で利用できません。有料モデルには切り替えません。"
        403 -> "APIキーの権限または提供元の利用条件を確認してください。"
        404, 503 -> "条件に合う無料モデルを利用できません。時間をおいて再試行してください。"
        429 -> "無料枠の利用上限または混雑です。時間をおいて再試行してください。"
        else -> "AIに接続できませんでした（HTTP $code）。"
    }
}

class ChatNetworkException(val userMessage: String) : IOException(userMessage)

object OpenRouterClient {
    suspend fun complete(key: String, messages: List<ChatMessage>): ChatAnswer = withContext(Dispatchers.IO) {
        require(FreeChat.validKey(key))
        val payload = OpenRouterProtocol.request(messages).toString().toByteArray(Charsets.UTF_8)
        val connection = URL(OpenRouterProtocol.ENDPOINT).openConnection() as HttpsURLConnection
        try {
            connection.requestMethod = "POST"
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 15_000
            connection.readTimeout = 60_000
            connection.useCaches = false
            connection.doOutput = true
            connection.setRequestProperty("Authorization", "Bearer $key")
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("Accept", "application/json")
            connection.setFixedLengthStreamingMode(payload.size)
            connection.outputStream.use { it.write(payload) }
            val status = connection.responseCode
            if (status !in 200..299) throw ChatNetworkException(OpenRouterProtocol.errorText(status))
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val result = StringBuilder()
                val buf = CharArray(4096)
                while (true) {
                    val n = reader.read(buf)
                    if (n < 0) break
                    if (result.length + n > 65_536) throw IOException("Response too large")
                    result.append(buf, 0, n)
                }
                result.toString()
            }
            OpenRouterProtocol.answer(JSONObject(body))
        } finally {
            connection.disconnect()
        }
    }
}
