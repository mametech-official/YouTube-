package com.vancedplayer.app.data.remote

enum class ApiErrorKind { NETWORK, QUOTA, INVALID_KEY, AUTH, NOT_FOUND, COMMENTS_DISABLED, OTHER }

/** YouTube Data API hata sınıflandırması. Saf Kotlin (birim testli). */
object ApiErrors {
    private val keyProblemReasons = setOf(
        "keyInvalid", "accessNotConfigured", "ipRefererBlocked", "referrerBlocked", "forbidden"
    )

    fun classify(code: Int, reason: String?, message: String?): ApiErrorKind = when {
        reason == "quotaExceeded" || reason == "dailyLimitExceeded" || reason == "rateLimitExceeded" ->
            ApiErrorKind.QUOTA
        reason == "commentsDisabled" -> ApiErrorKind.COMMENTS_DISABLED
        code == 401 -> ApiErrorKind.AUTH
        reason == "keyInvalid" || (message != null && message.contains("API key", ignoreCase = true)) ->
            ApiErrorKind.INVALID_KEY
        code == 404 || reason == "notFound" || reason == "videoNotFound" || reason == "channelNotFound" ->
            ApiErrorKind.NOT_FOUND
        (code == 403 || code == 400) && reason in keyProblemReasons -> ApiErrorKind.INVALID_KEY
        else -> ApiErrorKind.OTHER
    }

    fun userMessage(code: Int, reason: String?, message: String?): String = when (classify(code, reason, message)) {
        ApiErrorKind.QUOTA -> "Günlük YouTube API kotası doldu. Yarın tekrar deneyin."
        ApiErrorKind.COMMENTS_DISABLED -> "Bu videoda yorumlar kapalı."
        ApiErrorKind.AUTH -> "Google oturumu geçersiz. Hesap sekmesinden tekrar giriş yapın."
        ApiErrorKind.INVALID_KEY -> "API anahtarı geçersiz veya kısıtlı. Anahtarı kontrol edin."
        ApiErrorKind.NOT_FOUND -> "İstenen içerik bulunamadı."
        ApiErrorKind.NETWORK -> NETWORK_MESSAGE
        ApiErrorKind.OTHER -> when {
            code == 403 -> "YouTube API erişimi reddedildi (403)${if (reason != null) ": $reason" else ""}."
            code == 400 && reason != null -> "İstek reddedildi: $reason"
            message != null -> "YouTube API hatası ($code): ${com.vancedplayer.app.util.SecretMasker.mask(message)}"
            else -> "YouTube API hatası ($code)."
        }
    }

    const val NETWORK_MESSAGE = "İnternet bağlantısı yok veya sunucuya ulaşılamadı. Bağlantınızı kontrol edip tekrar deneyin."
}
