package com.vancedplayer.app.ui.player

/** Oynatıcı hata türleri. Saf Kotlin: Android sınıfı gerektirmez, birim testlidir. */
enum class PlayerErrorKind { NOT_FOUND, EMBED_DISABLED, NETWORK, PLAYER, UNKNOWN }

data class PlayerErrorInfo(val kind: PlayerErrorKind, val message: String) {
    /** "YouTube'da aç" düğmesi anlamlı mı (video bulunamadıysa değil). */
    val canOpenOnYouTube: Boolean get() = kind != PlayerErrorKind.NOT_FOUND
}

object PlayerErrors {
    /** Üst üste bu kadar hatadan sonra otomatik geçiş durur (sonsuz hata döngüsünü önler). */
    const val MAX_CONSECUTIVE = 3

    /** Otomatik "sonraki videoya geç" geri sayımı (saniye). */
    const val AUTO_SKIP_SECONDS = 3

    /**
     * [errorName]: android-youtube-player `PlayerError.name`. Kütüphane YouTube'un 152 kodunu tanımaz ve
     * UNKNOWN bildirir; bu da neredeyse her zaman "sahibi gömülü oynatmayı kapatmış" demektir.
     */
    fun classify(errorName: String, online: Boolean = true): PlayerErrorKind = when {
        !online -> PlayerErrorKind.NETWORK
        errorName == "VIDEO_NOT_FOUND" -> PlayerErrorKind.NOT_FOUND
        errorName == "VIDEO_NOT_PLAYABLE_IN_EMBEDDED_PLAYER" -> PlayerErrorKind.EMBED_DISABLED
        errorName == "UNKNOWN" -> PlayerErrorKind.EMBED_DISABLED
        errorName == "HTML_5_PLAYER" || errorName == "INVALID_PARAMETER_IN_REQUEST" -> PlayerErrorKind.PLAYER
        else -> PlayerErrorKind.UNKNOWN
    }

    fun message(kind: PlayerErrorKind): String = when (kind) {
        PlayerErrorKind.NOT_FOUND -> "Bu video bulunamadı. Kaldırılmış ya da gizli olabilir."
        PlayerErrorKind.EMBED_DISABLED ->
            "Video sahibi bu videonun uygulamalarda oynatılmasına izin vermiyor. Videoyu YouTube'da açabilirsiniz."
        PlayerErrorKind.NETWORK -> "İnternet bağlantısı yok. Bağlantınızı kontrol edip tekrar deneyin."
        PlayerErrorKind.PLAYER -> "Oynatıcı bu videoyu açamadı. Daha sonra tekrar deneyin."
        PlayerErrorKind.UNKNOWN -> "Video oynatılamadı. Videoyu YouTube'da açmayı deneyin."
    }

    fun info(errorName: String, online: Boolean = true): PlayerErrorInfo {
        val kind = classify(errorName, online)
        return PlayerErrorInfo(kind, message(kind))
    }

    fun watchUrl(videoId: String): String = "https://www.youtube.com/watch?v=$videoId"

    /** Hata sonrası otomatik sonraki videoya geçilsin mi? [consecutiveErrors] güncel hatayı da sayar. */
    fun shouldAutoSkip(autoplay: Boolean, consecutiveErrors: Int, hasNext: Boolean): Boolean =
        autoplay && hasNext && consecutiveErrors < MAX_CONSECUTIVE

    /** Sıradaki video: geçerli ve daha önce hata vermiş olanlar hariç ilk aday. */
    fun nextVideoId(candidates: List<String>, current: String, failed: Set<String>): String? =
        candidates.firstOrNull { it != current && it !in failed }
}
