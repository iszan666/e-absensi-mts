# E-Absensi MTs Al-Hikmah — Tahap 3: Peran Admin & Guru (RBAC) serta Manajemen Data

Penambahan sistem kontrol akses berbasis peran (**Admin** dan **Guru**), verifikasi daftar email resmi yang diizinkan masuk, **Panel Admin** untuk mengelola kelas, siswa (termasuk impor CSV), dan penugasan wali kelas, serta pembaruan **Firestore Security Rules** agar guru hanya dapat mengakses dan menginput absensi pada kelas yang diampunya.

## User Review & Critical Decisions

> [!IMPORTANT]
> Keputusan utama yang telah dikonfirmasi untuk fitur **Admin & Guru**:

- **Inisialisasi Admin Utama Pertama**: Pengguna pertama yang masuk ke aplikasi (ketika konfigurasi sistem belum ada) secara otomatis didaftarkan sebagai **Admin Utama**. Selanjutnya, hanya email yang terdaftar di daftar pengguna sebagai **Admin** atau **Guru** aktif yang diizinkan mengakses aplikasi.
- **Aturan Pengampu Kelas (1 Kelas = 1 Guru/Wali Kelas)**: Setiap kelas diampu oleh tepat satu guru/wali kelas (`waliGuruEmail` pada dokumen `kelas`). Admin memiliki akses penuh ke seluruh kelas, sedangkan Guru hanya dapat melihat dan mengisi absensi untuk kelas yang diampunya.
- **Impor CSV Siswa Ganda (Pilih File & Tempel Teks)**: Admin dapat mengimpor data siswa secara massal menggunakan format kolom `nis, nama, kelas` baik dengan memilih file `.csv`/`.txt` dari penyimpanan HP maupun menempelkan (*paste*) teks CSV langsung di dalam aplikasi.

---

## 1. Overview & Core Concept

- **Verifikasi Email Terdaftar (Whitelist Gate)**:
  - Saat pengguna berhasil login dengan Google, sistem memeriksa dokumen koleksi `pengguna/{email}` (dengan email huruf kecil sebagai ID dokumen).
  - Bila dokumen `pengaturan/bootstrap` belum pernah dibuat, pengguna pertama otomatis menjadi `ADMIN` dan sistem menginisialisasi `pengaturan/bootstrap` beserta data awal Kelas 7, 8, dan 9.
  - Bila sudah ada Admin, pengguna yang emailnya tidak terdaftar (atau dinonaktifkan) akan melihat layar **"Akses Belum Terdaftar"** dengan informasi email mereka dan tombol **Keluar**, serta ditolak oleh *Firestore Security Rules*.
- **Kapabilitas Admin**:
  - **Kelola Kelas & Wali Kelas**: Tambah kelas baru, edit nama/tahun ajaran/urutan kelas, serta pilih 1 Guru pengampu (wali kelas) untuk setiap kelas.
  - **Kelola Siswa**: Tambah siswa, edit nama & NIS, aktifkan/nonaktifkan siswa (tanpa menghapus riwayat absensi), pindahkan siswa ke kelas lain (satu per satu atau massal), dan **Impor CSV** (`nis, nama, kelas`).
  - **Kelola Guru & Admin**: Daftarkan email Google guru/admin baru, ubah peran (`GURU` / `ADMIN`), aktifkan/nonaktifkan akses, dan atur kelas yang diampu.
- **Kapabilitas Guru**:
  - Di Beranda, Input Absensi, dan Rekap Bulanan, guru hanya melihat daftar kelas yang `waliGuruEmail`-nya sesuai dengan email akun Google mereka.

---

## 2. User Experience & Visual Design

### Alur Pengguna & Navigasi Baru
1. **Gerbang Verifikasi PeranSetelah Login**:
   - Memeriksa profil email pengguna di koleksi `pengguna/{email}`.
   - Menampilkan lencana peran di bagian atas Beranda: **"Admin Madrasah"** (emas) atau **"Guru / Wali Kelas"** (zamrud).
   - Jika pengguna adalah **Admin**, muncul tombol **"Panel Admin"** di TopAppBar Beranda untuk membuka pusat manajemen data.
2. **Panel Admin (3 Tab Terstruktur)**:
   - **Tab 1: Kelas & Pengampu**:
     - Daftar seluruh kelas (Kelas 7, 8, 9, dst.) lengkap dengan nama guru pengampu saat ini.
     - Tombol **"Tambah Kelas"**, **"Edit Kelas"**, dan **"Atur Guru Pengampu"** (memilih dari daftar guru terdaftar).
   - **Tab 2: Data Siswa & Impor CSV**:
     - Filter berdasarkan kelas dan status (*Aktif* / *Nonaktif* / *Semua*).
     - Setiap baris siswa memiliki aksi cepat: **Edit Nama/NIS**, **Pindah Kelas**, dan **Toggle Aktif/Nonaktif**.
     - Tombol **"Tambah Siswa"** dan **"Impor CSV"** (membuka dialog dengan pilihan **Pilih File CSV dari HP** atau **Tempel Teks CSV** berformat `nis, nama, kelas`).
   - **Tab 3: Daftar Guru & Hak Akses**:
     - Daftar email guru dan admin yang diizinkan masuk.
     - Tombol **"Tambah Guru/Admin"** (input email Google, nama lengkap, peran `GURU`/`ADMIN`, dan pilihan kelas yang diampu).
3. **Layar Beranda Khusus Guru**:
   - Hanya menampilkan kartu kelas yang diampu oleh guru tersebut.
   - Jika guru belum ditugaskan ke kelas mana pun oleh Admin, tampil pesan informatif *"Anda belum ditugaskan mengampu kelas. Silakan hubungi Admin MTs Al-Hikmah."*

---

## 3. Key Product Decisions & Trade-Offs

- **Keputusan 1: Dokumen `pengguna/{email}` & `pengaturan/bootstrap` untuk Keamanan Tanpa Custom Claims**
  - *Pendekatan*: Karena token Firebase Auth standar tidak membawa *custom claims*, kita menyimpan daftar pengguna resmi di `/pengguna/{email}` (menggunakan `request.auth.token.email.lower()` yang terverifikasi) dan mengunci klaim admin pertama dengan dokumen `/pengaturan/bootstrap` (`allow create: if !exists(...)`).
  - *Alasan*: Memungkinkan *Firestore Security Rules* memverifikasi secara langsung di sisi server apakah pemanggil adalah Admin aktif (`isAdmin()`) atau Guru aktif (`isGuru()`), serta memeriksa apakah kelas tersebut diampu oleh email guru yang bersangkutan tanpa celah eskalasi hak akses (*privilege escalation*).
- **Keputusan 2: Denormalisasi `waliGuruEmail` pada `kelas`, `siswa`, dan `absensi`**
  - *Pendekatan*: Menyimpan field `waliGuruEmail` (email guru pengampu kelas, atau `""` jika belum diatur) pada dokumen `kelas`, `siswa`, dan `absensi`. Saat Admin mengubah guru pengampu suatu kelas, sistem otomatis menyinkronkan `waliGuruEmail` pada dokumen kelas dan siswa di kelas tersebut.
  - *Alasan*: Sesuai aturan *Secure List Queries (Pillar 8)* di Firestore, aturan `allow list` tidak boleh memanggil `get()` per dokumen karena boros kuota dan lambat. Dengan adanya `waliGuruEmail` pada dokumen, kueri milik Guru dapat difilter langsung menggunakan `.whereEqualTo("waliGuruEmail", emailGuru)` dan divalidasi oleh aturan keamanan secara instan (`existing().waliGuruEmail == userEmail()`).

---

## 4. Technical Architecture & Data Strategy

### Diagram Arsitektur & Alur RBAC

```
┌─────────────────────────────────────────────────────────────────────────┐
│                        UI LAYER (Jetpack Compose)                       │
│                                                                         │
│  ┌───────────────┐    ┌──────────────────────────────────────────────┐  │
│  │  LoginScreen  │───▶│        Auth & Role Gate (MainActivity)       │  │
│  └───────────────┘    │ - Cek /pengguna/{email} & Bootstrap Admin    │  │
│                       └───┬──────────────────┬───────────────────┬───┘  │
│                           │ (Tidak Terdaftar)│ (Guru/Admin)      │      │
│                           ▼                  ▼                   ▼      │
│                 ┌─────────────────┐ ┌─────────────────┐ ┌─────────────┐ │
│                 │ UnauthorizedScr │ │  BerandaScreen  │ │ AdminScreen │ │
│                 │ - Info Email    │ │ - Kelas Diampu  │ │ - Tab Kelas │ │
│                 │ - Tombol Keluar │ │ - Input & Rekap │ │ - Tab Siswa │ │
│                 └─────────────────┘ └─────────────────┘ │ - Impor CSV │ │
│                                                         │ - Tab Guru  │ │
│                                                         └─────────────┘ │
└─────────────────────────────────────────────────────────────────────────┘
                                       │
                                       ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                 FIRESTORE SECURITY RULES & COLLECTIONS                  │
│                                                                         │
│  • /pengaturan/bootstrap : Kunci klaim Admin Pertama (create-once)      │
│  • /pengguna/{email}     : { email, nama, peran ('ADMIN'|'GURU'),       │
│                              aktif } -> Hanya Admin bisa tambah/ubah    │
│  • /kelas/{kelasId}      : { nama, tahunAjaran, urutan, waliGuruEmail,  │
│                              waliGuruNama } -> Admin: CRUD;             │
│                              Guru: baca kelas dengan waliGuruEmail-nya  │
│  • /siswa/{siswaId}      : { nama, nis, kelasId, waliGuruEmail, aktif } │
│                              -> Admin: CRUD/Pindah/Impor;               │
│                              Guru: baca siswa kelas yang diampu         │
│  • /absensi/{absensiId}  : { kelasId, tanggal, statusSiswa,             │
│                              waliGuruEmail, ... }                       │
│                              -> Admin: semua; Guru: hanya kelas diampu  │
└─────────────────────────────────────────────────────────────────────────┘
```

### Rincian Aturan Firestore Security Rules Baru
1. **Verifikasi Identitas Email (`userEmail()`)**:
   - Memastikan `request.auth != null && request.auth.token.email is string && request.auth.token.email_verified == true`.
2. **Pemeriksaan Peran Server-Side**:
   - `isAdmin()`: Dokumen `/pengguna/$(userEmail())` ada, `aktif == true`, dan `peran == 'ADMIN'`.
   - `isGuru()`: Dokumen `/pengguna/$(userEmail())` ada, `aktif == true`, dan `peran == 'GURU'`.
3. **Bootstrap Admin Pertama**:
   - Pengguna pertama yang masuk saat `/pengaturan/bootstrap` belum ada diizinkan membuat `/pengaturan/bootstrap` dan `/pengguna/$(userEmail())` dengan `peran == 'ADMIN'` dalam satu transaksi/batch atomik (`existsAfter`). Setelah `/pengaturan/bootstrap` ada, hanya Admin yang dapat menambah atau mengubah dokumen di `/pengguna/{email}`.
4. **Hak Akses Koleksi**:
   - `kelas` & `siswa`:
     - **Baca (`get`, `list`)**: Diizinkan jika `isAdmin()` ATAU (`isGuru()` dan `existing().waliGuruEmail == userEmail()`).
     - **Tulis (`create`, `update`, `delete`)**: Hanya `isAdmin()`.
   - `absensi`:
     - **Baca (`get`, `list`)**: Diizinkan jika `isAdmin()` ATAU (`isGuru()` dan `existing().waliGuruEmail == userEmail()`).
     - **Tulis (`create`, `update`)**: Diizinkan jika `isAdmin()` ATAU (`isGuru()` dan `incoming().waliGuruEmail == userEmail()` serta kelas yang diabsen memang diampu oleh guru tersebut).
