# Aplikasi Kartu Profil (Android Kotlin)

Aplikasi Android **Kartu Profil** (`com.example.belajarmobile`) merupakan proyek pemrograman mobile yang dikembangkan bertahap dari dasar antarmuka hingga integrasi penyimpanan lokal, REST API, dan fitur perangkat keras (kamera, lokasi real-time Indonesia, dan notifikasi lokal).

Aplikasi ini hadir dengan tema visual **Soft Warm Beige / Aesthetic Cottagecore** (latar krem lembut, kartu sudut membulat, dan tipografi serif).

---

## 📱 Apa Saja Isi di Dalam APK Ini?

### 1. Layar Utama — Formulir Profil, Foto Kamera & Lokasi (`MainActivity`)
* **Input & Validasi Profil:** Kolom nama lengkap, email (validasi format `@` dan `.`), serta tahun lahir (validasi angka `1950` hingga tahun saat ini).
* **Perhitungan Otomatis:** Menghitung umur dan mengelompokkan kategori usia (*Anak*, *Remaja*, *Dewasa*, atau *Lansia*).
* **Foto Profil via Kamera:** Ketuk foto profil atau tombol **📷 Ambil Foto Profil** untuk mengambil foto langsung dari aplikasi kamera bawaan perangkat (tanpa memerlukan izin `CAMERA`).
* **Penyimpanan Lokal (`SharedPreferences`):** Menyimpan nama, umur, kategori, serta lokasi terakhir agar tetap tampil saat aplikasi dibuka kembali, lengkap dengan tombol **Hapus Data Tersimpan** dan **Batal**.
* **Widget Lokasi Real-Time Indonesia:** Memantau koordinat GPS/jaringan secara real-time, memvalidasi wilayah Indonesia, menampilkan akurasi serta alamat berbahasa Indonesia (`Geocoder`), dan mencatat waktu pembaruan dalam zona waktu Indonesia (`WIB` / `WITA` / `WIT`).
* **Navigasi Layar:** Tombol untuk melihat detail kartu profil (`SecondActivity`), daftar pengguna dari API (`UserListActivity`), dan halaman fitur perangkat (`DeviceActivity`).

### 2. Layar Detail Kartu Profil (`SecondActivity`)
* Menampilkan **avatar inisial nama** otomatis (maksimal 2 huruf pertama dari kata nama).
* Menampilkan nama lengkap, email, umur beserta kategorinya, lokasi terakhir yang tersimpan, serta deskripsi profil.
* Dilengkapi tombol **Kembali** untuk menutup layar detail.

### 3. Layar Daftar Pengguna dari REST API (`UserListActivity`)
* Mengambil daftar 10 pengguna secara online dari endpoint `https://jsonplaceholder.typicode.com/users` menggunakan **Retrofit 2** dan **Gson**.
* Menampilkan data dalam daftar kartu **`RecyclerView`** (`UserAdapter`) berisi nama, `@username`, dan email.
* Menangani 3 kondisi layar: **Loading** (`ProgressBar`), **Sukses** (daftar tampil), dan **Error/Offline** (pesan kesalahan + `Toast` saat tidak ada koneksi internet).

### 4. Layar Eksplorasi Fitur Perangkat (`DeviceActivity`)
Layar khusus untuk menguji tiga fitur perangkat keras Android secara aman dengan penanganan izin (*runtime permission*):
* **Kamera Bawaan (`TakePicturePreview`):** Membuka aplikasi kamera bawaan dan menampilkan hasil foto pada kotak pratinjau `ivFotoKamera`, serta menampilkan status yang jelas bila pengguna membatalkan pemotretan.
* **Lokasi Real-Time Indonesia (`LocationManager`):** Melacak koordinat secara real-time melalui `GPS_PROVIDER` dan `NETWORK_PROVIDER`, menampilkan alamat Indonesia, akurasi, zona waktu (`WIB`/`WITA`/`WIT`), serta menyimpan lokasi terbaru ke `SharedPreferences`. Menangani kondisi GPS mati atau izin lokasi ditolak tanpa crash.
* **Notifikasi Lokal (`NotificationCompat`):** Membuat `NotificationChannel`, meminta izin `POST_NOTIFICATIONS` pada Android 13+, dan menampilkan notifikasi berisi informasi profil/lokasi yang bila diketuk akan membuka kembali `MainActivity`.

### 5. Kerangka Basis Data Lokal Room
* Tersedia struktur awal database SQLite berbasis **Room** (`Catatan.kt`, `CatatanDao.kt`, dan `AppDatabase.kt`) sebagai fondasi penyimpanan catatan lokal.

---

## 🔐 Izin (Permissions) yang Digunakan
Dideklarasikan di `AndroidManifest.xml`:
* `INTERNET` — Mengambil data daftar pengguna dari API dan melakukan *reverse geocoding* alamat Indonesia.
* `ACCESS_FINE_LOCATION` & `ACCESS_COARSE_LOCATION` — Membaca lokasi GPS dan jaringan secara real-time.
* `POST_NOTIFICATIONS` — Menampilkan notifikasi lokal pada Android 13 (API 33) ke atas.
* Deklarasi `uses-feature` untuk kamera dan GPS bertipe `required="false"` agar aplikasi tetap dapat dipasang di perangkat tanpa sensor tersebut.

---

## 🛠️ Struktur File Penting
```text
app/src/main/
├── AndroidManifest.xml
├── java/com/example/belajarmobile/
│   ├── MainActivity.kt            # Layar utama, form profil, kamera profil & lokasi
│   ├── SecondActivity.kt          # Layar detail kartu profil & inisial nama
│   ├── UserListActivity.kt        # Layar daftar pengguna dari API JSONPlaceholder
│   ├── UserAdapter.kt             # Adapter RecyclerView pengguna
│   ├── ApiService.kt              # Endpoint Retrofit (@GET("users"))
│   ├── RetrofitClient.kt          # Singleton instance Retrofit + Gson
│   ├── User.kt                    # Model data User API
│   ├── DeviceActivity.kt          # Layar fitur perangkat (Kamera, Lokasi, Notifikasi)
│   ├── LokasiIndonesiaHelper.kt   # Helper validasi wilayah, alamat & waktu Indonesia
│   ├── Catatan.kt                 # Entity Room Database
│   ├── CatatanDao.kt              # DAO Room Database
│   └── AppDatabase.kt             # Kelas Database Room
└── res/
    ├── drawable/                  # Latar belakang rounded card, input & avatar
    ├── layout/                    # activity_main, activity_second, activity_user_list, item_user, activity_device
    └── values/                    # colors.xml, strings.xml, themes.xml
```

---

## ⚙️ Spesifikasi Teknis & Build
* **Package / Application ID:** `com.example.belajarmobile`
* **Min SDK:** 24 (Android 7.0) • **Target / Compile SDK:** 34 (Android 14)
* **Kotlin:** 2.0.20 • **Gradle:** 8.11.1 • **Android Gradle Plugin:** 8.7.3 • **JDK:** 17
* **Library Utama:** AndroidX AppCompat, Material Components, RecyclerView, Retrofit2 + Gson, Google Play Services Location, dan Room + KSP.

---

## ▶️ Cara Menjalankan Proyek
1. Pastikan **JDK 17**, **Android SDK (API 34)**, dan **Android Studio** sudah terpasang.
2. Buka folder proyek `proyek-kartu-profil-p4-p6` di Android Studio (atau terminal dengan `JAVA_HOME` mengarah ke JDK 17).
3. Hubungkan HP Android dengan **USB Debugging** aktif (untuk perangkat seperti Vivo/Xiaomi, aktifkan juga *Install via USB* dan pastikan ruang penyimpanan internal HP mencukupi).
4. Klik tombol **Run ▶️** di Android Studio atau jalankan melalui terminal:
   ```powershell
   .\gradlew.bat installDebug
   ```
   Untuk membuat file APK saja tanpa langsung memasang:
   ```powershell
   .\gradlew.bat assembleDebug
   ```
   Hasil APK berada di `app\build\outputs\apk\debug\app-debug.apk`.
