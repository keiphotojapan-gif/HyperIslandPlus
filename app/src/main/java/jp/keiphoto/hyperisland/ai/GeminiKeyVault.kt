package jp.keiphoto.hyperisland.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import jp.keiphoto.hyperisland.core.FreeChat
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Personal BYOK. Android Keystore holds the non-exportable key; preferences contain ciphertext only.
 * This does not protect a credential on a compromised/unlocked rooted device. Never embed a shared key. */
class GeminiKeyVault(context: Context, namespace: String = "v1") {
    private val alias = "hyper_island_gemini_aes_$namespace"
    private val prefs = context.applicationContext.getSharedPreferences("gemini_credentials_$namespace", Context.MODE_PRIVATE)
    private fun store() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    private fun existing(): SecretKey? = store().getKey(alias, null) as? SecretKey
    private fun encryptionKey(): SecretKey = existing() ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
        init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).setRandomizedEncryptionRequired(true).build())
        generateKey()
    }
    fun load(): String? {
        val blob = prefs.getString("encrypted", null) ?: return null
        val bytes = Base64.decode(blob, Base64.NO_WRAP)
        require(bytes.size > 28)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, requireNotNull(existing()), GCMParameterSpec(128, bytes.copyOfRange(0,12)))
        cipher.updateAAD(AAD)
        val plain = cipher.doFinal(bytes.copyOfRange(12,bytes.size))
        return try { plain.toString(Charsets.UTF_8).takeIf(FreeChat::validKey) } finally { plain.fill(0) }
    }
    fun save(key: String) {
        require(FreeChat.validKey(key))
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, encryptionKey())
        cipher.updateAAD(AAD)
        require(cipher.iv.size == 12)
        val plain = key.toByteArray(Charsets.UTF_8)
        val encrypted = try { cipher.doFinal(plain) } finally { plain.fill(0) }
        check(prefs.edit().putString("encrypted", Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)).commit())
    }
    fun clear() {
        check(prefs.edit().remove("encrypted").commit())
        store().deleteEntry(alias)
    }
    companion object {
        private val AAD = "HyperIslandPlus:Gemini:v1".toByteArray(Charsets.UTF_8)
    }
}
