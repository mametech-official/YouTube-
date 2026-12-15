package com.vancedplayer.app

import com.vancedplayer.app.util.SecretMasker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecretMaskerTest {
    @Test
    fun urlKeyParameterIsMasked() {
        val out = SecretMasker.mask("java.io.FileNotFoundException: https://www.googleapis.com/youtube/v3/videos?part=snippet&key=AIzaSyA1234567890abcdefghijklmnop&id=x")
        assertFalse(out.contains("AIzaSyA1234567890"))
        assertTrue(out.contains("key=***"))
        assertTrue(out.contains("&id=x"))
    }

    @Test
    fun bareKeyAndBearerAreMasked() {
        assertEquals("anahtar AIza***", SecretMasker.mask("anahtar AIzaSyA1234567890abcdefghijklmnop"))
        assertEquals("Authorization: Bearer ***", SecretMasker.mask("Authorization: Bearer ya29.a0AfH6SMB-abc_DEF"))
    }

    @Test
    fun plainTextIsUntouched() {
        assertEquals("Merhaba dünya", SecretMasker.mask("Merhaba dünya"))
    }

    @Test
    fun maskKeyShowsOnlyEnds() {
        assertEquals("", SecretMasker.maskKey(" "))
        assertEquals("••••", SecretMasker.maskKey("abc"))
        assertEquals("AIza••••yz", SecretMasker.maskKey("AIzaSyA1234567890abcdefghijklmnopyz"))
    }
}
