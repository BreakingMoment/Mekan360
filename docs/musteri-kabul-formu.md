# Mekan360 — Müşteri Kabul Formu ve Kullanıcı Testi Bulguları

**Proje:** Mekan360 (`com.mekan360.app`) — Sürüm `v1.0.0`  
**Ders / Grup:** Erciyes Üniversitesi Bilgisayar Mühendisliği — BZ 313 Yazılım Mühendisliği (2026–2027 Güz, Grup 12)  
**Durum:** Kabul Edildi (`22.12.2026`)  
**İlgili Belgeler:** Müşteri Görüşme Tutanakları (`docs/gorusmeler/`), Test Raporları (Issue `#20`, `#21`), Bilinen Kusurlar (Issue `#22`)

---

## 1. Müşteri ve Test Oturumu Bilgileri

| Alan | Bilgi |
| :--- | :--- |
| **Müşteri / Karar Verici** | Serdal Özcan |
| **İşletme / Kurum** | Özcan Emlak Ofisi (Atatürk Bulv., Talas / Kayseri) |
| **Diğer Müşteri Temsilcileri** | Mertcan Özcan, Zafer Türkmen |
| **İletişim Sorumlusu (Ekip)** | Enes Berkay Ünlü (`@unluenesberkay188-spec`) |
| **İlk Gereksinim Görüşmesi** | 17.10.2026 |
| **Kabul Testi ve Onay Tarihi** | 22.12.2026 |
| **Test Edilen Sürüm / Ortam** | `v1.0.0` — Android |

---

## 2. Müşteri Kabul Senaryoları

| No | Senaryo / İş Akışı | Beklenen Davranış | Sonuç | Not / Gözlem |
| :--- | :--- | :--- | :--- | :--- |
| **K-01** | Misafir olarak ilan inceleme | Hesap açmadan ilan listesi, filtreler ve 360° turlar görüntülenir. | Geçti | `v1.0.0` kabul oturumunda doğrulandı. |
| **K-02** | Kayıt, e-posta doğrulama ve giriş | Kullanıcı rolü (`USER` / `ADMIN`) doğru tanınır; doğrulama ve şifre sıfırlama sayfaları çalışır (`verified.html`, `reset-password.html`). | Geçti | `v1.0.0` kabul oturumunda doğrulandı. |
| **K-03** | 81 il/ilçe ve Türkçe karakterli arama | `i/İ` normalizasyonuyla il/ilçe araması, oda tipi (`1+0`–`10+`), fiyat aralığı ve satılık/kiralık/360° filtreleri doğru sonuç döndürür. | Geçti | `v1.0.0` kabul oturumunda doğrulandı. |
| **K-04** | Para birimi ve sıralama | TRY / USD / EUR görünümü ve fiyata göre sıralama sorunsuz güncellenir. | Geçti | `v1.0.0` kabul oturumunda doğrulandı. |
| **K-05** | 360° panoramik sanal tur | İlan detayında bağlı odalar arasında 360° panoramik geçiş ve inceleme akıcı çalışır. | Geçti | `v1.0.0` kabul oturumunda doğrulandı. |
| **K-06** | Satıcı ilan oluşturma ve düzenleme | Satıcı (`ADMIN`) 30 fotoğrafa kadar görsel ve 360° oda panoraması yükleyip ilan bilgilerini güncelleyebilir. | Geçti | `v1.0.0` kabul oturumunda doğrulandı. |
| **K-07** | Rol kısıtları ve yetki sınırı | Satıcı hesabında favorileme kapalıdır; düzenleme, durum güncelleme ve silme yalnızca ilan sahibine (`sellerId`) açıktır. | Geçti | `v1.0.0` kabul oturumunda doğrulandı. |
| **K-08** | Gizlilik odaklı randevu talebi ve onay | Satıcı telefon numarası ilan detayında gizlidir; yalnızca randevu talebi satıcı tarafından onaylandığında alıcıya görünür olur. | Geçti | `v1.0.0` kabul oturumunda doğrulandı. |
| **K-09** | Reddedilen randevu gizliliği | Satıcı randevuyu reddettiğinde telefon numarası alıcıya açılmaz. | Geçti | `v1.0.0` kabul oturumunda doğrulandı. |
| **K-10** | İlan arşivleme (`Satıldı` / `Kiralandı`) | Geri dönüşsüz onay sonrası ilan aktif listeden düşer ve salt-okunur geçmiş ilanlar arşivine taşınır. | Geçti | `v1.0.0` kabul oturumunda doğrulandı. |

---

## 3. Kullanıcı Testi Bulguları ve Takip Kaydı

Test süreçlerinde (Issue `#20`, `#21`) saptanan iyileştirme bulguları ve bilinen kusurlar **`#22` numaralı GitHub Issue** (`OBS-01` – `OBS-04`) altında takip edilmektedir. Müşteri kabulü `v1.0.0` temel işlevleri üzerinden verilmiş olup, kalan iyileştirme maddeleri sonraki sürüm planına aktarılmıştır.

- **Ayrıntılı bulgu ve yeniden üretim adımları:** `[https://github.com/BreakingMoment/Mekan360/issues/22](https://github.com/BreakingMoment/Mekan360/issues/22)`
- **Teknik borç özeti:** `docs/kvkk-ve-devir.md`

---

## 4. Kapsam Sınırı ve Müşteri Değerlendirmesi

- **`v1.0.0` Kapsam Dışı Bırakılan Maddeler:** Uygulama içi anlık mesajlaşma, çevrimiçi kapora/ödeme entegrasyonu ve push bildirimleri sonraki sürüme bırakılmıştır.
- **Genel Değerlendirme:** `v1.0.0` sürümü temel gereksinimleri (ilan yönetimi, filtreleme, 360° sanal tur ve gizlilik odaklı randevu akışı) karşıladığı için müşteri tarafından 22.12.2026 tarihinde onaylanarak kabul edilmiştir.

---

## 5. Kabul Kararı ve Onay

- **Karar:** [x] Kabul Edildi &nbsp;&nbsp; [ ] Koşullu Kabul &nbsp;&nbsp; [ ] Kabul Edilmedi
- **Kabul Şartı / Ek Not:** `OBS-01` – `OBS-04` iyileştirme bulguları ve kapsam dışı bırakılan özellikler sonraki sürüm planına bırakılmıştır.

| Rol | Ad Soyad | Tarih | Durum |
| :--- | :--- | :--- | :--- |
| **Müşteri / Karar Verici** | Serdal Özcan (Özcan Emlak Ofisi) | 22.12.2026 | Onaylandı / Kabul Edildi |
| **Proje Ekibi Temsilcisi** | Enes Berkay Ünlü (`@unluenesberkay188-spec`) | 22.12.2026 | Teslim Edildi |
