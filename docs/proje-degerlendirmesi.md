# Mekan360 — Proje Değerlendirmesi ve Bireysel Katkı Tablosu

**Proje:** Mekan360 (`com.mekan360.app`) — Sürüm `v1.0.0`  
**Ders / Grup:** Erciyes Üniversitesi Bilgisayar Mühendisliği — BZ 313 Yazılım Mühendisliği (2026–2027 Güz, Grup 12)  
**Tarih:** 23 Aralık 2026

Bu belge, dönem sonu değerlendirmesini (neyin iyi gittiğini ve tekrar başlasaydık neyi değiştireceğimizi) ile 8 ekip üyesinin bireysel katkı özetini içerir.

---

## 1. Proje Değerlendirmesi (Retrospektif)

### Ne İyi Gitti?
- **Katmanlı Mimari ve Paralel Çalışma:** Kotlin + Jetpack Compose + MVVM (`UI` → `ViewModel` → `Repository` → `Supabase`) ayrımı sayesinde Backend ve Frontend ekipleri aynı anda ekran ve veri katmanlarını geliştirebildi.
- **Supabase ve GitHub Pages Tercihi:** Ayrı sunucu kurulumu ve bakım yükü olmadan Auth, PostgreSQL ve Storage tek çatı altında yönetildi; e-posta doğrulama ve şifre sıfırlama yönlendirmeleri `docs/verified.html` ve `docs/reset-password.html` ile hızlıca devreye alındı.
- **Gizlilik ve Rol Güvenliği:** Alıcı (`USER`), Satıcı (`ADMIN`) ve Misafir rollerinin net ayrılması ile satıcı telefon numarasının yalnızca onaylı randevuda gösterilmesi, projenin temel değer önerisini doğrudan karşıladı.
- **Müşteri İletişimi ve Test Kayıtları:** Başlangıç mutabakat ve paydaş analizi tutanakları (`17.10.2026`, `20.10.2026`) ıslak imzalı olarak kayıt altına alındı; birim, emülatör, lint ve fiziksel cihaz testleri ayrı raporlarla (`#20`, `#21`) ve bulgu listesiyle (`#22` — `OBS-01`–`OBS-04`) belgelendi.

### Neler Zorladı ve Neyi Farklı Yapardık?
- **Kod Standartları ve Paket Temizliği:** Depoda hem `data/model/Listing.kt` hem de `model/Listing.kt` oluşması ve `SupaBaseClientProvider.kt` / `localUriImage.kt` gibi isimlendirme tutarsızlıkları sonradan teknik borç yarattı. Tekrar başlasaydık paket yapısını ve isimlendirme kurallarını ilk sprintte kilitleyip otomatik lint/PR kontrolünden geçirirdik.
- **Süreç Dosyaları ve Otomasyonun Erken Kurulumu:** `README.md`, `local.properties.example`, `LICENSE`, ADR, diyagramlar ve CI workflow gibi teslimat parçalarının büyük kısmı sona kaldı. Geliştirmenin ilk haftalarında bu şablonları oluşturup her PR'da çalıştırılan temel CI kontrolünü devreye almak son hafta yükünü ciddi ölçüde azaltırdı.
- **Kapsam Hizalamasının Düzenli Güncellenmesi:** Ekim ayındaki ilk müşteri tutanaklarında *"web ve mobil"* ifadesi geçerken `v1.0.0` yalnızca Android uygulaması olarak teslim edildi. Ara sprintlerde kapsam sınırlarını (Android odaklı MVP, mesajlaşma/ödeme/push bildirimlerinin ertelenmesi) yazılı ara tutanaklarla daha erken netleştirirdik.
- **360° Görsel ve Demo Verisi Hazırlığı:** Demo için 360° oda panoramalarına sahip örnek ilanların hazırlanmasını ve çevrimdışı yedek demo videosu kaydını son güne bırakmak yerine kabul testlerinden önce tamamlardık.

---

## 2. Bireysel Katkı Tablosu (Grup 12)

*(Commit ve PR sayıları `Insights → Contributors` ve `Pull requests` sekmelerinden teslim öncesi güncel değerlerle doldurulmalıdır. GitHub yalnızca kod commitlerini saydığı için test, müşteri görüşmesi ve dokümantasyon katkıları son sütunda ayrıca gösterilmiştir.)*

| Üye | GitHub | Sorumluluk Alanı | Commit / PR | Başlıca Katkı ve Kanıt (PR, Issue, Belge) |
| :--- | :--- | :--- | :--- | :--- |
| Muhammed Enes Sırmabıyıklı | `@BreakingMoment` | Backend / Supabase, Auth, İlan Yönetimi | `[X] commit / [Y] PR` | Auth/CRUD geliştirme, `README.md`, `mobile/local.properties.example`, `LICENSE`, `v1.0.0` Release, `docs/` dokümantasyon paketi (`diyagramlar.md`, `adr.md`, `kvkk-ve-devir.md`) |
| Musa Ertuğrul | `@Exmein1` | Backend / Supabase, Veritabanı | `[X] commit / [Y] PR` | Veritabanı şeması ve Supabase backend entegrasyonu — `[İlgili PR / Issue #]` |
| Alper Davut | `@AlperD38` | Frontend (UI/UX), Performans & Kalite | `[X] commit / [Y] PR` | Arayüz geliştirme, performans/kalite kontrolleri — `[İlgili PR / Issue #]` |
| Ozan Arda Demirkıran | `@Ozanard4` | Frontend (UI/UX) | `[X] commit / [Y] PR` | Arayüz ekranları ve bileşenleri — `[İlgili PR / Issue #]` |
| Ahmed Furkan Yılmaz | `@Furkany40` | Frontend (UI/UX) | `[X] commit / [Y] PR` | Arayüz ekranları ve bileşenleri — `[İlgili PR / Issue #]` |
| Enes Berkay Ünlü | `@unluenesberkay188-spec` | Müşteri İlişkileri, Backend Desteği, Dokümantasyon & Sunum | `[X] commit / [Y] PR` | Özcan Emlak görüşmeleri ve tutanakları (`docs/gorusmeler/`), kabul formu takibi, dokümantasyon ve sunum hazırlığı |
| Şevket Serçe | `@Serce380000` | Test & Kalite Güvence | `[X] commit / [Y] PR` | Test senaryoları, QA doğrulamaları ve raporlama — `[İlgili Issue / Rapor]` |
| Alper Karadurmuş | `@Littorio38` | Test & Kalite Güvence | `[X] commit / [Y] PR` | Test senaryoları, QA doğrulamaları ve raporlama — `[İlgili Issue / Rapor]` |

---

## 3. Yapay Zekâ (AI) Araçları Kullanım Özeti

- **Dokümantasyon:** `README.md`, `docs/diyagramlar.md`, `docs/adr.md`, `docs/kvkk-ve-devir.md`, `docs/musteri-kabul-formu.md` ve bu belgenin ilk taslakları yapay zekâ desteğiyle hazırlanmış; gerçek proje sınıf/ekran adları, ekip rolleri ve müşteri kayıtları doğrultusunda kontrol edilip düzenlenerek depoya eklenmiştir.
- **Kod Geliştirme:** Kod tabanında yapay zekâ desteği kullanılan değişiklikler, ilgili Pull Request açıklamalarında ayrıca belirtilip ekip tarafından derleme, test ve kod incelemesi ile doğrulanmalıdır.

---

## 4. Sonraki Sürüm (v2.0) İçin Öncelikli Adımlar
1. `OBS-01` – `OBS-04` (Issue `#22`) iyileştirme bulgularının kapatılması.
2. Çift `Listing` model dosyasının birleştirilmesi ve PascalCase dosya isimlendirme refaktörü.
3. Uygulama içi anlık mesajlaşma, push bildirimleri ve çevrimiçi kapora/ödeme entegrasyonu ile kapsamın genişletilmesi.
4. Müşteri mutabakat tutanağında geçen web arayüzü ihtiyacının ayrı faz olarak planlanması.
