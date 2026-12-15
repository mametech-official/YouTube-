package com.vancedplayer.app.util

/** Günlüklere ve hata mesajlarına API anahtarı / erişim jetonu sızmasın diye metni maskeler. */
object SecretMasker {
    private val queryParam = Regex("([?&](?:key|access_token)=)[^&\\s\"'<>]+", RegexOption.IGNORE_CASE)
    private val googleKey = Regex("AIza[0-9A-Za-z_\\-]{20,}")
    private val bearer = Regex("(Bearer\\s+)[A-Za-z0-9._~+/=_\\-]+", RegexOption.IGNORE_CASE)

    fun mask(text: String): String =
        text.replace(queryParam, "$1***")
            .replace(bearer, "$1***")
            .replace(googleKey, "AIza***")

    /** Ayarlarda göstermek için anahtarı kısaltır: ilk 4 ve son 2 karakter. */
    fun maskKey(key: String): String = when {
        key.isBlank() -> ""
        key.length <= 8 -> "••••"
        else -> key.take(4) + "••••" + key.takeLast(2)
    }
}
