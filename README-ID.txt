KASIR PINTAR LICENSE GENERATOR (ANDROID)
=========================================

Project Android Studio terpisah untuk membuat lisensi offline yang cocok dengan
LicenseManager pada project Kasir Pintar-redesign-aktivasi-manual-fix1.

CARA BUILD APK
1. Ekstrak ZIP ini.
2. Buka folder KasirPintar-License-Generator di Android Studio.
3. Tunggu Gradle Sync. Dibutuhkan internet pertama kali untuk mengunduh Gradle
   dan dependency AndroidX/Android Gradle Plugin.
4. Pilih Build > Build Bundle(s) / APK(s) > Build APK(s).
5. APK debug akan berada di app/build/outputs/apk/debug/app-debug.apk.

CARA PAKAI DI HP
1. Instal APK Generator hanya di HP milik pemilik/admin.
2. Pindahkan file KasirPintar-license-private.pem ke HP admin.
3. Buka Generator > IMPOR KUNCI PRIVATE (.PEM), pilih file PEM.
4. Pelanggan membuka Kasir Pintar dan mengirim ID perangkatnya kepada admin.
5. Masukkan ID perangkat dan nama toko, tekan GENERATE KODE AKTIVASI.
6. Salin atau bagikan kode kepada pelanggan melalui WhatsApp.

KOMPATIBILITAS
Generator menandatangani payload dengan format:
DEVICE_ID|LIFETIME|RANDOM_NONCE
menggunakan RSA SHA256withRSA dan Base64 URL-safe tanpa padding.
Format ini sesuai dengan generator Python dan LicenseManager pada project Kasir Pintar.

KEAMANAN
- File PEM tidak ditanam ke APK Generator. PEM diimpor dan disimpan di direktori
  privat aplikasi pada HP admin.
- Jangan bagikan APK Generator kepada pelanggan/orang lain.
- Jangan unggah PEM ke GitHub, email publik, atau chat umum.
- Buat backup PEM terenkripsi/offline. Jika hilang, Anda tidak bisa menerbitkan
  lisensi baru yang cocok dengan public key yang sudah tertanam pada APK kasir.
- Penyimpanan lokal aplikasi dilindungi sandbox Android, tetapi perangkat admin
  yang di-root/terkompromi tetap berisiko. Untuk keamanan lebih tinggi, gunakan
  HP admin khusus dan kunci layar.
- Riwayat disimpan lokal di HP. Uninstall aplikasi atau hapus data dapat menghapus
  riwayat; backup manual diperlukan.
- Tidak ada server/internet saat membuat kode setelah APK terpasang dan PEM diimpor.

CATATAN
Aplikasi ini adalah project sumber. Build APK belum diverifikasi pada perangkat
Android Studio pengguna. Lakukan uji dengan ID perangkat uji dan pastikan kode
diterima oleh versi Kasir Pintar yang memakai public key pasangan PEM ini.

ICON APLIKASI
- Ikon launcher sudah dipasang pada AndroidManifest.xml.
- File ikon tersedia untuk kepadatan layar mdpi, hdpi, xhdpi, xxhdpi, dan xxxhdpi.
- Untuk mengganti ikon, ganti file ic_launcher.png dan ic_launcher_round.png pada folder mipmap masing-masing.

PERBAIKAN BUILD
- Properti EditText singleLine telah diperbaiki menjadi isSingleLine.
