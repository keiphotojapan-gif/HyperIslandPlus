package jp.keiphoto.hyperisland.ai

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class GeminiKeyVaultTest {
    @Test fun encryptedKeySurvivesNewInstanceAndCanBeRemoved() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val namespace = "test_" + UUID.randomUUID().toString()
        val fakeKey = "AIza" + "a".repeat(35)
        val vault = GeminiKeyVault(context, namespace)
        try {
            assertNull(vault.load())
            vault.save(fakeKey)
            assertEquals(fakeKey, GeminiKeyVault(context, namespace).load())
            val stored = context.getSharedPreferences("gemini_credentials_$namespace", Context.MODE_PRIVATE)
                .getString("encrypted", null)
            assertNotNull(stored)
            assertFalse(stored!!.contains(fakeKey))
            vault.clear()
            assertNull(GeminiKeyVault(context, namespace).load())
        } finally { vault.clear() }
    }
}
