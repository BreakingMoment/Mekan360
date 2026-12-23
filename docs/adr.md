# Mekan360 — Mimari Karar Kayıtları (ADR) ve Bağımlılık İncelemesi

**Proje:** Mekan360 (`com.mekan360.app`)
**Ders / Grup:** Erciyes Üniversitesi — BZ 313 Yazılım Mühendisliği (2026–2027 Güz, Grup 12)
**Tarih:** 23 Aralık 2026
**Durum:** `v1.0.0` sürümü için kabul edildi

Bu belge, Mekan360 uygulamasının geliştirilmesi sırasında alınan temel mimari kararları, değerlendirilen alternatifleri, ödünleşimleri ve mevcut bağımlılık/kod hijyeni incelemesini kayıt altına alır.

---

## ADR-001: Mobil İstemci Teknolojisi ve Mimari (Kotlin + Jetpack Compose + MVVM)

- **Durum:** Kabul edildi
- **Bağlam:** Proje süresi tek dönemle sınırlıdır ve 8 kişilik ekip Android tarafında ilan listeleme, çoklu filtreleme, rol bazlı arayüz değişimi, 360° panoramik oda görüntüleme ve randevu takibi ekranlarını paralel olarak geliştirmek zorundadır.

### Değerlendirilen Alternatifler

| Seçenek | Artıları | Eksileri | Karar |
| :--- | :--- | :--- | :--- |
| **Kotlin + Jetpack Compose (Material 3) + MVVM** | Ekibin mevcut Java/Kotlin altyapısıyla uyumlu; deklaratif UI ile hızlı ekran geliştirme; `ViewModel` + `Repository` katmanlarıyla rol/durum yönetimi okunabilir ve test edilebilir. | Compose yeniden çizim (recomposition) ve durum akışlarında dikkatli tasarım gerektirir; iOS çıktısı doğrudan üretmez. | **Seçildi** |
| Klasik Android XML + Activity/Fragment | Yaygın dokümantasyon ve eski örnekler. | Çok sayıda form/filtre/durum ekranında bakım yükü ve boilerplate kodu daha yüksek. | Elendi |
| Çapraz platform (Flutter / React Native) | Tek kod tabanıyla Android ve iOS hedefleme imkânı. | Tüm ekibin yeni dil/framework öğrenme maliyeti ve 360° medya/Android cihaz davranışlarında ek köprü ihtiyacı dönem içi risk oluşturur. | Elendi |

### Sonuçlar ve Ödünleşimler
- **Olumlu:** `ui/`, `data/repository/`, `data/model/` ve `data/remote/` ayrımı sayesinde Backend (`AuthRepository`, `ListingRepository`, `AppointmentRepository`, `StorageRepository`) ve Frontend (`HomeScreen`, `ListingDetailScreen`, `AppointmentsScreen`, `AddListingScreen`) ekipleri paralel çalışabildi.
- **Ödünleşim:** Uygulama `v1.0.0` kapsamında yalnızca Android (API 24+) hedefler. iOS desteği gerekirse ileride ayrı istemci veya paylaşılan API katmanı planlanmalıdır.

---

## ADR-002: Backend, Kimlik Doğrulama ve Depolama (Supabase)

- **Durum:** Kabul edildi
- **Bağlam:** İlanlar, 360° oda panoramaları, kullanıcı profilleri/rolleri (`USER`, `ADMIN`), favoriler ve randevu talepleri ilişkisel bir yapıya sahiptir. Aynı zamanda e-posta doğrulama, şifre sıfırlama ve çoklu görsel depolama (30 fotoğraf limiti + sınırsız 360° oda) ihtiyacı vardır. Ekibin ayrı bir sunucu kiralama ve bakım yapma bütçesi yoktur.

### Değerlendirilen Alternatifler

| Seçenek | Artıları | Eksileri | Karar |
| :--- | :--- | :--- | :--- |
| **Supabase (Auth + PostgreSQL + Storage)** | İlişkisel PostgreSQL yapısı ilan–oda–randevu ilişkilerine doğrudan uyar; Auth ve Storage aynı panelden yönetilir; Android istemcisi `mobile/local.properties` üzerinden doğrudan bağlanır; öğrenci projesi ölçeğinde hızlı kurulum sunar. | Dış servise bağımlılık vardır; istemci tarafı SDK yapılandırması ve yönlendirme URL'lerinin (`docs/verified.html`, `docs/reset-password.html`) düzenli takibi gerekir. | **Seçildi** |
| Firebase (Auth + Firestore + Storage) | Android ekosisteminde olgun SDK desteği ve hızlı prototipleme. | NoSQL belge modeli; çoklu filtreleme (il/ilçe, oda tipi, fiyat aralığı, durum) ve ilişkisel randevu/rol sorgularında veri tekrarı ve ek sorgu maliyeti doğurur. | Elendi |
| Özel Backend (Spring Boot / Node.js + PostgreSQL) | Tam sunucu kontrolü ve özel iş kuralları için en esnek yapı. | Sunucu barındırma, SSL, Auth güvenliği, dosya depolama ve CI/CD kurulumu dönem süresi için yüksek bakım ve zaman maliyeti getirir. | Elendi |

### Sonuçlar ve Ödünleşimler
- **Olumlu:** Veri ilişkileri ve satıcı/alıcı yetkilendirmesi tek platformda toplandı; ayrı API sunucusu bakım yükü olmadan MVP teslim edilebildi.
- **Ödünleşim:** Proje kurulumu aktif bir Supabase projesi ve `SUPABASE_URL` / `SUPABASE_ANON_KEY` ortam değişkenleri gerektirir. Gizli bilgiler depoda tutulmaz; `mobile/local.properties.example` örnek şablon olarak sağlanır.

---

## ADR-003: Gizlilik Odaklı Randevu Akışı ve `v1.0.0` Kapsam Sınırı

- **Durum:** Kabul edildi
- **Bağlam:** Emlak platformlarında satıcı telefon numaralarının herkese açık paylaşılması istenmeyen aramalara ve güven sorunlarına yol açar. Ayrıca e-posta doğrulama/şifre sıfırlama bağlantılarının uygulama dışı bir web yönlendirmesine ihtiyacı vardır.

### Karar
1. **Gizlilik Kuralı:** Satıcı telefon numarası ilan detayında gizli tutulur; yalnızca randevu talebi satıcı (`ADMIN`) tarafından onaylandığında alıcı (`USER`) tarafında görüntülenir.
2. **Rol Ayrımı:** Misafir kullanıcılar yalnızca keşif/inceleme yapabilir; satıcı hesaplarında favorileme kapalıdır ve düzenleme/arşivleme/silme işlemleri yalnızca ilan sahibine (`sellerId`) açıktır.
3. **Auth Yönlendirmeleri:** Doğrulama ve şifre sıfırlama sayfaları ekstra sunucu kurmadan GitHub Pages (`docs/verified.html`, `docs/reset-password.html`) üzerinden yayınlanır.
4. **Kapsam Dışı (Sonraki Sürüm):** Uygulama içi anlık mesajlaşma, çevrimiçi kapora/ödeme entegrasyonu ve anlık bildirimler (push notifications) takvim ve güvenlik riski nedeniyle `v1.0.0` dışında bırakılmıştır.

---

## Bağımlılık İncelemesi ve Teknik Borç Notları

Mevcut kod tabanı (`com.mekan360.app`) ve depo yapısı üzerinden yapılan ilk incelemede öne çıkan başlıklar aşağıdadır:

### Çekirdek Bağımlılık Katmanları
- **Dil & UI:** Kotlin, Jetpack Compose, Material 3 (gereksiz ek UI kütüphanesi yerine yerleşik Material bileşenleri tercih edildi).
- **Veri & Uzak Servis:** Supabase Authentication, PostgreSQL istemcisi ve Storage modülleri (`SupaBaseClientProvider.kt` üzerinden merkezi erişim).
- **Yapılandırma Güvenliği:** Gerçek Supabase bağlantı değerleri repoya eklenmez; yerel `mobile/local.properties` kullanılır ve depo kökünde `mobile/local.properties.example` paylaşılır.

### Kod Hijyeni ve İyileştirme Bulguları (Sonraki Sürüm İçin)
- **Çift model dosyası:** Depoda hem `data/model/Listing.kt` hem de `model/Listing.kt` bulunmaktadır. İlerleyen sürümde tüm ekran ve repository çağrılarının tek bir `Listing` modeline taşınması önerilir.
- **İsimlendirme tutarsızlıkları:** `SupaBaseClientProvider.kt` (`Supabase` yerine büyük `B`) ve küçük harfle başlayan `components/localUriImage.kt` dosya adlarının Kotlin standartlarına (PascalCase) hizalanması planlanmıştır.
- **Gradle paket denetimi:** `mobile/app/build.gradle.kts` ve `gradle/libs.versions.toml` dosyalarındaki sürümler ve kullanılmayan bağımlılıklar `./gradlew lintDebug` ve derleme çıktıları üzerinden teslim öncesi periyodik olarak gözden geçirilmelidir.
