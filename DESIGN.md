# DESIGN.md — Pedoman desain Serabut.in

Karakter: **minimalis bergaya Apple**. Bersih, ringan, ringkas, rapi, dekorasi seminimal mungkin.
Semua perubahan UI wajib mengikuti file ini. Ubah file ini hanya setelah disetujui pemilik proyek.

Sumber kebenaran di kode:
- `ui/theme/Type.kt` (huruf), `ui/theme/Color.kt` (warna)
- `core/designsystem/*` (komponen bersama)

## 1. Tipografi

Font: **Inter** (lisensi OFL, `licenses/Inter-OFL.txt`). Jangan memakai SF Pro.
Berat huruf: Regular 400 dan Medium 500. SemiBold 600 hanya bila benar-benar perlu (saat ini tidak dipakai). Bold 700 tidak dipakai.

| Peran | Gaya M3 | Ukuran / baris | Berat |
|---|---|---|---|
| Judul halaman | `headlineMedium` | 22 / 28 | Medium |
| Judul bagian | `titleLarge` | 17 / 22 | Medium |
| Judul kartu, nama | `titleMedium` | 16 / 21 | Medium |
| Judul kecil, harga | `titleSmall` | 14 / 19 | Medium |
| Isi utama, isian | `bodyLarge` | 15 / 21 | Regular |
| Isi | `bodyMedium` | 14 / 20 | Regular |
| Keterangan | `bodySmall` | 12 / 16 | Regular |
| Teks tombol | `labelLarge` | 14 / 18 | Medium |
| Chip, label kecil | `labelMedium` | 12 / 16 | Medium |
| Caption | `labelSmall` | 11 / 13 | Regular |

Aturan:
- Jangan menulis `fontSize` atau `fontWeight` langsung di layar. Pakai gaya di atas.
- Penekanan memakai warna (`primary`, `onSurfaceVariant`), bukan ketebalan.

## 2. Jarak

Skala: **4, 8, 12, 16, 20, 24, 32**. Tepi layar: `ScreenPadding` = 20.
- Antarbagian halaman: 24
- Judul bagian ke isi: 8–12
- Antarkartu dalam daftar: 12
- Isi kartu: padding 12, jarak antarbaris 4

## 3. Ukuran komponen

| Komponen | Ukuran |
|---|---|
| Tombol utama | tinggi 48, sudut 14 (kapsul di layar Masuk) |
| Tombol sekunder / chip pil | tinggi 32–36 |
| Kolom cari | tinggi 44, putih, garis 1dp `outlineVariant`, tanpa bayangan |
| Kolom pilihan (OptionCard, PickerField) | tinggi 48 |
| Baris daftar | min 52, ikon 20–22 |
| Ikon di baris/kartu | 18–24, **tanpa latar berwarna** |
| Avatar | 32 (header/baris), 40 (kartu orang), 64 (profil) |
| Tombol panah bulat | 32–34 |
| Bottom bar | tinggi 56, ikon 22, tombol Buat 44 |
| Kartu | sudut 16, garis 1dp `outlineVariant`, tanpa bayangan |

## 4. Warna dan ikon

- Biru utama dipakai selektif: tombol utama, tautan, item terpilih, header Beranda.
- Latar halaman netral `#F6F7F9`; kartu putih.
- Ikon tidak diberi wadah berwarna. Pengecualian yang punya arti:
  - kotak kategori (warna kategori, transparan 8%)
  - arah transaksi di Dompet (hijau masuk, merah keluar)
- Satu keluarga ikon: **Material Icons Outlined** (`Icons.Outlined.*`, `Icons.AutoMirrored.Outlined.*`). Ikon terisi hanya untuk tab bottom bar yang aktif dan bintang rating.

## 5. Interaksi dan animasi

- Kartu/ubin yang bisa diketuk memakai `Modifier.pressClickable` (mengecil ke 97%, 120 ms) plus ripple.
- Pindah layar: memudar 200 ms + geser 1/12 lebar dari kanan. Pindah tab: memudar saja (160 ms).
- Animasi singkat (≤ 300 ms) kecuali layar Loading. Tidak ada animasi berulang tanpa alasan.
- Saat foto dimuat: kotak abu `SurfaceMuted`, bukan spinner.

## 6. Performa

- Foto dari internet lewat `RemoteImage`: diminta kecil dari Cloudinary (`c_limit,w_1080,q_auto`), di-decode dengan `inSampleSize`, cache dibatasi 1/8 memori.
- Hindari `shadow` dan gradasi besar; pakai garis tipis.
- Uji kelancaran di **build release** (debug memang lebih lambat).

## 7. Yang tidak boleh

- Mengubah logika bisnis, database, API, fungsi tombol, atau struktur navigasi demi tampilan.
- Menghapus fitur.
- Mengganti identitas brand (logo, biru utama).
- Memakai kata dari aplikasi referensi (gig, jagoan, juragan). Istilah kita: tugas, pemberi tugas, penggarap, jasa.
