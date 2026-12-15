# --- android-youtube-player (resmi IFrame oynatıcı sarmalayıcısı; WebView JS köprüsü ad bazlıdır)
-keep class com.pierfrancescosoffritti.androidyoutubeplayer.** { *; }
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# --- Room (üretilen sınıflar ve varlıklar)
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface *
-keepclassmembers @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# --- Coil
-dontwarn coil.**
-keep class coil.** { *; }
-dontwarn okio.**
-dontwarn okhttp3.**

# --- Google Sign-In (play-services-auth) ve Tink (security-crypto)
-keep class com.google.android.gms.auth.api.signin.** { *; }
-dontwarn com.google.android.gms.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn com.google.crypto.tink.**

# --- Kotlin / Coroutines
-dontwarn kotlinx.coroutines.**
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
