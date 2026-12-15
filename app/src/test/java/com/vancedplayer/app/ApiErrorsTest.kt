package com.vancedplayer.app

import com.vancedplayer.app.data.remote.ApiErrorKind
import com.vancedplayer.app.data.remote.ApiErrors
import com.vancedplayer.app.data.remote.YouTubeApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiErrorsTest {
    @Test
    fun quotaIsDetected() {
        assertEquals(ApiErrorKind.QUOTA, ApiErrors.classify(403, "quotaExceeded", null))
        assertTrue(ApiErrors.userMessage(403, "quotaExceeded", null).contains("kota"))
    }

    @Test
    fun invalidKeyIsDetected() {
        assertEquals(ApiErrorKind.INVALID_KEY, ApiErrors.classify(400, "badRequest", "API key not valid. Please pass a valid API key."))
        assertEquals(ApiErrorKind.INVALID_KEY, ApiErrors.classify(400, "keyInvalid", null))
        assertEquals(ApiErrorKind.INVALID_KEY, ApiErrors.classify(403, "accessNotConfigured", null))
    }

    @Test
    fun authAndNotFound() {
        assertEquals(ApiErrorKind.AUTH, ApiErrors.classify(401, null, null))
        assertEquals(ApiErrorKind.NOT_FOUND, ApiErrors.classify(404, null, null))
        assertEquals(ApiErrorKind.COMMENTS_DISABLED, ApiErrors.classify(403, "commentsDisabled", null))
    }

    @Test
    fun otherErrorsKeepCodeAndReason() {
        assertEquals(ApiErrorKind.OTHER, ApiErrors.classify(400, "subscriptionDuplicate", null))
        assertTrue(ApiErrors.userMessage(400, "subscriptionDuplicate", null).contains("subscriptionDuplicate"))
        assertTrue(ApiErrors.userMessage(500, null, null).contains("500"))
    }

    @Test
    fun errorMessageDoesNotLeakApiKey() {
        val msg = ApiErrors.userMessage(500, null, "Failed at https://x/y?part=a&key=AIzaSyA1234567890abcdefghijklmnop")
        assertFalse(msg.contains("AIzaSyA1234567890"))
    }

    @Test
    fun nonEmbeddableVideosAreHidden() {
        assertFalse(YouTubeApi.isShownInList(false))
        assertTrue(YouTubeApi.isShownInList(true))
        assertTrue(YouTubeApi.isShownInList(null))
    }
}
