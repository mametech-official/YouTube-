package com.vancedplayer.app.util

import com.vancedplayer.app.data.remote.ApiException

/** Kullanıcıya gösterilecek anlaşılır Türkçe hata metni (ham istisna mesajı / URL sızmaz). */
object ErrorText {
    const val GENERIC = "Beklenmeyen bir hata oluştu. Lütfen tekrar deneyin."

    fun of(e: Throwable): String =
        if (e is ApiException) SecretMasker.mask(e.message ?: GENERIC) else GENERIC
}
