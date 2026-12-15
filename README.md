# Vanced Player – Aşama 10 (sürüm 1.4.0, versionCode 10)

Özgün ad ve tasarımla YouTube benzeri, koyu temalı Android video uygulaması (YouTube ile bağlantılı değildir).
Kotlin + Jetpack Compose + Material 3 + MVVM + Room. Yalnızca YouTube'un **resmi IFrame oynatıcısı** ve **YouTube Data API v3** kullanılır.

## Aşama 10 / v1.4.0'da yapılanlar
- **"Video kullanılamıyor / Hata kodu 152" düzeltmesi.** Video sahibi gömülü (uygulama içi) oynatmayı kapatmışsa YouTube 101/150/152 verir; kütüphane 152'yi `UNKNOWN` bildirir. Artık:
  - Tüm video listelerinde (ana sayfa, arama, kanal, abonelik akışı, önerilenler, içe aktarılanlar) `videos.list` çağrısına `part=status` eklenir ve `embeddable=false` videolar listeden çıkarılır (ek kota maliyeti yok: aynı çağrı).
  - Hata sınıflandırılır (bulunamadı / gömülü kapalı / ağ / oynatıcı / bilinmeyen) ve anlaşılır Türkçe mesaj gösterilir (`UNKNOWN` gibi teknik ad görünmez).
  - Hata ekranında **"YouTube'da aç"** ve **"Sonraki videoya geç"** düğmeleri; "Otomatik oynat" açıksa 3 sn geri sayımla sonraki önerilene geçilir. Üst üste 3 hatadan sonra otomatik geçiş durur.
  - Hata sonrası oynatıcı (WebView) bırakılır: yeniden deneme yok, yük/pil harcanmaz.
- **YouTube kurallarına uyum:** Arka planda oynatmayı sürdürmek için kullanılan yansıma (`enableBackgroundPlayback`) çağrısı ve "Arka planda oynat" ayarı **kaldırıldı**. Oynatıcı yalnızca uygulama görünürken (tam ekran, mini oynatıcı, PiP) oynar; ekran kapanınca/uygulamadan çıkınca duraklar. Medya bildirimi yalnızca uygulama görünürken vardır; bildirimden yalnızca duraklatılabilir, oynatma uygulama görünürken çalışır.
- **Otomatik oynat:** video bitince veya oynatılamayınca sıradaki önerilen video; oynatıcıda ve Ayarlar'da açılıp kapanır.
- **Uyku zamanlayıcısı:** oynatıcıda 15 / 30 / 60 dakika.
- **Güvenlik:** `allowBackup=false` + `dataExtractionRules`; API anahtarı `EncryptedSharedPreferences` (Android Keystore) içinde saklanır, eski düz kayıt ilk açılışta kullanıcı verisi kaybolmadan taşınıp silinir (şifreli depo kurulamazsa eski depoya geri dönülür). API anahtarı/jeton günlüklere ve hata mesajlarına yazılmaz (maskeleme). Ham istisna mesajı yerine anlaşılır Türkçe hata metni gösterilir.
- **API hataları türlenir:** ağ yok, kota doldu, geçersiz/kısıtlı anahtar, oturum, bulunamadı; her biri için Türkçe mesaj.
- **Kod:** 807 satırlık `PlayerHost.kt` parçalandı (`PlayerHost`, `MiniPlayerBar`, `PlayerControls`, `VideoInfoPanel`, `CommentsSection`, `PlayerErrorOverlay`); suspend bağlamlarında `CancellationException` yutulmaz.
- **R8/ProGuard:** release için Room, android-youtube-player, Coil, play-services-auth ve Tink kuralları.
- **Depo temizliği:** kökteki yanlış adlı/kopya `.kt`/`.xml` dosyaları kaldırıldı (gerçek kod `app/` içindedir). GitHub Actions artık depo kökünü doğrudan derler (ZIP gerekmez).
- **Testler:** hata sınıflandırma, otomatik geçiş sınırı, sıradaki video seçimi, API hata türleri, `embeddable` filtresi, anahtar maskeleme, uyku zamanlayıcısı.

## Bilinen sınırlar
- Sahibi gömülü oynatmayı kapatmış videolar uygulamada oynamaz (YouTube kuralı); bunlar listelerden elenir, elenmeyenler için "YouTube'da aç" düğmesi vardır. Kütüphane/geçmişe önceden kaydedilmiş böyle bir video hata ekranı gösterir.
- Arka planda oynatma yoktur (YouTube kurallarına aykırıdır). Premium özellikleri, reklam engelleme, akış çıkarma yoktur ve eklenmeyecektir.
- Bu sürümde YAPILMAYANLAR (sonraki aşamaya kaldı): sonsuz kaydırma (`pageToken`), Room'da API önbelleği + pull-to-refresh, kullanıcı oynatma listeleri, açık/sistem tema seçeneği, Baseline Profile, test modundaki Oyun/Haber/Spor kategorileri için örnek video ekleme (gömülebilir ve doğru kimlikli videoları doğrulayamadığım için eklenmedi).
- Kod geliştirme ortamında derlenemedi (Android SDK yok); yalnızca saf Kotlin dosyaları ve testleri bağımsız derlenip çalıştırıldı. Gerçek derleme GitHub Actions'ta yapılır; hata olursa log'u gönderin.
- Kalite/altyazı/hız YouTube'un kendi oynatıcı menüsündendir. Shorts akışı ve kişisel öneri ana sayfası resmi API'de olmadığı için yoktur.

## GitHub Actions ile APK üretme
1. Dosyaları depoya gönderin (`git push origin main`) ya da GitHub'da Actions > Build APK > Run workflow.
2. İş akışı (`.github/workflows/build.yml`) depo kökünü derler: `gradle testDebugUnitTest assembleDebug`. **Bir test başarısız olursa APK üretilmez.**
3. Bitince Actions > ilgili çalıştırma > Artifacts > `VancedPlayer-debug-apk` indirin, ZIP'ten çıkan APK'yı kurun. Hata olursa kırmızı adımın log'unu (veya `build-log` çıktısını) gönderin.

## Yayın (release) imzası
`app/debug.keystore` açık depoda ve yalnızca **debug** derlemeleri içindir (Google OAuth SHA-1 sabit kalsın diye). **Yayın (release) için ayrı bir anahtar kullanın**, anahtar dosyasını ve parolalarını depoya koymayın, GitHub > Settings > Secrets and variables > Actions altında saklayın. `release` derlemesi debug anahtarıyla imzalanmaz.

## Aşama 7'de eklenenler
- Google ile giriş (resmi Google Identity API). Girişten sonra Hesap sekmesinden "YouTube'dan içe aktar": abonelikler ve beğenilen videolar Kütüphane'ye gelir. Oynatıcıda Beğen düğmesi hesabınıza gerçekten beğeni gönderir.
- Oynatıcıda Beğen, Paylaş ve Yorumlar (API anahtarı gerekir).
- Sabit imza anahtarı (`app/debug.keystore`): SHA-1 her derlemede aynı kalır.

## Google girişi kurulumu (bir kez)
1. console.cloud.google.com > projeniz > "OAuth consent screen": Kullanıcı türü Harici, durum Test. "Test users" bölümüne kendi Gmail adresinizi ekleyin.
2. "Credentials" > Create credentials > OAuth client ID > Uygulama türü **Android**.
3. Paket adı: `com.vancedplayer.app`
4. SHA-1: `B8:99:63:56:5F:D2:AB:21:42:1C:EA:C8:45:DA:AC:5C:DD:BC:1E:EF`
5. YouTube Data API v3 zaten etkin olmalı. Uygulamada Hesap > Google ile giriş yap.
Not: "Google bu uygulamayı doğrulamadı" uyarısı çıkarsa Gelişmiş > devam edin (test modunda normaldir).


Kotlin + Jetpack Compose + MVVM + Room. Derleme GitHub Actions ile yapılır (README sonundaki adımlar).

## Aşama 9'da eklenenler
- Uygulama içi mini oynatıcı: oynatıcı artık bir sayfa değil, tüm ekranların üstünde duran tek bir bileşen. Videoyu küçültünce (sol üstteki ok veya Geri) alt çubuğun üstünde mini oynatıcı olarak çalmaya devam eder; sen Ana Sayfa, Ara, Abonelikler, Kütüphane ve kanal sayfalarında gezinirsin. Mini çubukta Oynat/Duraklat ve Kapat var; çubuğa dokununca tam ekrana döner.
- Küçültme, tam ekran, ana ekrana çıkınca küçük pencere (PiP) ve ekran kapanması arasında oynatıcı görünümü yeniden oluşturulmaz (video kesilmez).
- Önerilen videoya tıklayınca tam ekran kalır ve yeni video açılır.
- Alt çubuk: Ana Sayfa, Ara, Abonelikler, Kütüphane, Hesap.

## Aşama 8'de eklenenler
- Abonelikler sekmesi: abone olunan kanalların son videoları tek akışta (en yeni üstte) + üstte kanal simgeleri. API anahtarı varken kanal başına yaklaşık 1 kota birimi harcar (en çok 20 kanal, kanal başına 3 video).
- Kanal sayfası: kanal adına/simgesine dokununca (ana sayfa kartı, arama > Kanallar, kütüphane, oynatıcı) kanalın bilgisi, abone ol düğmesi ve son videoları.
- Kaldığın yerden devam: bir videoyu kapattığın saniye hatırlanır; tekrar açınca oradan başlar (bitişe 10 sn kala veya bitince sıfırlanır).
- Bildirimde Oynat/Duraklat ve Kapat düğmeleri (ekran kapalıyken kontrol).
- Aboneliği hesaba işleme: Google ile girişliysen abone ol / çık YouTube hesabına da yansır. Hata olursa yalnızca telefonda kalır ve bir mesaj gösterilir.

## Aşama 6'da eklenenler (final)
- YouTube tarzı arayüz: koyu tema, kırmızı logo, üst çubukta arama ve profil, beyaz/gri filtre çipleri, tam genişlik küçük resimler, oynatıcıda başlık + abone ol + çip satırı (Favori, Sonra izle, Hız, Kilitle, Döndür).
- (Aşama 10'da kaldırıldı) Arka planda oynatma: YouTube kurallarına uygun olmadığı için artık yoktur; ekran kapanınca/uygulamadan çıkınca oynatma duraklar.
- Küçük pencere (PiP): video oynarken ana ekrana çıkınca küçük pencerede devam eder.
- Hesap sekmesi: yerel profil (ad, e-posta) ekleme/düzenleme/kaldırma, istatistikler, API anahtarı, test modu, geçmişi temizleme, hata kaydı görüntüleme/kopyalama.
- Profil yalnızca telefonda saklanır; Google/YouTube hesabıyla senkronize olmaz (bunun için kendi OAuth bilgileriniz gerekir).

## Aşama 5'te eklenenler
- Kütüphane sekmesi: Favoriler, İzleme geçmişi, Sonra izle, Abonelikler (yerel Room veritabanı).
- Oynatıcı ekranında: Favori, Sonra izle ve Abone ol düğmeleri. Video oynamaya başlayınca geçmişe kaydedilir (en fazla 200 kayıt).
- Arama > Kanallar sonuçlarında Abone ol düğmesi.
- Listelerde tek tek kaldırma ve onaylı "Listeyi temizle".
- Veritabanı sürümü 2'ye çıktı. Güncelleme sırasında geliştirme sürümünde eski arama geçmişi bir kez sıfırlanır.

## Aşama 4'te eklenenler
- Arama ekranı: video ve kanal sekmeleri, arama geçmişi (Room), geçmişten tek tek silme / tümünü temizleme, arama önerileri (geçmiş + bilinen başlıklar).
- YouTube Data API v3 (resmi): ana ekran "popüler" listesi, video araması, kanal araması. Ek kütüphane yok (HttpURLConnection + org.json).
- API anahtarı: Ara sekmesinde "API anahtarı gir". Anahtar yalnızca telefonda saklanır. Anahtar yoksa TEST MODU (örnek veri) çalışır.
- Hata durumları: kota dolu, geçersiz anahtar, ağ yok → ekranda açıklama + "Tekrar dene"; ayrıca `crash.log`'a yazılır.
- Room veritabanı (şimdilik yalnızca arama geçmişi). Sonraki aşamada tablolar eklenince geliştirme sürümünde veritabanı sıfırlanabilir.

## API anahtarı nasıl alınır
Google Cloud Console > yeni proje > "YouTube Data API v3"ü etkinleştir > Kimlik bilgileri > API anahtarı oluştur.
Anahtarı uygulama/IP ile kısıtlarsanız istekler reddedilebilir; kısıtsız anahtar kullanın ve paylaşmayın. Günlük ücretsiz kota sınırlıdır (bir arama ≈ 100 birim).

## Aşama 3'te eklenenlerin özeti
Örnek veri, video kartları, resmi YouTube IFrame oynatıcı (10 sn ileri/geri, hız, ekran kilidi, yatay tam ekran), hata kaydı.
