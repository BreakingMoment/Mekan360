# Mekan360

**Mekan360**, emlak arama ve ilan yayınlama sürecindeki zaman kaybını ve güven sorununu azaltmak amacıyla geliştirilmiş, **360° panoramik sanal tur** ve **gizlilik odaklı randevu yönetimi** sunan bir Android emlak uygulamasıdır.

Erciyes Üniversitesi Bilgisayar Mühendisliği Bölümü **BZ 313 Yazılım Mühendisliği** dersi (2026–2027 Güz, Grup 12) kapsamında geliştirilmiştir.

---

## Kim İçin?

- **Alıcılar / Kiracılar:** İlanları 81 il ve ilçeye göre filtreleyip gitmeden önce odaları 360° sanal turla incelemek ve güvenli şekilde randevu talep etmek isteyen kullanıcılar.
- **Satıcılar / Yetkili Danışmanlar:** 30 fotoğrafa kadar görsel ve sınırsız 360° oda panoramasıyla ilan oluşturup durumunu (Aktif / Satıldı / Kiralandı) ve gelen randevu taleplerini tek yerden yönetmek isteyen mülk sahipleri ve emlak danışmanları.
- **Misafir Kullanıcılar:** Hesap oluşturmadan ilanları, filtreleri ve 360° turları incelemek isteyen ziyaretçiler.

---

## Öne Çıkan Özellikler

- **Rol Bazlı Erişim Kontrolü:** Alıcı (`USER`), Satıcı (`ADMIN`) ve Misafir rolleri hem arayüzde hem oturum doğrulamasında ayrıştırılmıştır. Satıcı hesaplarında favorileme işlevi kapalıdır; ilan düzenleme, durum güncelleme ve silme yalnızca ilan sahibine (`sellerId`) açıktır.
- **360° Sanal Tur:** İlanlara bağlı odalar için panoramik 360° görüntüleme desteği, 30 fotoğraf limiti ve sınırsız 360° oda yükleme/sıralama yönetimi.
- **Gelişmiş Filtreleme & Para Birimi:** 81 il/ilçe (Türkçe `i/İ` normalizasyonlu arama), oda tipi (`1+0` – `10+`), fiyat aralığı, satılık/kiralık/360° tur filtreleri, fiyata göre sıralama ve TRY / USD / EUR görünüm desteği.
- **Gizlilik Odaklı Randevu Sistemi:** Satıcı telefon numarası ilan detayında gizli tutulur; yalnızca randevu talebi satıcı tarafından onaylandığında alıcıya görünür hale gelir.
- **E-posta Doğrulama ve Şifre Sıfırlama:** Supabase Auth akışı ile entegre GitHub Pages onay ve sıfırlama sayfaları (`docs/verified.html`, `docs/reset-password.html`).
- **Arşivleme:** "Satıldı" veya "Kiralandı" olarak işaretlenen ilanlar geri dönüşsüz onay sonrasında aktif listeden düşer ve salt-okunur geçmiş ilanlar arşivine taşınır.

### Kapsam Sınırı (`v1.0.0`)
- **Mevcut:** Kimlik doğrulama, rol yönetimi, ilan CRUD, 81 il/ilçe filtreleme, favoriler, 360° tur görüntüleme ve randevu talep/onay süreci.
- **Sonraki Sürüme Bırakılanlar:** Uygulama içi anlık mesajlaşma, çevrimiçi kapora/ödeme entegrasyonu ve anlık bildirimler (push notifications).

---

## Teknoloji Yığını ve Klasör Yapısı

- **Dil & Arayüz:** Kotlin, Jetpack Compose, Material 3
- **Mimari:** MVVM (`UI` → `ViewModel` → `Repository` → `Supabase`)
- **Backend & Depolama:** Supabase (Authentication, PostgreSQL Veritabanı, Storage)

```text
Mekan360/
├── mobile/   # Android (Kotlin / Jetpack Compose) uygulama kaynak kodları
└── docs/     # Test raporları, müşteri görüşme tutanakları ve doğrulama sayfaları
```

---

## Sıfırdan Kurulum Talimatı (≤ 15 Dakika)

### Gereksinimler
- **Android Studio** (Ladybug veya üzeri önerilir)
- **JDK 17**
- **Android SDK** (API 24+ çalışma ortamı)
- Aktif bir **Supabase** projesi (Auth, PostgreSQL tabloları ve Storage bucket yapılandırılmış)

### 1. Depoyu Klonlayın
```bash
git clone https://github.com/BreakingMoment/Mekan360.git
cd Mekan360/mobile
```

### 2. Ortam Değişkenlerini Hazırlayın
Örnek yapılandırma dosyasını kopyalayın ve kendi Supabase bilgilerinizi girin:
```bash
cp local.properties.example local.properties
```
`mobile/local.properties` dosyasını açıp gerçek değerleri doldurun (**bu dosyayı kesinlikle Git'e göndermeyin**):
```properties
SUPABASE_URL=https://PROJE_ID.supabase.co
SUPABASE_ANON_KEY=SUPABASE_ANON_PUBLIC_KEY

```
### 3. Supabase Auth Yönlendirmelerini Kontrol Edin
Supabase Dashboard → **Authentication → URL Configuration** bölümünde yönlendirme adreslerinin tanımlı olduğundan emin olun:
- `https://breakingmoment.github.io/Mekan360/verified.html`
- `https://breakingmoment.github.io/Mekan360/reset-password.html`

### 4. Projeyi Derleyin ve Çalıştırın
1. Android Studio ile **`Mekan360/mobile`** klasörünü açın ve **Gradle Sync** işleminin tamamlanmasını bekleyin.
2. Bir Android emülatörü (API 24+) veya USB hata ayıklaması açık fiziksel cihaz seçin.
3. **Run (`Shift + F10`)** ile uygulamayı başlatın.

### Testleri ve Statik Analizi Çalıştırma
```bash
cd Mekan360/mobile
./gradlew testDebugUnitTest
./gradlew lintDebug
```

---

## Testler, Belgeler ve Bilinen Kusurlar

- **Birim, Emülatör, Kabul ve Statik Analiz (Lint) Raporu:** `docs/Mekan360 Test Raporu (1).pdf` (Issue `#20`)
- **Fiziksel Cihaz (Android 14) ve Performans Test Raporu:** `docs/Mekan360_Test_Raporu(2).pdf` (Issue `#21`)
- **Bilinen Kusurlar ve İyileştirme Bulguları (OBS-01 – OBS-04):** GitHub Issues `#22`
- **Müşteri Görüşme Tutanakları:** `docs/gorusmeler/`
- **Proje Panosu (Kanban):** `Group12-Mekan360` GitHub Project

---

## Ekip — Grup 12

| Üye | GitHub | Sorumluluk Alanı |
| :--- | :--- | :--- |
| Muhammed Enes Sırmabıyıklı | `@BreakingMoment` | Backend / Supabase, Auth, Proje Yönetimi |
| Musa Ertuğrul | `@Exmein1` | Backend / Supabase, Veritabanı |
| Alper Davut | `@AlperD38` | Frontend (UI/UX), Performans & Kalite |
| Ozan Arda Demirkıran | `@Ozanard4` | Frontend (UI/UX) |
| Ahmed Furkan Yılmaz | `@Furkany40` | Frontend (UI/UX) |
| Enes Berkay Ünlü | `@unluenesberkay188-spec` | Müşteri İlişkileri, Backend Desteği, Dokümantasyon & Sunum |
| Şevket Serçe | `@Serce380000` | Test & Kalite Güvence |
| Alper Karadurmuş | `@Littorio38` | Test & Kalite Güvence |

---

## Lisans

Bu proje **MIT Lisansı** ile lisanslanmıştır. Ayrıntılar için [`LICENSE`](./LICENSE) dosyasına bakın.
