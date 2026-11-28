# Fotkul — Rencana Implementasi Aplikasi Android

Aplikasi asisten dapur hemat untuk anak kos dan mahasiswa ("Foto kulkasmu, dapat resepnya") yang dibangun secara native menggunakan **Kotlin & Jetpack Compose (Material 3)**. Pengguna dapat memotret isi kulkas, mengonfirmasi bahan hasil deteksi AI, memperoleh saran resep hemat beserta estimasi biaya kekurangan bahan, serta mengelola menu mingguan dan daftar belanja.

---

## User Review & Critical Decisions

> [!IMPORTANT]
> Keputusan utama berikut telah dikonfirmasi pada tahap klarifikasi dan menjadi dasar seluruh arsitektur serta pengerjaan proyek:

- **Platform Native Android (Kotlin & Jetpack Compose)**: Aplikasi dibangun sebagai proyek Android native agar dapat langsung dikompilasi dan dijalankan di emulator Android AI Studio dengan performa penuh (`applicationId = "com.fotkul.app"`).
- **Mode Demo/Mock Aktif Otomatis (`useMock = true`)**: Seluruh 5 dataset JSON mock di `assets/mock/` aktif secara default sehingga aplikasi langsung dapat didemokan tanpa server Node.js/PostgreSQL. Lapisan REST API (`Retrofit` + `OkHttp` + `Moshi`) tetap diimplementasikan penuh dan dapat diaktifkan kapan saja ke `http://10.0.2.2:3000/api/v1/`.
- **Pengerjaan Lengkap Sekaligus**: Seluruh layar, komponen inti, aset font, ikon peluncur kustom, data mock, dan pengujian unit/Robolectric dibangun tuntas dalam satu siklus implementasi setelah rencana ini disetujui.

---

## 1. Overview & Core Concept

- **What It Does**: Mengubah foto isi kulkas menjadi daftar stok bahan terstruktur, mencocokkan stok dengan resep anak kos berbiaya hemat, menghitung estimasi biaya bahan yang kurang, serta menyediakan perencana menu mingguan dan daftar belanja terintegrasi (fitur Premium).
- **Target Audience / Persona**: Anak kos dan mahasiswa Indonesia yang ingin memasak hemat, praktis, dan terukur sesuai sisa bahan di kulkas serta anggaran harian/mingguan.
- **Key Value**: Menghilangkan kebingungan "mau masak apa hari ini" lewat alur foto-konfirmasi-resep yang cepat, transparan terhadap harga bahan tambahan, dan berjalan mulus dengan bahasa Indonesia yang santai namun sopan.

---

## 2. User Experience & Visual Design

### Visual Identity & Theme
- **Aesthetic Direction**: Segar, hangat, bersih, dan ramah anak muda — memadukan warna bahan pangan segar dengan kartu membulat lembut dan ilustrasi berbasis ikon vektor serta `Canvas`.
- **Color Palette & Mood (Material 3 Light & Dark `ColorScheme`)**:
  - *Primary*: Hijau segar (`#2E9E5B`) untuk aksi utama, status tersedia, dan header kartu pindai.
  - *Secondary / Accent*: Oranye hangat (`#FF8A3D`) untuk badge kurang bahan, sorotan promo, dan aksen interaktif.
  - *Background*: Krem putih hangat (`#FFFBF5`) pada mode terang; arang kehijauan (`#12201A`) pada mode gelap.
  - *Semantic Status Tokens*: Tersedia = hijau (`#2E9E5B`), Kurang = merah koral (`#E5484D`), Tidak diketahui = abu-abu netral, Peringatan confidence rendah = kuning (`#F5B301`). Semua warna diakses melalui token tema (`MaterialTheme.colorScheme` dan ekstensi `FotkulColors`) tanpa hardcode di widget.
- **Typography & Hierarchy**: Menggunakan Google Fonts lokal via `font-util` — **Poppins** (tebal/semi-tebal untuk judul layar, kartu resep, dan angka biaya) dipadukan dengan **Nunito** (reguler/sedang untuk isi, chip, dan label formulir) dengan skala `sp` yang ramah aksesibilitas.
- **Component Styling & Layout**: Sudut membulat `20.dp` untuk kartu konten, `28.dp` untuk tombol utama dan CTA, spasi kelipatan `8.dp`, ikon Material Symbols / Material Icons Rounded, serta logo kustom kamera bersiluet pintu kulkas yang digambar menggunakan Compose `Canvas`.
- **Safe Areas & Accessibility**: Mengaktifkan `enableEdgeToEdge()`, padding `WindowInsets` pada bar navigasi bawah dan layar penuh, target sentuh minimal `48.dp`, serta `contentDescription` dan `testTag` pada seluruh elemen interaktif.

### Key User Flows & Navigation

```
┌──────────────┐   Token kosong    ┌────────────────────┐
│    Splash    │ ────────────────► │ Onboarding (3 hal) │ ──► ┌────────────────┐
│ (Cek Token)  │                   │  (Sekali tampil)   │     │ Masuk / Daftar │
└──────┬───────┘                   └────────────────────┘     │  (+ Mode Demo) │
       │ Token valid                                          └───────┬────────┘
       ▼                                                              │
┌─────────────────────────────────────────────────────────────────────▼────────┐
│                       Kerangka Utama (5 Tab Navigasi)                        │
│  [Beranda]   [Kulkas]   [ (●) FOTO KULKAS ]   [Resep]   [Profil]             │
└─────┬───────────┬────────────────┬───────────────┬──────────┬────────────────┘
      │           │                │               │          │
      ▼           ▼                ▼               ▼          ▼
  Ringkasan   3 Tab Stok      Alur Scan 5     Cari Resep   Profil,
  & Kuota     + Pencarian     Langkah (Foto   + Favorit +  Preferensi,
  + Akses     + Autocomplete  -> Pratinjau    Paywall 429  Mode Gelap &
  Menu/Belanja                -> Analisis     -> Detail    Demo Premium
                              -> Konfirmasi   Resep
                              -> Simpan)
```

- **Splash & Onboarding**: Logo `Canvas` Fotkul dengan animasi skala dan pudar singkat sambil mengecek token di `DataStore`. Pengguna baru melihat 3 halaman onboarding berindikator titik sebelum masuk ke layar Masuk/Daftar.
- **Login / Daftar**: Tab `Masuk | Daftar` dengan validasi real-time (format email valid, kata sandi minimal 8 karakter, konfirmasi nama untuk daftar), tombol loading lebar penuh, pesan galat server berwarna merah di bawah form, serta tautan `Coba mode demo` saat `useMock = true`.
- **Beranda**: Sapaan personal + chip kuota (`"2 dari 3 pencarian hari ini"`), kartu gradien hijau besar `"Foto Kulkas Sekarang"`, ringkasan stok kulkas dengan chip bahan terbaru, carousel `"Resep untukmu"` (3 resep terakhir dari cache lokal), kartu akses cepat `"Menu Mingguan"` dan `"Daftar Belanja"` (ikon gembok untuk non-premium), serta slot banner iklan non-premium di bagian bawah.
- **Alur Scan Foto (5 Langkah)**:
  1. Bottom sheet pilihan **Kamera** (`TakePicture` + `FileProvider` dengan izin runtime `CAMERA`) atau **Galeri** (Android Photo Picker `PickVisualMedia` tanpa izin penyimpanan), disertai tips pencahayaan serta opsi foto sampel kulkas untuk demo cepat di emulator.
  2. Pratinjau foto dengan tombol `Ulangi` dan `Analisis`.
  3. Kompresi gambar di Kotlin (`Bitmap` maks `1280px`, JPEG kualitas `80`, konversi `Base64`) dengan animasi garis laser pemindai bergerak naik-turun di atas foto dan teks bergantian (`"Mengenali bahan..."`, `"Menghitung jumlah..."`).
  4. **Konfirmasi Wajib**: Daftar kartu bahan terdeteksi yang dapat diedit (nama, jumlah, satuan, kategori `Bahan Utama` / `Bumbu Dapur` / `Bahan Besar` dengan pilihan `Banyak/Sedang/Sedikit`), penanda peringatan kuning `"Mohon periksa"` untuk `confidence = low`, geser untuk hapus, tombol `"+ Tambah bahan yang terlewat"`, lalu `"Simpan ke Kulkas"`.
  5. Snackbar konfirmasi dan tombol langsung `"Cari Resep Sekarang"`, disertai penanganan galat (foto gagal, 0 bahan terdeteksi, atau putus koneksi dengan tombol `Coba lagi`).
- **Kulkas Saya**: Pencarian real-time, 3 tab (`Bahan Utama` angka + satuan, `Bumbu Dapur` saklar ada/tidak tanpa takaran, `Bahan Besar` segmented control `Banyak/Sedang/Sedikit`), geser hapus dengan Undo, ketuk untuk edit, FAB `+` untuk tambah manual (autocomplete debounce `300ms`) atau foto, serta empty state ramah.
- **Resep & Detail Resep**: Loading skeleton shimmer, kartu resep dengan estimasi biaya tambahan (`Rp 8.500` atau `"Harga belum diketahui"`), badge hijau `"Lengkap"` atau oranye `"Kurang X bahan"`, tarik-untuk-segarkan, sub-tab `"Favorit"`, bottom sheet paywall saat kuota habis (`HTTP 429`), dan halaman detail dengan ikon status tiap bahan, langkah bernomor, tombol `"Tambah yang kurang ke daftar belanja"`, serta tombol hati favorit.
- **Menu Mingguan & Daftar Belanja (Premium)**: Tampilan pratinjau buram terkunci + tombol `"Buka dengan Premium"` untuk pengguna gratis. Pengguna premium dapat menyusun menu 7 hari (form budget, porsi, saklar Tanpa Daging & Halal, chip alergi, loading bertahap `"Menyusun menu 7 hari..."`, tab Senin–Minggu dengan 2 kartu Siang/Malam + tombol `"Ganti menu ini"`, dan ringkasan biaya vs budget) serta mengelola Daftar Belanja (`Belum dibeli` / `Sudah dibeli` dengan checkbox, total estimasi, dan tombol `"Beli di toko online"` via `Intent.ACTION_VIEW`).
- **Profil & Langganan**: Avatar inisial, edit budget/porsi/alergi, kartu status premium + tanggal berakhir, tombol `"Aktifkan Premium (Demo)"` (dilengkapi komentar dokumentasi untuk integrasi Play Billing di produksi), saklar mode gelap, opsi ganti mode Mock/API untuk pengujian lokal, dan tombol Keluar.

---

## 3. Key Product Decisions & Trade-Offs

- **Dual Repository Pattern (`Mock` vs `Api`) Berbasis `AppConfig`**:
  - *Chosen Approach*: Antarmuka repository per fitur (`AuthRepository`, `PantryRepository`, `RecipeRepository`, `MealPlanRepository`, `ShoppingRepository`, `ProfileRepository`) dengan implementasi `Mock*Repository` (membaca JSON awal dari `assets/mock/` dan menyimpan mutasi sesi di state reaktif) dan `Api*Repository` (memanggil `Retrofit` ke `/api/v1/...`).
  - *Why*: Aplikasi langsung interaktif 100% di emulator tanpa server eksternal, sekaligus siap beralih ke backend Node.js/PostgreSQL hanya dengan mengubah flag `useMock`.
  - *Alternatives Considered*: Menghubungkan langsung ke Gemini/Firestore dari klien ditolak karena melanggar arsitektur backend terpusat di kontrak API.
- **Zero-Permission Photo Picker & Native Camera**:
  - *Chosen Approach*: Memakai `ActivityResultContracts.PickVisualMedia` untuk galeri dan `ActivityResultContracts.TakePicture` dengan izin `CAMERA` runtime untuk kamera, tanpa `READ_EXTERNAL_STORAGE` atau `READ_MEDIA_IMAGES`.
  - *Why*: Mematuhi kebijakan Google Play Developer Program terkait privasi media sekaligus tetap mendukung pemotretan kulkas secara langsung.
- **Banner Iklan Bebas Crash di Mode Offline**:
  - *Chosen Approach*: Komponen `FreeTierAdBanner` di Beranda tampil otomatis untuk akun gratis dan tersembunyi untuk akun Premium, menampilkan kartu banner promosi/iklan uji coba yang aman tanpa bergantung pada inisialisasi network AdMob SDK yang rentan gagal di lingkungan container offline.
  - *Why*: Menjaga stabilitas aplikasi dan pengalaman visual monetisasi freemium tanpa memicu error Play Services di emulator terisolasi.
- **Dependency Injection Sederhana & Modular**:
  - *Chosen Approach*: `AppContainer` (manual constructor injection via `Application` / `ViewModelProvider.Factory`) bersama `StateFlow` dan `ViewModel`.
  - *Why*: Menghindari kompleksitas kompilasi plugin berat sambil menjaga kode bersih, mudah diuji di Robolectric, dan tiap file tetap di bawah 500 baris.

---

## 4. Technical Architecture & Data Strategy

### Architecture & Component Diagram

```
┌─────────────────────────────────────────────────────────────────────────┐
│                      Presentation Layer (Compose + M3)                  │
│  Screens (Beranda, Kulkas, Scan, Resep, Menu Mingguan, Belanja, Profil) │
│                     │                               ▲                   │
│                     ▼  User Actions                 │ StateFlow<UiState>│
│                 Feature ViewModels (MVVM + Coroutines)                  │
└─────────────────────────────┬───────────────────────▲───────────────────┘
                              │                       │
                              ▼                       │
┌─────────────────────────────────────────────────────────────────────────┐
│                      Domain & Repository Interfaces                     │
│   AuthRepo │ PantryRepo │ RecipeRepo │ MealPlanRepo │ ShoppingRepo      │
└──────────────┬───────────────────────────────────────────┬──────────────┘
               │ (useMock = true)                          │ (useMock = false)
               ▼                                           ▼
┌──────────────────────────────┐            ┌─────────────────────────────┐
│     Mock Repositories        │            │      API Repositories       │
│  assets/mock/*.json +        │            │  Retrofit + Moshi + OkHttp  │
│  Stateful In-Memory Store    │            │  AuthInterceptor (Bearer)   │
└──────────────┬───────────────┘            │  ErrorMapper (401/403/429)  │
               │                            └──────────────┬──────────────┘
               ▼                                           ▼
┌─────────────────────────────────────────────────────────────────────────┐
│               Local Storage (DataStore Preferences)                     │
│   JWT Token │ Onboarding Flag │ Dark Mode │ Cached 3 Resep │ Config     │
└─────────────────────────────────────────────────────────────────────────┘
```

### Data Model & State
- **Entitas Utama (Immutable `@JsonClass` / Moshi Data Classes)**:
  - `UserProfile` (`id`, `name`, `email`, `defaultBudget`, `defaultServings`, `allergies`, `isPremium`, `premiumExpiresAt`)
  - `PantryItem` (`id`, `name`, `category` [`MAIN`, `STAPLE`, `BULK`], `amount`, `unit`, `available`, `bulkLevel` [`BANYAK`, `SEDANG`, `SEDIKIT`], `updatedAt`)
  - `ScanDetectedItem` (`id`, `name`, `category`, `estimatedCount`, `unit`, `confidence`, `bulkLevel`)
  - `Recipe`, `RecipeIngredient` (`status`: `AVAILABLE`, `MISSING`, `UNKNOWN`), `QuotaUsage` (`used`, `limit`, `isPremium`)
  - `WeeklyMealPlan`, `MealDay`, `MealSlot`, `ShoppingItem`, `ShoppingSummary`
- **Error Handling & State Machine**: Setiap layar mengelola `UiState` terstruktur (`Loading`, `Success`, `Empty`, `Error(message, code)`). `ApiErrorMapper` menerjemahkan kode HTTP `401` (hapus token & arahkan ke Login), `403 PREMIUM_REQUIRED`, `429 QUOTA_EXCEEDED` (picu paywall), dan `502` ke pesan bahasa Indonesia yang jelas.

### Interactive Component & State Mapping
- **Auth & Token Gate**: `AuthViewModel` memvalidasi email dan panjang kata sandi secara real-time (`StateFlow`), menyimpan JWT ke `DataStore`, dan memicu navigasi otomatis ke `Beranda` atau `Onboarding`.
- **Scan Confirmation Flow**: `ScanViewModel` mengelola transisi langkah (`PickSource -> Preview -> Analyzing -> Confirm -> Done`), kompresi bitmap latar belakang di `Dispatchers.IO`, pengeditan baris bahan secara reaktif, penghapusan geser, serta penyimpanan batch ke `PantryRepository`.
- **Pantry & Autocomplete**: `PantryViewModel` menggabungkan query pencarian (`MutableStateFlow` + `debounce(300)`), filter tab kategori, aksi `Undo` pasca hapus geser, serta dialog tambah/edit bahan.
- **Testing Plan (Unit & Robolectric)**:
  - Unit test parsing JSON seluruh file mock (`pantry`, `scan`, `recipes`, `meal_plan`, `shopping`) dengan Moshi.
  - Robolectric Compose UI test untuk validasi form login, kartu konfirmasi scan dengan penanda `confidence = low`, badge status resep (`Lengkap` vs `Kurang X bahan`), dan tampilan terkunci Menu Mingguan.
