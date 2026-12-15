package com.vancedplayer.app

import com.vancedplayer.app.ui.player.PlayerErrorKind
import com.vancedplayer.app.ui.player.PlayerErrors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerErrorsTest {
    @Test
    fun unknownErrorIsTreatedAsEmbedDisabled() {
        // YouTube hata 152'yi kütüphane UNKNOWN olarak bildirir.
        assertEquals(PlayerErrorKind.EMBED_DISABLED, PlayerErrors.classify("UNKNOWN"))
        assertEquals(PlayerErrorKind.EMBED_DISABLED, PlayerErrors.classify("VIDEO_NOT_PLAYABLE_IN_EMBEDDED_PLAYER"))
    }

    @Test
    fun notFoundAndPlayerErrors() {
        assertEquals(PlayerErrorKind.NOT_FOUND, PlayerErrors.classify("VIDEO_NOT_FOUND"))
        assertEquals(PlayerErrorKind.PLAYER, PlayerErrors.classify("HTML_5_PLAYER"))
        assertEquals(PlayerErrorKind.PLAYER, PlayerErrors.classify("INVALID_PARAMETER_IN_REQUEST"))
        assertEquals(PlayerErrorKind.UNKNOWN, PlayerErrors.classify("BAMBASKA"))
    }

    @Test
    fun offlineIsNetworkError() {
        assertEquals(PlayerErrorKind.NETWORK, PlayerErrors.classify("UNKNOWN", online = false))
    }

    @Test
    fun messageDoesNotLeakEnumName() {
        val info = PlayerErrors.info("UNKNOWN")
        assertFalse(info.message.contains("UNKNOWN"))
        assertTrue(info.canOpenOnYouTube)
        assertFalse(PlayerErrors.info("VIDEO_NOT_FOUND").canOpenOnYouTube)
    }

    @Test
    fun watchUrlIsOfficial() {
        assertEquals("https://www.youtube.com/watch?v=abc123", PlayerErrors.watchUrl("abc123"))
    }

    @Test
    fun autoSkipStopsAfterThreeConsecutiveErrors() {
        assertTrue(PlayerErrors.shouldAutoSkip(autoplay = true, consecutiveErrors = 1, hasNext = true))
        assertTrue(PlayerErrors.shouldAutoSkip(autoplay = true, consecutiveErrors = 2, hasNext = true))
        assertFalse(PlayerErrors.shouldAutoSkip(autoplay = true, consecutiveErrors = 3, hasNext = true))
        assertFalse(PlayerErrors.shouldAutoSkip(autoplay = false, consecutiveErrors = 1, hasNext = true))
        assertFalse(PlayerErrors.shouldAutoSkip(autoplay = true, consecutiveErrors = 1, hasNext = false))
    }

    @Test
    fun nextVideoSkipsCurrentAndFailed() {
        val list = listOf("a", "b", "c", "d")
        assertEquals("c", PlayerErrors.nextVideoId(list, current = "a", failed = setOf("b")))
        assertEquals("a", PlayerErrors.nextVideoId(list, current = "b", failed = emptySet()))
        assertNull(PlayerErrors.nextVideoId(list, current = "a", failed = setOf("b", "c", "d")))
        assertNull(PlayerErrors.nextVideoId(emptyList(), current = "a", failed = emptySet()))
    }
}
