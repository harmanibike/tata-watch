# Tata Watch

Aplikasi Android pendamping eksperimental untuk menguji komunikasi BLE dengan Aolon GT5 Pro.

## Status versi 0.1.0
- Pemindaian perangkat Bluetooth Low Energy.
- Koneksi GATT ke perangkat yang dipilih.
- Menampilkan service UUID, characteristic UUID, dan properti characteristic.
- Tombol diagnostik untuk mengaktifkan NOTIFY pada characteristic Aolon GT5 Pro AE02.
- Mencatat paket NOTIFY sebagai HEX secara lokal dan menyediakan opsi berbagi log.
- Belum mengirim perintah vendor atau membaca data kesehatan secara otomatis.

## Build APK
Setiap push ke branch `main` menjalankan GitHub Actions. APK Debug tersedia di **Actions → Android CI → Artifacts → tata-watch-debug**.

## Persyaratan
- Android 8.0 (API 26) atau lebih baru.
- Bluetooth aktif.
- Izin perangkat terdekat pada Android 12+; lokasi pada Android 8–11.

## Pengujian
1. Instal APK.
2. Aktifkan Bluetooth dan nyalakan jam.
3. Buka Tata Watch, izinkan akses Bluetooth.
4. Tekan **Pindai Bluetooth**.
5. Pilih Aolon GT5 Pro, lalu tunggu daftar GATT tampil.
6. Setelah service terbaca, tekan **Aktifkan NOTIFY Aolon (AE02)**.
7. Jika jam mengirim data, buka **Riwayat paket** untuk melihat HEX atau membagikan log.
8. Jika AE02 tidak ditemukan atau tidak ada paket, kirim status yang tampil; jangan mengirim WRITE secara manual.

Alamat BLE dapat berubah atau disamarkan oleh sistem. Jangan menganggap alamat yang terlihat selalu tetap.

## Privasi
Data pemindaian ditampilkan lokal dan tidak dikirim ke server.
