package jp.keiphoto.hyperisland.ai

import org.junit.Assert.*
import org.junit.Test

class GeminiKeyFormatTest {
    @Test fun acceptsNewAuthorizationAndLegacySyntax() {
        assertTrue(GeminiKeyFormat.isValid("AQ." + "aB_0-z".repeat(8)))
        assertTrue(GeminiKeyFormat.isValid("AIza" + "x".repeat(35)))
    }
    @Test fun rejectsWrongProviderAndHeaderInjection() {
        assertFalse(GeminiKeyFormat.isValid("sk-or-v1-" + "x".repeat(64)))
        assertFalse(GeminiKeyFormat.isValid("AQ." + "x".repeat(48) + "\r\n"))
        assertFalse(GeminiKeyFormat.isValid("AQ." + "x".repeat(10) + "." + "y".repeat(30)))
        assertFalse(GeminiKeyFormat.isValid("AQ.short"))
        assertFalse(GeminiKeyFormat.isValid("AQ." + "x".repeat(257)))
    }
}
