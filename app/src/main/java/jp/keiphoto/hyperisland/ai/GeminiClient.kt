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

object GeminiProtocol {
    const val MODEL = "gemini-3.5-flash-lite"
    const val ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"
    private const val SYSTEM = """あなたはHyper Intelligence。質問に簡潔で自然な日本語で答えます。
端末の写真、連絡先、メッセージ、現在地、最新の検索結果へのアクセスはありません。知っているふりをしないでください。
利用者がHyper Island+の操作を明示的に求めた場合だけ、最終行に「操作候補: 」と次の対応命令を1つ書いてください。
開始して / 停止して / 常時表示にして / Standardにして / 10分にして / 30分にして / 60分にして / ひとことを「撮影中」にして / ひとことを消して / プロファイル1を適用（1〜3）。
曖昧な場合は確認し、操作候補は付けないでください。実行には利用者による確認が必要です。実行済みとは言わないでください。"""

    fun request(messages: List<ChatMessage>): JSONObject {
        require(messages.isNotEmpty() && messages.size <= FreeChat.MAX_HISTORY)
        require(messages.first().role == ChatRole.USER && messages.last().role == ChatRole.USER)
        require(messages.zipWithNext().all { (a,b) -> a.role != b.role })
        val contents = JSONArray()
        messages.forEach { m ->
            require(m.text.isNotBlank() && m.text.length <= (if (m.role == ChatRole.USER) FreeChat.MAX_INPUT else FreeChat.MAX_REPLY))
            contents.put(JSONObject().put("role", if (m.role == ChatRole.USER) "user" else "model")
                .put("parts", JSONArray().put(JSONObject().put("text", m.text))))
        }
        return JSONObject().put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", SYSTEM))))
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("maxOutputTokens", 1024).put("candidateCount", 1))
    }

    fun answer(json: JSONObject): ChatAnswer {
        if (json.has("error")) throw IOException("Response unavailable")
        val candidate = json.optJSONArray("candidates")?.optJSONObject(0) ?: throw IOException("No answer")
        val reason = candidate.optString("finishReason")
        if (reason != "STOP" && reason != "MAX_TOKENS") throw IOException("Response stopped")
        val parts = candidate.optJSONObject("content")?.optJSONArray("parts") ?: throw IOException("No content")
        val text = buildString {
            for (i in 0 until parts.length()) {
                val part = parts.getJSONObject(i)
                if (part.has("functionCall") || part.has("executableCode") || part.has("codeExecutionResult"))
                    throw IOException("Unsupported tool response")
                if (!part.optBoolean("thought", false)) {
                    val value = part.opt("text") as? String
                    if (value != null) append(value)
                }
            }
        }.trim()
        val result = FreeChat.parseAnswer(text)
        return if (reason == "STOP") result else ChatAnswer(text)
    }

    fun errorText(code: Int) = when (code) {
        400, 401 -> "Gemini APIキーまたはリクエストを確認してください。"
        402, 403 -> "無料枠の対象プロジェクトとAPIキーの権限を確認してください。有料への切替は行いません。"
        404 -> "指定したGeminiモデルを利用できません。"
        429 -> "Geminiの利用上限または混雑です。自動再試行しません。"
        else -> "Geminiに接続できませんでした（HTTP $code）。"
    }
}

/** User-owned key, fixed model, no search/tools or paid model fallback.
 * Billing tier is controlled by the user's Google project, not this API. */
object GeminiClient {
    suspend fun complete(key: String, messages: List<ChatMessage>): ChatAnswer = withContext(Dispatchers.IO) {
        require(GeminiKeyFormat.isValid(key))
        val payload = GeminiProtocol.request(messages).toString().toByteArray(Charsets.UTF_8)
        val c = URL(GeminiProtocol.ENDPOINT).openConnection() as HttpsURLConnection
        try {
            c.requestMethod = "POST"
            c.instanceFollowRedirects = false
            c.connectTimeout = 15_000
            c.readTimeout = 60_000
            c.useCaches = false
            c.doOutput = true
            c.setRequestProperty("x-goog-api-key", key)
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            c.setRequestProperty("Accept", "application/json")
            c.setFixedLengthStreamingMode(payload.size)
            c.outputStream.use { it.write(payload) }
            val status = c.responseCode
            if (status !in 200..299) throw ChatNetworkException(GeminiProtocol.errorText(status))
            val body = c.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val result = StringBuilder()
                val buffer = CharArray(4096)
                while (true) {
                    val n = reader.read(buffer)
                    if (n < 0) break
                    if (result.length + n > 65_536) throw IOException("Response too large")
                    result.append(buffer, 0, n)
                }
                result.toString()
            }
            GeminiProtocol.answer(JSONObject(body))
        } finally { c.disconnect() }
    }
}
