# Mekan360 — KVKK Aydınlatma Metni, Bilinen Kusurlar ve Yedekleme/Devir Belgesi

**Proje:** Mekan360 (`com.mekan360.app`)  
**Ders / Grup:** Erciyes Üniversitesi Bilgisayar Mühendisliği — BZ 313 Yazılım Mühendisliği (2026–2027 Güz, Grup 12)  
**Tarih:** 23 Aralık 2026  
**Sürüm:** `v1.0.0`

Bu belge üç bölümü kapsar: (1) proje kapsamındaki KVKK aydınlatma metni taslağı, (2) bilinen kusurlar / teknik borçlar ve geçici çözümleri, (3) Supabase ile GitHub deposunun yedekleme ve devir adımları.

---

## 1. KVKK Aydınlatma Metni (Proje Kapsamı)

> *Not: Bu metin, BZ 313 Yazılım Mühendisliği dersi kapsamında geliştirilen eğitim amaçlı prototip için 6698 sayılı Kişisel Verilerin Korunması Kanunu (KVKK) ilkeleri gözetilerek hazırlanmış bir taslaktır. Uygulama ticari kullanıma açılırsa gerçek veri sorumlusu bilgileri ve hukuki inceleme ile güncellenmelidir.*

### Veri Sorumlusu ve İletişim
- **Proje Ekibi:** Erciyes Üniversitesi Bilgisayar Mühendisliği, BZ 313 Grup 12 (Mekan360)
- **Proje Deposu & Sorumlu:** `BreakingMoment/Mekan360` (Muhammed Enes Sırmabıyıklı — `@BreakingMoment`)
- **Bildirim:** Veri erişim veya silme talepleri proje ekibine doğrudan iletilir. Güvenlik nedeniyle herkese açık GitHub Issues alanına telefon, şifre, e-posta veya kimlik bilgisi **yazılmamalıdır**.

### İşlenen Kişisel Veriler ve Veri En Azlığı İlkesi
Uygulama yalnızca temel işlevlerini yerine getirmek için gereken asgari verileri işler:
- **Kimlik ve İletişim:** Ad–soyad, e-posta adresi, telefon numarası (kimlik doğrulama ve onaylı randevu iletişimi için).
- **Rol ve Hesap Bilgisi:** Kullanıcı rolü (`USER` / `ADMIN`), e-posta doğrulama durumu; parolalar doğrudan Supabase Auth tarafından güvenli şekilde yönetilir, uygulama veritabanında düz metin parola tutulmaz.
- **İlan ve Kullanım Verileri:** Satıcı tarafından yüklenen mülk bilgileri, il/ilçe konumu, ilan fotoğrafları, 360° oda panoramaları, favori ilan eşleşmeleri ve randevu tarih/not kayıtları.
- **İşlenmeyen Veriler:** T.C. kimlik numarası, ödeme/kart bilgisi, hassas özel nitelikli veriler ve arka plan GPS takibi `v1.0.0` kapsamında toplanmaz.

### İşleme Amaçları ve Gizlilik Tedbirleri
- Kullanıcı kaydı, rol bazlı erişim kontrolü, e-posta doğrulama ve şifre sıfırlama süreçlerini yürütmek.
- İlan yayınlama, filtreleme, 360° sanal tur ve favori listeleme işlevlerini sunmak.
- **Telefon Gizliliği:** Satıcı telefon numarası ilan detayında misafirlere ve alıcılara gösterilmez; yalnızca randevu talebi satıcı (`ADMIN`) tarafından onaylandığında ilgili alıcı (`USER`) için görünür hale getirilir.

### Saklama Süresi ve İmha
- Dönem içi demo ve değerlendirme verileri **BZ 313 2026–2027 Güz** ders değerlendirme süreci tamamlanana kadar Supabase üzerinde tutulur; değerlendirme sonrasında test hesapları ve örnek kişisel verilerin temizlenmesi veya anonimleştirilmesi planlanır (tipik olarak teslim sonrası ~30 gün içinde).
- İlanlarda "Satıldı / Kiralandı" olarak işaretlenen kayıtlar silinmez; salt-okunur arşivde tutulur. Kullanıcı hesabının silinmesini talep ettiğinde ilişkili profil/randevu kayıtları Supabase üzerinden kaldırılır veya anonimleştirilir.

### İlgili Kişinin Hakları (KVKK md. 11)
Kullanıcılar genel olarak kişisel verilerinin işlenip işlenmediğini öğrenme, bilgi talep etme, işlenme amacını öğrenme, eksik veya yanlış verilerin düzeltilmesini isteme ve şartları oluştuğunda verilerin silinmesini veya yok edilmesini talep etme haklarına sahiptir.

---

## 2. Bilinen Kusurlar, Teknik Borçlar ve Geçici Çözümler

### Fonksiyonel ve Kullanıcı Arayüzü Bulguları (`OBS-01` – `OBS-04`)
Test süreçlerinde (Issue `#20`, `#21`) tespit edilen iyileştirme bulguları ve bilinen kusurlar **`#22` numaralı GitHub Issue** altında takip edilmektedir. Ayrıntılı yeniden üretim adımları, öncelik seviyeleri ve güncel durum için `[https://github.com/BreakingMoment/Mekan360/issues/22](https://github.com/BreakingMoment/Mekan360/issues/22)` bağlantısına bakın.

### Kod Tabanı Teknik Borçları (`com.mekan360.app`)

| Bulgu | Konum | Etki | Geçici Çözüm / Plan |
| :--- | :--- | :--- | :--- |
| **Çift `Listing` model dosyası** | `data/model/Listing.kt` ve `model/Listing.kt` | Yeni geliştiricilerde yanlış paketi import etme riski | Mevcut derlemeyi bozmamak için `v1.0.0`'da bırakıldı; sonraki sürümde tüm çağrıların tek `Listing` modelinde birleştirilmesi planlanır. |
| **Dosya isimlendirme tutarsızlığı** | `data/remote/SupaBaseClientProvider.kt`, `ui/components/localUriImage.kt` | Kotlin PascalCase standardından sapma; çalışma zamanı hatası oluşturmaz | Sonraki sürümde `SupabaseClientProvider.kt` ve `LocalUriImage.kt` olarak refaktör edilebilir. |
| **Gerçek ortam dosyası gerektirmesi** | `mobile/local.properties` | Depoyu klonlayan kişi Supabase anahtarları olmadan doğrudan çalıştıramaz | Depodaki `mobile/local.properties.example` şablonu kopyalanıp aktif Supabase bilgileri girilerek çözülür. |

### Kapsam Dışı (Planlı Sonraki Sürüm Özellikleri)
Uygulama içi anlık mesajlaşma, çevrimiçi ödeme/kapora entegrasyonu ve push bildirimleri kusur değildir; zaman ve güvenlik riski nedeniyle `v1.0.0` kapsamı dışında bırakılmıştır.

---

## 3. Yedekleme ve Devir Belgesi

Projenin başka bir ekip üyesine, ders yürütücüsüne veya müşteriye sorunsuz devredilmesi için aşağıdaki bileşenlerin birlikte aktarılması gerekir.

### A. Depo ve Dokümantasyon Envanteri
- **Kaynak Kod Deposu:** `[https://github.com/BreakingMoment/Mekan360](https://github.com/BreakingMoment/Mekan360)` (`mobile/` uygulama kodları, `docs/` belge ve test raporları)
- **İlk Teslim Sürümü:** `v1.0.0` GitHub Release (etiket: `v1.0.0`, lisans: `MIT`)
- **Örnek Ortam Şablonu:** `mobile/local.properties.example` (`SUPABASE_URL`, `SUPABASE_ANON_KEY`)
- **GitHub Pages Auth Sayfaları:**
  - `[https://breakingmoment.github.io/Mekan360/verified.html](https://breakingmoment.github.io/Mekan360/verified.html)`
  - `[https://breakingmoment.github.io/Mekan360/reset-password.html](https://breakingmoment.github.io/Mekan360/reset-password.html)`

### B. Supabase Veritabanı ve Depolama Yedekleme
1. **Veritabanı Şema ve Veri Yedeği:** Supabase panelindeki veritabanı yedekleme bölümünden düzenli yedek alınır. Yerel dışa aktarım için PostgreSQL bağlantı dizesi kullanılarak `pg_dump` çalıştırılabilir:
   ```bash
   pg_dump "$SUPABASE_DB_URL" --format=custom --file=mekan360_backup.dump
   ```
   *(Yedek dosyası kişisel veri içerebileceği için kesinlikle GitHub reposuna yüklenmez; yalnızca şifreli/yerel güvenli ortamda saklanır.)*
2. **Storage (Görseller ve 360° Panoramalar):** İlan fotoğraflarını ve 360° oda panoramalarını barındıran Supabase Storage bucket'larındaki dosyalar periyodik olarak yerel klasöre veya ikinci bir depolama alanına indirilir.
3. **Erişim Politikaları ve Auth Ayarları:** Tablolar arası ilişkiler, RLS (Row Level Security) politikaları ve **Authentication → URL Configuration** altındaki yönlendirme adresleri (`verified.html`, `reset-password.html`) devir sırasında karşı tarafla birlikte kontrol edilir.

### C. Devir ve Güvenlik Kontrol Adımları
1. **Repository Yetki Devri:** GitHub repo ayarlarından devralacak kişilere Collaborator/Admin erişimi verilir (veya yeni kuruma transfer/fork yapılır).
2. **Supabase Proje Devri / Yeniden Kurulum:** Mevcut Supabase projesi devredilecekse proje sahipliği aktarılır; sıfırdan kurulacaksa yedek (`mekan360_backup.dump`) geri yüklenir ve Storage dosyaları aktarılır.
3. **Anahtar Yenileme (Rotation):** Devir sonrasında `SUPABASE_ANON_KEY` / servis anahtarları gözden geçirilir, gerekiyorsa yenilenir; her geliştirici yalnızca yerel `mobile/local.properties` dosyasını günceller.
4. **Demo Doğrulaması:** Devralan kişi temiz kurulumla (`README.md` adımları) uygulamayı derler; alıcı/satıcı girişi, e-posta doğrulama, ilan görüntüleme, 360° tur ve randevu onayı akışlarını test eder.
5. **Test Verisi Temizliği:** Demo için oluşturulmuş geçici test hesapları ve örnek iletişim bilgileri sunum sonrası temizlenir veya anonimleştirilir.
