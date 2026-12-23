# Mekan360 — Tasarım Diyagramları

Bu belge, **Mekan360** Android uygulamasının (`com.mekan360.app`) gerçek paket/sınıf yapısını (çekirdek sınıf diyagramı) ve iki kritik iş akışını (sıra diyagramları) özetler.

*(Not: Sınıf ve ekran adları proje kod tabanındaki birebir isimlerdir; sınıf içi alan ve metot imzaları mimariyi özetlemek amacıyla temsilî olarak gösterilmiştir.)*

---

## 1. Çekirdek Sınıf Diyagramı

```mermaid
classDiagram
    class UserRole {
        <<enumeration>>
        USER
        ADMIN
    }

    class Profile {
        <<model>>
        +String id
        +String email
        +String fullName
        +String phone
        +UserRole role
        +Boolean isVerified
    }

    class Listing {
        <<model>>
        +String id
        +String sellerId
        +String title
        +Double price
        +String currency
        +String city
        +String district
        +String roomType
        +String listingType
        +String status
        +List~String~ photoUrls
    }

    class TourRoom {
        <<model>>
        +String id
        +String listingId
        +String roomName
        +String imageUrl
        +Int orderIndex
    }

    class Appointment {
        <<model>>
        +String id
        +String listingId
        +String buyerId
        +String sellerId
        +String requestedDate
        +String status
        +String note
    }

    class SupaBaseClientProvider {
        <<remote>>
        +client
    }

    class AuthRepository {
        <<repository>>
        +signIn(email, password)
        +signUp(email, password, role)
        +signOut()
        +getCurrentProfile()
        +resetPassword(email)
    }

    class ListingRepository {
        <<repository>>
        +getListings(filters)
        +createListing(listing)
        +updateListing(listing)
        +archiveListing(id, status)
        +deleteListing(id)
    }

    class AppointmentRepository {
        <<repository>>
        +createRequest(appointment)
        +getAppointmentsByUser(userId)
        +updateStatus(id, status)
    }

    class FavoriteRepository {
        <<repository>>
        +getFavorites(userId)
        +toggleFavorite(userId, listingId)
    }

    class LocationRepository {
        <<repository>>
        +getCities()
        +getDistricts(city)
    }

    class StorageRepository {
        <<repository>>
        +uploadPhoto(uri)
        +uploadPanorama(uri)
    }

    class AuthUiState {
        <<state>>
        +Boolean isLoading
        +UserRole role
        +String errorMessage
    }

    class AuthViewModel {
        <<viewmodel>>
        +AuthUiState uiState
        +login(email, password)
        +register(...)
        +logout()
    }

    class HomeViewModel {
        <<viewmodel>>
        +loadListings()
        +applyFilters(...)
        +toggleFavorite(listingId)
    }

    class AppointmentViewModel {
        <<viewmodel>>
        +createAppointment(...)
        +loadAppointments()
        +approveAppointment(id)
        +rejectAppointment(id)
    }

    Profile "1" --> "1" UserRole : rol
    Profile "1" --> "*" Listing : yayinlar
    Listing "1" *-- "*" TourRoom : 360 oda icerir
    Profile "1" --> "*" Appointment : talep ve onay
    Listing "1" --> "*" Appointment : iliskili

    AuthViewModel --> AuthUiState : yonetir
    AuthViewModel --> AuthRepository : kullanir
    HomeViewModel --> ListingRepository : kullanir
    HomeViewModel --> FavoriteRepository : kullanir
    HomeViewModel --> LocationRepository : kullanir
    AppointmentViewModel --> AppointmentRepository : kullanir

    AuthRepository ..> SupaBaseClientProvider : kullanir
    ListingRepository ..> SupaBaseClientProvider : kullanir
    AppointmentRepository ..> SupaBaseClientProvider : kullanir
    FavoriteRepository ..> SupaBaseClientProvider : kullanir
    StorageRepository ..> SupaBaseClientProvider : kullanir
```

> **Kısa Not:** Depoda hem `data/model/Listing.kt` hem `model/Listing.kt` dosyaları bulunmaktadır. Diyagramda okunabilirlik için tek bir `Listing` düğümü olarak birleştirilmiştir; diğer sınıflar (`AddListingScreen`, `ListingDetailScreen`, `CreateAppointmentScreen`, `AppointmentsScreen`, `VirtualTourScreen`, `MyActiveListingsScreen`, `ArchivedListingsScreen`, `ProfileScreen`, `HomeScreen`, `LoginScreen`, `RegisterScreen`, `TurkeyLocations`) UI katmanında yer alır.

---

## 2. Sıra Diyagramı — Rol Kontrollü Giriş Akışı

```mermaid
sequenceDiagram
    actor K as Kullanici
    participant UI as LoginScreen
    participant VM as AuthViewModel
    participant Repo as AuthRepository
    participant Auth as Supabase Auth
    participant DB as Supabase PostgreSQL
    participant Home as HomeScreen

    K->>UI: E-posta ve sifre girer
    UI->>VM: login(email, password)
    VM->>Repo: signIn(email, password)
    Repo->>Auth: Kimlik dogrulama istegi
    alt Giris bilgileri hatali
        Auth-->>Repo: Hata doner
        Repo-->>VM: Failure
        VM-->>UI: AuthUiState errorMessage guncelle
    else Giris bilgileri dogru
        Auth-->>Repo: Oturum (session + userId)
        Repo->>DB: Profile ve UserRole bilgisini sorgula
        DB-->>Repo: role (USER / ADMIN), isVerified
        alt E-posta dogrulanmamis
            Repo-->>VM: Dogrulama gerekli
            VM-->>UI: E-posta dogrulama uyarisi goster
        else E-posta dogrulanmis
            Repo-->>VM: Success (Profile, UserRole)
            VM-->>UI: AuthUiState guncelle
            alt role == ADMIN (Satici)
                UI->>Home: Satici modu (favorileme kapali, ilan yonetimi acik)
            else role == USER (Alici)
                UI->>Home: Alici modu (favoriler ve randevu talebi acik)
            end
        end
    end
```

---

## 3. Sıra Diyagramı — Gizlilik Odaklı Randevu Oluşturma ve Onay Akışı

```mermaid
sequenceDiagram
    actor A as Alici (USER)
    actor S as Satici (ADMIN)
    participant Detail as ListingDetailScreen
    participant Create as CreateAppointmentScreen
    participant ListUI as AppointmentsScreen
    participant VM as AppointmentViewModel
    participant Repo as AppointmentRepository
    participant DB as Supabase PostgreSQL

    A->>Detail: Ilan detayini acar
    Detail->>DB: Listing verisini getir
    DB-->>Detail: Ilan detaylari (satici telefonu gizli)
    A->>Create: Randevu olusturma ekranina gecer ve talep gonderir
    Create->>VM: createAppointment(listingId, date, note)
    VM->>Repo: createRequest(appointment)
    Repo->>DB: Kayit ekle (status = PENDING)
    DB-->>Repo: Olusturuldu
    Repo-->>VM: Success
    VM-->>Create: Talep alindi bilgisi

    S->>ListUI: Gelen randevu taleplerini acar
    ListUI->>VM: loadAppointments()
    VM->>Repo: getAppointmentsByUser(sellerId)
    Repo->>DB: Talepleri getir
    DB-->>Repo: Talep listesi
    Repo-->>VM: Liste
    VM-->>ListUI: Talepleri goster

    alt Satici randevuyu onaylar
        S->>ListUI: Onayla secenegine basar
        ListUI->>VM: approveAppointment(id)
        VM->>Repo: updateStatus(id, APPROVED)
        Repo->>DB: Durumu guncelle (APPROVED)
        DB-->>Repo: Guncellendi
        A->>ListUI: Randevularim ekranini acar / yeniler
        ListUI->>DB: Onayli Appointment ve satici telefonunu getir
        DB-->>ListUI: Durum onayli + satici telefon numarasi
        ListUI-->>A: Satici telefon numarasi gorunur
    else Satici randevuyu reddeder
        S->>ListUI: Reddet secenegine basar
        ListUI->>VM: rejectAppointment(id)
        VM->>Repo: updateStatus(id, REJECTED)
        Repo->>DB: Durumu guncelle (REJECTED)
        DB-->>Repo: Guncellendi
        A->>ListUI: Randevularim ekranini acar / yeniler
        ListUI-->>A: Talep reddedildi (telefon gizli kalir)
    end
```
