# Serabut.in

Aplikasi Android untuk mempertemukan **pemberi tugas** dengan **penggarap** dan **penyedia jasa** untuk pekerjaan serabutan, dari bersih-bersih rumah sampai desain grafis. Dana pemberi tugas ditahan aplikasi (escrow) dan baru diteruskan ke penggarap setelah hasil kerja disetujui.

Proyek mata kuliah Pengembangan Aplikasi Bergerak, Universitas Islam Indonesia.

## Fitur utama

**Tugas**
- Pasang tugas lengkap dengan kategori, lokasi, jadwal, durasi, foto lampiran, dan bayaran; dana langsung ditahan.
- Cari dan lamar tugas, lalu pemberi tugas memilih satu penggarap dari daftar pelamar.
- Penggarap mengirim foto bukti; pemberi tugas menyetujui atau meminta revisi (dengan batas revisi).
- Sengketa: bila ada masalah, salah satu pihak mengajukan sengketa dan admin memutus pembagian dana (0–100%).
- Rating dan ulasan setelah tugas selesai.

**Jasa**
- Tawarkan jasa dengan beberapa paket harga, pertanyaan brief, dan portofolio.
- Pesan paket atau minta penawaran harga custom dari penyedia jasa.
- Laporkan jasa yang melanggar; admin dapat menolak laporan atau menghapus jasa.

**Keamanan**
- Mode Aman untuk tugas tatap muka: check-in lokasi GPS (radius 200 m), timer, serta tombol telepon dan SMS lokasi ke kontak darurat.
- Verifikasi identitas (KTP dan selfie) yang diperiksa admin.
- Aturan keamanan Firestore membatasi siapa yang boleh membaca dan mengubah setiap data.

**Lainnya**
- Dompet: saldo tersedia, saldo ditahan, isi saldo (simulasi), dan penarikan yang diproses admin.
- Notifikasi dalam aplikasi.
- Konsol admin terpisah: ringkasan antrian, verifikasi, sengketa, penarikan, dan laporan jasa.

## Teknologi

| Bagian | Yang dipakai |
| --- | --- |
| Bahasa | Kotlin |
| Antarmuka | Jetpack Compose, Material 3, Navigation Compose |
| Arsitektur | MVVM (ViewModel + StateFlow), repository, dependency container manual |
| Backend | Firebase Authentication, Cloud Firestore (realtime dan transaksi) |
| Penyimpanan foto | Cloudinary (upload preset unsigned melalui OkHttp) |
| Minimum Android | 9.0 (API 28) |

## Struktur kode

```
app/src/main/java/com/aibot/serabutin/
├── core/        # design system, navigasi, lokasi, utilitas
├── data/        # repository Firestore dan uploader Cloudinary
├── di/          # AppContainer (penyedia dependency)
├── domain/      # model data dan aturan bisnis
├── feature/     # layar per fitur: auth, taskfeed, posttask, review, services,
│                # safemode, wallet, verification, admin, dll.
└── ui/theme/    # warna, tipografi (Inter), bentuk
```

Panduan tampilan (warna, tipografi, ukuran komponen) ada di [DESIGN.md](DESIGN.md).

## Menjalankan proyek

1. Clone repo ini dan buka dengan Android Studio versi terbaru.
2. Buat file `local.properties` di folder utama proyek (file ini tidak ikut di-commit), lalu isi:
   ```properties
   sdk.dir=PATH_KE_ANDROID_SDK
   CLOUDINARY_CLOUD_NAME=nama_cloud_kamu
   CLOUDINARY_UPLOAD_PRESET=nama_upload_preset_unsigned
   ```
3. Gunakan project Firebase sendiri bila perlu: aktifkan Authentication (Email/Password) dan Cloud Firestore, ganti `app/google-services.json`, lalu publikasikan isi [`firestore.rules`](firestore.rules) di Firebase Console.
4. Sync Gradle, lalu jalankan di perangkat atau emulator. Untuk pengalaman paling lancar gunakan build variant **release**.

Akun admin ditentukan oleh dokumen `admins/{uid}` di Firestore. Akun yang uid-nya terdaftar di sana otomatis masuk ke konsol admin.

## Tim

| Nama | Peran |
| --- | --- |
| Raihan Okta Ramadhan | Ketua, fullstack developer (Android dan Firebase) |
| Aurel Aldo Givary Prasetyo | Penggagas ide dan analis kebutuhan |
| Bravestama Isa Arasy | Penguji aplikasi (testing dan pelaporan bug) |
| Muhammad Hilmy At-Tahriri | Perancang antarmuka (UI) |

## Lisensi font

Font Inter dipakai di bawah SIL Open Font License, lihat [licenses/Inter-OFL.txt](licenses/Inter-OFL.txt).
