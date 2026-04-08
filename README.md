# CoinApp

CoinApp, güncel kripto para verilerini anlık olarak takip etmenizi sağlayan, Firebase entegrasyonu ile zenginleştirilmiş modern bir Android uygulamasıdır. Kullanıcı dostu arayüzü sayesinde piyasadaki en popüler coinleri inceleyebilir, favorilerinizi bulut tabanlı olarak senkronize edebilir ve özelleştirilmiş bildirimlerle piyasa hareketlerinden anında haberdar olabilirsiniz.

## Temel Özellikler

* **Gerçek Zamanlı Veri Akışı:** Retrofit kullanılarak kripto para verileri API üzerinden çekilir ve Handler/Looper mimarisi ile her 3 saniyede bir otomatik olarak güncellenir.
* **Kullanıcı Kayıt ve Oturum Yönetimi:** Firebase Authentication ile güvenli kullanıcı kaydı, giriş ve çıkış işlemleri.
* **Bulut Senkronizasyonlu Favoriler:** Kullanıcıların favoriye eklediği coinler hem cihazda (SharedPreferences) hem de bulutta (Firebase Firestore) eşzamanlı olarak tutulur. Farklı cihazlardan girilse bile favoriler kaybolmaz.
* **Dinamik Profil Yönetimi:** Kullanıcı profil fotoğrafları Firestore üzerinden Base64 formatında alınıp çözümlenerek Glide kütüphanesi ile ekrana şık bir şekilde (CircleCrop) yansıtılır.
* **Gelişmiş Arama ve Filtreleme:** Canlı arama çubuğu ve "Tümü", "Popüler", "Favoriler" sekmeleri ile binlerce veri arasında anında filtreleme imkanı.
* **Gelişmiş Bildirim ve Yönlendirme Mimarisi (FCM):**
  * Firebase Cloud Messaging (FCM) altyapısı ile global (all topic) bildirim aboneliği.
  * **Intent Routing (Yönlendirme):** Gelen bildirime tıklandığında uygulamanın ana ekranda kalmaması, bildirimin içindeki Custom Data Payload (Özel Veri Yükü) okunarak kullanıcının doğrudan ilgili coinin DetailActivity (Detay) sayfasına yönlendirilmesi.
  * Android 13+ (Tiramisu) için dinamik bildirim izni (Runtime Permissions) kontrolü.
  * Notification Bundling altyapısına uygun kanal (Channel) yapılandırması.

## Kullanılan Teknolojiler ve Kütüphaneler

* **Dil:** Kotlin
* **Mimari & Bağımlılık Enjeksiyonu:** Dagger-Hilt (@AndroidEntryPoint, @Inject)
* **Ağ İşlemleri:** Retrofit2
* **Backend As A Service (BaaS):** Firebase (Authentication, Cloud Firestore, Cloud Messaging)
* **Görsel Yönetimi:** Glide (Resim yükleme ve kırpma işlemleri)
* **Arayüz (UI):** XML, RecyclerView, ViewBinding / findViewById
* **Eşzamanlılık (Concurrency):** Handler & Looper (Arka plan veri tazeleme döngüleri)

## Proje Yapısı ve Mimari Yaklaşım

Proje, katmanlı mimari (Clean Architecture/MVVM) standartlarına uygun olarak tasarlanmıştır. MainActivity içerisinde bağımlılıklar Dagger-Hilt ile enjekte edilmiş (CryptoAPI) ve veri işleme mantığı modüler hale getirilmeye çalışılmıştır.

* **Presentation Layer:** MainActivity, DetailActivity, ProfileActivity, LoginActivity, RecyclerViewAdapter
* **Domain Layer:** CoinModel
* **Data Layer:** CryptoAPI (Retrofit Endpoint'leri)

## Kurulum ve Çalıştırma

1. Projeyi bilgisayarınıza klonlayın:
   ```bash
   git clone [https://github.com/zekeryahazer/CoinApp.git](https://github.com/zekeryahazer/CoinApp.git)
