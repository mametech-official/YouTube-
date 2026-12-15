package com.vancedplayer.app.data.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** Basit yerel ayarlar (SharedPreferences). */
class AppPrefs(context: Context) {
    private val appContext = context.applicationContext
    private val sp = appContext.getSharedPreferences("vp_prefs", Context.MODE_PRIVATE)

    /**
     * API anahtarı için şifreli depo (Android Keystore + EncryptedSharedPreferences). Şifreli depo
     * oluşturulamazsa (nadir cihaz/Keystore hatası) eski düz depo kullanılmaya devam eder; veri kaybolmaz.
     */
    private val secure: SharedPreferences = createSecurePrefs() ?: sp

    init {
        migrateApiKey()
    }

    private fun createSecurePrefs(): SharedPreferences? = try {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            appContext,
            "vp_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        null
    }

    /** Eski sürümde düz metin saklanan anahtarı şifreli depoya taşır ve düz kopyayı siler. */
    private fun migrateApiKey() {
        if (secure === sp || !sp.contains(KEY_API)) return
        val legacy = sp.getString(KEY_API, "").orEmpty()
        if (legacy.isNotBlank() && secure.getString(KEY_API, "").isNullOrBlank()) {
            secure.edit().putString(KEY_API, legacy).commit()
        }
        if (!secure.getString(KEY_API, "").isNullOrBlank() || legacy.isBlank()) {
            sp.edit().remove(KEY_API).commit()
        }
    }

    /** Kullanıcının kendi YouTube Data API v3 anahtarı. Boşsa örnek veri modu kullanılır. */
    var apiKey: String
        get() = secure.getString(KEY_API, "") ?: ""
        set(value) {
            secure.edit().putString(KEY_API, value.trim()).apply()
        }

    /** Anahtar olsa bile örnek verileri kullan (test modu). */
    var forceSample: Boolean
        get() = sp.getBoolean(KEY_FORCE_SAMPLE, false)
        set(value) {
            sp.edit().putBoolean(KEY_FORCE_SAMPLE, value).apply()
        }

    /** Video bitince / oynatılamazsa sıradaki önerilen videoya geç. */
    var autoplay: Boolean
        get() = sp.getBoolean(KEY_AUTOPLAY, true)
        set(value) {
            sp.edit().putBoolean(KEY_AUTOPLAY, value).apply()
        }

    /** Ana ekrana çıkınca küçük pencerede (PiP) oynat. */
    var pipEnabled: Boolean
        get() = sp.getBoolean(KEY_PIP, true)
        set(value) {
            sp.edit().putBoolean(KEY_PIP, value).apply()
        }

    /** Yerel profil adı (boşsa hesap eklenmemiş). Yalnızca bu telefonda saklanır. */
    var profileName: String
        get() = sp.getString(KEY_PROFILE_NAME, "") ?: ""
        set(value) {
            sp.edit().putString(KEY_PROFILE_NAME, value.trim()).apply()
        }

    var profileEmail: String
        get() = sp.getString(KEY_PROFILE_EMAIL, "") ?: ""
        set(value) {
            sp.edit().putString(KEY_PROFILE_EMAIL, value.trim()).apply()
        }

    /** Google ile giriş yapıldı mı (jeton saklanmaz; her seferinde Google'dan istenir). */
    var googleSignedIn: Boolean
        get() = sp.getBoolean(KEY_G_IN, false)
        set(value) {
            sp.edit().putBoolean(KEY_G_IN, value).apply()
        }

    var googleName: String
        get() = sp.getString(KEY_G_NAME, "") ?: ""
        set(value) {
            sp.edit().putString(KEY_G_NAME, value).apply()
        }

    private companion object {
        const val KEY_G_IN = "google_in"
        const val KEY_G_NAME = "google_name"
        const val KEY_API = "api_key"
        const val KEY_FORCE_SAMPLE = "force_sample"
        const val KEY_AUTOPLAY = "autoplay"
        const val KEY_PIP = "pip_enabled"
        const val KEY_PROFILE_NAME = "profile_name"
        const val KEY_PROFILE_EMAIL = "profile_email"
    }
}
