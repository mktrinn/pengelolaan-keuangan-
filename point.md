# Catatan Diskusi & Progres Pengembangan — SakuKu

Dokumen ini mencatat seluruh poin diskusi, keputusan produk, detail teknis, dan status pengerjaan agar dapat diunduh dan dilanjutkan kapan saja.

---

## 1. Permintaan Awal Pengguna
- Membuat aplikasi pengelola keuangan Android dengan **Kotlin** dan **Jetpack Compose** yang modern dan responsif.
- Menggunakan **Room Database (SQLite)** sebagai penyimpanan data utama di perangkat.
- Fitur **CRUD** lengkap (Create, Read, Update, Delete) untuk mengelola data transaksi secara efisien.
- **Grafik analisis pengeluaran bulanan** untuk memantau kondisi keuangan.
- Fitur **ekspor laporan** dalam format **PDF**, **`.mmbak`**, **SQLite**, dan **CSV**.
- Fitur **sinkronisasi data ke cloud** agar informasi tetap aman antar perangkat.
- Fitur **tampilan kartu bank yang fotonya dapat dikustomisasi** sesuai kartu fisik/bank milik pengguna.

---

## 2. Keputusan yang Telah Dikonfirmasi (Hasil Klarifikasi)
1. **Bahasa & Mata Uang**: Antarmuka **Bahasa Indonesia** dengan dukungan **multi-mata uang** (`IDR` default, plus `USD`, `SGD`, `MYR`, `EUR`, `JPY`).
2. **Gaya Visual & Tema**: **Modern Emerald Minimalis** yang mendukung **Mode Terang & Mode Gelap** (Alabaster Mint `#F5FAF7` & Obsidian Forest `#09110E` dengan aksen Emerald `#059669` / `#34D399`).
3. **Relasi Kartu Bank Foto Kustom & Saldo**: Setiap transaksi terhubung langsung ke kartu yang dipilih dan **menghitung saldo kartu secara otomatis** (termasuk transfer antar kartu).
4. **Dukungan `.mmbak` & SQLite**: Mendukung **ekspor sekaligus impor ulang (restore)** file `.mmbak` dan `.sqlite` kembali ke aplikasi.
5. **Persetujuan Rencana**: Rencana implementasi (`implementation_plan.md`) disetujui penuh oleh pengguna (`Proceed`).

---

## 3. Arsitektur & Fitur yang Sudah Diimplementasikan
- **Identitas & Visual Aplikasi**:
  - Nama aplikasi: `SakuKu` (`applicationId`: `com.aistudio.sakuku.qf7m2k`, `namespace`: `com.example`).
  - Ikon peluncur adaptif kustom (`ic_launcher_foreground.xml`, `ic_launcher_background.xml`, serta raster PNG di semua folder `mipmap-*`).
  - Tipografi kustom lokal (`Plus Jakarta Sans` + `JetBrains Mono` angka tabular) di `res/font/`.
  - Tema `SakuKuTheme` dengan dukungan mode Sistem, Terang, dan Gelap.
- **Room Database (SQLite) & Repository**:
  - `SakuKuDatabase` (`sakuku_finance.db`) dengan entitas `CardEntity`, `TransactionEntity`, dan `CategoryEntity`.
  - `FinanceRepository` dengan `Flow` reaktif untuk menghitung saldo kartu otomatis dari `initialBalance + pemasukan + transferMasuk - pengeluaran - transferKeluar`.
  - Kategori default berbahasa Indonesia + fitur tambah kategori kustom.
- **Kartu Bank dengan Foto Kustom**:
  - `BankCardVisual` (rasio kartu 1.586:1) & `CardEditorBottomSheet` menggunakan Android Photo Picker (`PickVisualMedia`, tanpa izin penyimpanan luas).
  - Foto dikompresi ke penyimpanan internal privat (`CardImageStorage`) dan diberi scrim gelap otomatis agar informasi kartu dan saldo tetap terbaca.
  - Pilihan 7 preset warna gradien jika tidak memakai foto.
- **Grafik Analisis Bulanan**:
  - `MonthlyBarChart` (grafik batang interaktif 6 bulan Pemasukan vs Pengeluaran, bisa diketuk untuk melihat detail angka) dan `CategoryDonutChart` (grafik donat distribusi kategori pengeluaran + progress bar peringkat).
  - Ringkasan KPI: Pemasukan, Pengeluaran, Arus Kas Bersih, dan Rata-rata Harian dengan pemilih bulan dan multi-mata uang.
- **Ekspor & Restore (PDF, `.mmbak`, SQLite, CSV)**:
  - `BackupExportManager` menggunakan Storage Access Framework (`CreateDocument` & `OpenDocument`):
    - **PDF**: `PdfDocument` A4 multi-halaman berisi ringkasan, saldo kartu, dan tabel transaksi.
    - **CSV**: Format UTF-8 + BOM siap buka di Excel/Sheets.
    - **SQLite (`.sqlite`)**: Checkpoint WAL Room + salinan file database SQLite utuh.
    - **`.mmbak`**: Ekspor SQLite berisi tabel SakuKu sekaligus tabel kompatibel Money Manager (`tb_account`, `tb_category`, `tb_transaction`), serta parser **Restore** yang mendukung skema SakuKu maupun Money Manager `.mmbak` dengan opsi *Gabungkan* atau *Ganti Semua*.
- **Autentikasi Google & Cloud Sync (Firebase Firestore)**:
  - Google Sign-In via Jetpack Credential Manager (`GetSignInWithGoogleOption` & auto sign-in `GetGoogleIdOption`).
  - Terhubung ke Firebase project `gen-lang-client-0779200284` dengan Named Database ID (`R.string.firestore_database_id`).
  - Aturan keamanan `firestore.rules` terverifikasi emulator (`firestore.test.js` 4/4 lolos) dan sudah di-deploy ke server, mengisolasi akses per-UID di `/users/{userId}/cards`, `/users/{userId}/transactions`, dan `/users/{userId}/categories`.

---

## 4. Log Status Pengerjaan Akhir
- [x] Klarifikasi kebutuhan & konfirmasi desain dengan pengguna.
- [x] Penyusunan dan persetujuan rencana implementasi (`implementation_plan.md`).
- [x] Penetapan `applicationId`, nama aplikasi `SakuKu`, dan `metadata.json`.
- [x] Provisioning Firebase Firestore & Auth (`ProvisionFirebase`).
- [x] Pembuatan `firebase-blueprint.json`, `firestore.rules`, `firebase.json`, pengujian emulator (`firestore.test.js` 4/4 pass), dan deployment rules.
- [x] Pemasangan font lokal (`Plus Jakarta Sans` & `JetBrains Mono`), ikon peluncur adaptif kustom, dan ilustrasi aplikasi.
- [x] Implementasi Room Database, DAOs, Repositories, `BackupExportManager` (PDF, `.mmbak`, SQLite, CSV + Restore), dan `CloudSyncRepository`.
- [x] Implementasi UI Jetpack Compose lengkap (Auth, Ringkasan, Transaksi CRUD, Kartu Foto Kustom, Grafik Analisis Bulanan, Cadangan & Pengaturan).
- [x] Verifikasi kompilasi Gradle (`compile_applet` berhasil) & pembaruan akhir `point.md`.

---

## 5. Perbaikan Masalah Layar Blank Hitam Saat Launch
- **Penyebab yang Ditemukan**:
  1. `Firebase.auth` dipanggil pada komposisi awal `SakuKuAppRoot()` sebelum dipastikan `FirebaseApp.initializeApp(this)` berjalan, sehingga memicu `IllegalStateException: Default FirebaseApp is not initialized` sebelum frame pertama Compose tergambar.
  2. Tema jendela (`res/values/themes.xml`) mewarisi `Theme.DeviceDefault.NoActionBar` dengan latar belakang default hitam tanpa `windowBackground` dan `Surface` latar belakang eksplisit di root Compose.
  3. Urutan modifier `widthIn` vs `fillMaxSize`/`fillMaxWidth` pada `AuthScreen` dan `SakuKuMainShell`, serta pemanggilan `CredentialManager` di `AuthScreen` perlu dibuat lebih defensif agar tidak gagal pada perangkat/emulator dengan Play Services terbatas.
- **Perbaikan yang Diterapkan**:
  - Inisialisasi aman `if (FirebaseApp.getApps(this).isEmpty()) { FirebaseApp.initializeApp(this) }` pada `MainActivity.onCreate()`.
  - Pembungkusan root `SakuKuAppRoot()` dengan `Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background)` serta penambahan `android:windowBackground` pada `res/values/themes.xml` (terang `#F5FAF7`) dan `res/values-night/themes.xml` (gelap `#09110E`).
  - Perbaikan tata letak `AuthScreen` agar tombol `Masuk dengan Google` mudah terlihat, serta penanganan `Throwable` aman untuk `CredentialManager` dan `attemptAutoSignIn`.
  - Penambahan `MainActivityLaunchTest` dan `ScreenRenderRobolectricTest` untuk memverifikasi seluruh layar Compose ter-render tanpa crash pada SDK 36.

---

## 6. Pembaruan Tahap 2 — Catat Transaksi Gaya Money Manager, Sub-Kategori & Tema + Latar Selektif
- **Permintaan Pengguna**:
  - Layar catat transaksi dibuat lebih interaktif dan cepat seperti referensi Money Manager (tab Pendapatan / Pengeluaran / Transfer, form terstruktur, keypad kalkulator, pemilih kategori & aset langsung di bawah, tombol Simpan + Lanjut).
  - Penambahan sistem **Sub-Kategori** beserta layar pengelola kategori & sub-kategori.
  - Penambahan variasi **pilihan tema warna** serta **foto latar kustom** milik pengguna yang hanya diterapkan di bagian tertentu agar tidak mengganggu saat mencatat transaksi.
- **Implementasi yang Diselesaikan**:
  1. **Database Room v2 & Sinkronisasi Cloud**:
     - `SakuKuDatabase` naik ke `version = 2` dengan `MIGRATION_1_2` non-destruktif (`subCategoryId`, `subCategoryName`, `feeAmount` pada `TransactionEntity`; `parentId`, `emoji`, `sortOrder` pada `CategoryEntity`).
     - Kategori & sub-kategori default berbahasa Indonesia lengkap dengan emoji di `DefaultCategories.kt`, termasuk pengisian sub-kategori otomatis bagi pengguna migrasi v1 -> v2.
     - `FirestoreDtos`, `firebase-blueprint.json`, `firestore.rules`, dan `firestore.test.js` diperbarui, lolos uji emulator (4/4), dan di-deploy.
     - `BackupExportManager` menyertakan sub-kategori dan biaya transfer ke ekspor/impor PDF, CSV, SQLite, dan `.mmbak`.
  2. **Layar Catat Transaksi Gaya Money Manager (`TransactionRecorderScreen`)**:
     - Header bersih dengan 3 tab bergaris tepi (**Pendapatan**, **Pengeluaran**, **Transfer**).
     - Baris formulir ala buku kas dengan garis aktif berwarna (`Tanggal` & `Jam 24h`, `Total` + tombol `Biaya` pada Transfer, `Kategori / Sub-Kategori`, `Aset` / `Uang keluar` <-> `Uang masuk`, `Catatan`, chip tag `#Menandai`, dan `Deskripsi`).
     - Panel bawah pintar yang terhubung langsung:
       - **Keypad Kalkulator** (mendukung `+`, `-`, `000`, `Hapus`, pilihan multi-mata uang cepat, `Selesai`).
       - **Pemilih Kategori 2-Kolom** (kiri: kategori utama ber-emoji, kanan: sub-kategori + tambah sub-kategori cepat + tombol kelola kategori).
       - **Grid Aset 3-Kolom** menampilkan nama kartu/dompet, emoji jenis, saldo ringkas, serta pintasan tambah kartu baru.
     - Tombol **Simpan** dan **Lanjut** selalu tertambat rapi tepat di atas panel bawah agar cepat mencatat beruntun.
     - Sengaja dipertahankan polos tanpa foto latar agar fokus pengguna tidak terganggu.
  3. **Pengelola Kategori & Sub-Kategori (`CategoryManagerScreen`)**:
     - Switch **Fungsi sub kategori** aktif/nonaktif.
     - Tab `Pengeluaran` & `Pendapatan`, daftar kategori dengan jumlah & pratinjau sub-kategori, tambah kategori utama dengan pilihan emoji, serta lembar edit kategori + tambah/ubah/hapus sub-kategori.
  4. **6 Preset Tema Warna & Latar Foto Kustom Selektif**:
     - 6 palet tema (`Emerald Mint`, `Ocean Sapphire`, `Sunset Coral`, `Royal Lavender`, `Amber Gold`, `Monochrome Slate`) untuk Mode Terang dan Mode Gelap.
     - Pemilihan foto latar kustom via `PickVisualMedia` (tanpa izin penyimpanan luas), slider **Lapisan Pelindung Teks**, serta toggle per bagian (**Header Saldo Ringkasan**, **Halaman Ringkasan**, **Halaman Kartu Bank**, **Halaman Analisis**).
     - `TransactionRecorderScreen` dan `CategoryManagerScreen` tetap bersih tanpa foto latar.
- **Status Uji & Build**:
  - [x] Seluruh unit test & Robolectric UI test (`gradle :app:testDebugUnitTest`) lolos.
  - [x] Kompilasi build (`compile_applet`) berhasil untuk pemasangan ke emulator preview.

---

## 7. Pembaruan Tahap 3 — Skip Login Google, Ganti Ikon APK, Widget Layar Utama & Aset Lengkap Custom Show/Hide
- **Permintaan Pengguna**:
  - Login Google bisa dilewati (*skip*) agar pengguna dapat langsung memakai aplikasi dalam mode lokal SQLite dan tetap bisa masuk Google kapan saja untuk sinkronisasi cloud.
  - Fitur **ganti ikon aplikasi (launcher)** sesuai selera pengguna.
  - Penambahan **Widget Layar Utama Android** untuk memantau saldo dan mencatat transaksi cepat.
  - Perluasan jenis **Aset** tidak hanya bank/tunai/e-wallet/kredit, tetapi mencakup **Saham, Crypto, Merchant, Uang Tunai, dan Uang Koin**, lengkap dengan pengaturan **tampilkan atau sembunyikan** per jenis aset maupun per aset individual.
- **Implementasi yang Diselesaikan**:
  1. **Mode Lokal (Skip Login Google) & Migrasi Otomatis**:
     - Tombol `Lewati, Gunakan Mode Lokal` pada `AuthScreen` menyimpan status ke `PreferencesDataStore` (`skippedAuthFlow`) dan menggunakan `LOCAL_GUEST_USER_ID` pada Room SQLite lokal tanpa menyentuh Firestore.
     - Saat pengguna memutuskan masuk dengan akun Google melalui menu **Cadangan & Pengaturan** (`Masuk dengan Google & Sinkronkan`), `FinanceRepository.migrateGuestDataIfNeeded()` memindahkan kartu, transaksi, dan kategori kustom lokal ke UID Google pengguna agar otomatis tersinkron ke Firestore.
  2. **Pengubah Ikon Aplikasi (5 Gaya Ikon Peluncur)**:
     - Menggunakan 5 `<activity-alias>` pada `AndroidManifest.xml` (`.LauncherEmerald`, `.LauncherOcean`, `.LauncherGold`, `.LauncherCoral`, `.LauncherMidnight`) beserta ikon adaptif (`mipmap-anydpi-v26/`) dan ikon raster pre-API 26 (`mipmap-mdpi` s.d. `xxxhdpi`).
     - `AppIconManager` mengaktifkan alias ikon pilihan pengguna lewat `PackageManager.setComponentEnabledSetting` dengan UI pemilih di menu **Cadangan & Pengaturan**.
  3. **Widget Layar Utama Android (`SakuKuWidgetProvider`)**:
     - Widget `RemoteViews` (`widget_sakuku.xml` & `sakuku_widget_info.xml`) menampilkan **Total Saldo Aktif**, ringkasan **Pemasukan & Pengeluaran bulan ini**, tombol segarkan, serta pintasan **+ Pengeluaran** & **+ Pemasukan** yang langsung membuka layar catat transaksi pada tab terkait (`singleTop` + `onNewIntent`).
     - Tersedia tombol **Pasang Widget ke Layar Utama** (`requestPinAppWidget`) di menu **Cadangan & Pengaturan**, serta pembaruan widget otomatis setiap ada perubahan transaksi, aset, mata uang, atau visibilitas.
  4. **8 Jenis Aset & Pengaturan Tampil/Sembunyikan (Room v3)**:
     - `CardType` diperluas menjadi 8 jenis ber-emoji: **Bank / Debit** (`🏦`), **Kartu Kredit** (`💳`), **E-Wallet** (`📱`), **Saham** (`📈`), **Crypto** (`💠`), **Merchant** (`🏪`), **Uang Tunai** (`💵`), dan **Uang Koin** (`🪙`).
     - `SakuKuDatabase` naik ke `version = 3` dengan `MIGRATION_2_3` (kolom `isHidden` pada `cards`), disertai `hiddenCardTypesFlow` di `PreferencesDataStore`, pembaruan `BackupExportManager` (`.mmbak`/`.sqlite`), serta pembaruan `firestore.rules`, `firebase-blueprint.json`, dan `FirestoreDtos`.
     - Halaman **Aset** (`CardsScreen`) dilengkapi chip filter 8 jenis aset, tombol **Atur Tampilan Aset** (`AssetVisibilityBottomSheet`) untuk toggle tampil/sembunyikan per jenis aset maupun per aset individual, serta tombol cepat mata pada setiap kartu.
     - Ringkasan saldo beranda (`OverviewScreen`), widget, dan grid pilihan aset saat catat transaksi hanya menghitung & menampilkan aset yang berstatus tampil (*visible*).
- **Status Uji & Build Tahap 3**:
  - [x] `gradle :app:testDebugUnitTest` (unit test & Robolectric UI test termasuk skip login, 8 jenis aset, ikon aplikasi, dan widget) lolos 100%.
  - [x] `firestore.test.js` & deployment `firestore.rules` terverifikasi.
  - [x] `compile_applet` berhasil.

---

## 8. Perbaikan Error `SurfaceSyncGroup` Timeout (`VRI[LauncherOcean]`)
- **Penyebab yang Ditemukan**:
  1. `AppIconManager.applyIconStyle()` memanggil `PackageManager.setComponentEnabledSetting()` sebanyak 5 kali secara sinkron di Main Thread saat layar masih aktif (`foreground`), serta menonaktifkan `<activity-alias>` yang sedang berjalan (`LauncherOcean`), sehingga memicu resync WindowManager (`wmsSync-VRI[LauncherOcean]`) dan timeout `SurfaceSyncGroup` 1000ms.
  2. Pada `MainActivity`, `skippedAuthFlow` memakai nilai awal `false` sehingga saat aplikasi sudah dalam mode lokal tetap sempat me-render `AuthScreen` + memanggil `attemptAutoSignIn` sekilas sebelum bertukar layar ke beranda.
  3. Pengecekan `File.exists()` untuk foto latar dilakukan berulang di dalam komposisi tanpa `remember`.
- **Perbaikan yang Diterapkan**:
  - `AppIconManager` kini menjadwalkan perubahan ikon (`scheduleIconStyle`) dan baru menerapkannya secara asinkron di `Dispatchers.IO` pada `MainActivity.onStop()` (saat pengguna keluar ke layar utama dan bukan pergantian konfigurasi), mengaktifkan alias baru lebih dahulu sebelum menonaktifkan alias lama, serta melewati komponen yang statusnya sudah sesuai.
  - `SakuKuAppRoot` menunggu pembacaan awal `skippedAuthFlow` (`initialValue = null`) agar tidak memicu flash layar login saat mode lokal aktif.
  - Memoized pengecekan `File.exists()` di `BackgroundWrapper`, `OverviewScreen`, dan `BackupSettingsScreen`, serta memindahkan `ensureDefaults`/`migrateGuestDataIfNeeded` di `MainViewModel.init` ke `Dispatchers.IO`.

