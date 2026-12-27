package jp.keiphoto.hyperisland.ai

/** Syntax screening only. Google authenticates the key on the server.
 * Accept current AQ authorization keys and legacy restricted AIza keys.
 * Never accept whitespace or control characters in a request header. */
object GeminiKeyFormat {
    fun isValid(key: String): Boolean {
        if (key.length !in 20..256) return false
        val body = when {
            key.startsWith("AQ.") -> key.substring(3)
            key.startsWith("AIza") -> key.substring(4)
            else -> return false
        }
        return body.isNotEmpty() && body.all {
            it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == '-' || it == '_'
        }
    }
}
