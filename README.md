# Cuaca Lokasi

Aplikasi Android sederhana untuk melihat cuaca dan event langit berdasarkan lokasi GPS, pencarian kota/kecamatan.

## Download

APK siap install tersedia di halaman **Releases** repository ini.

## Fitur

- Cuaca sekarang: suhu, kondisi, rasa suhu, kelembapan, angin, dan peluang hujan 3 jam
- Prakiraan 12 jam ke depan
- Prakiraan 7 hari ke depan
- GPS HP atau pencarian lokasi, dan penyimpanan lokasi terakhir
- Fase Bulan, iluminasi, purnama/bulan baru berikutnya
- Gerhana terdekat dan peluang terlihat dari lokasi
- Matahari terbit/terbenam dan fun fact langit
- Halaman jadwal shalat berdasarkan lokasi dengan metode Kementerian Agama RI (data Aladhan)
- Data cuaca dari Open-Meteo

Prakiraan model ini bukan peringatan resmi BMKG.

## Build dari source

Butuh JDK 17 dan Android SDK dengan platform Android 34 serta build-tools 34.0.0.

```bash
export JAVA_HOME=/path/ke/jdk17
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_SDK_ROOT="$HOME/Android/Sdk"
./build.sh Cuaca-Lokasi.apk
```

Script build membuat debug keystore lokal bila belum ada. File `build/`, APK hasil build, dan keystore tidak ikut disimpan ke Git.
