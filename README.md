# Cuaca Lokasi

Aplikasi Android cuaca, jadwal shalat, dan langit berdasarkan lokasi GPS atau pencarian kota/kecamatan. Native Java tanpa dependensi eksternal.

## Download

APK siap install tersedia di halaman **Releases** repository ini.

## Fitur

- **Animasi langit** di header yang mengikuti kondisi cuaca dan siang/malam: matahari berputar/berdenyut, awan melayang, hujan jatuh, kilat berkedip, bintang berkelip dan Bulan saat malam cerah. Animasi berhenti saat aplikasi tidak aktif.
- **Cuaca sekarang** (suhu, kondisi, rasa suhu, kelembapan, angin, peluang hujan 3 jam), prakiraan 12 jam dan 7 hari, dari Open-Meteo.
- **Skor Langit Jernih 0–100**: peluang lihat gunung, bintang, dan Bulan dari tutupan awan malam, kelembapan, jarak pandang, AQI/PM2.5 (Open-Meteo Air Quality), dan cahaya Bulan.
- **Radar hujan** RainViewer di atas peta OpenStreetMap (WebView + Leaflet), dengan marker lokasi.
- **Jadwal shalat** metode Kementerian Agama RI (data Aladhan): Imsak–Isya, tanggal Masehi/Hijriah, shalat berikutnya dan sisa waktunya.
- **Notifikasi adzan**: tepat waktu atau 10 menit sebelum, bisa dimatikan per waktu shalat. Memakai AlarmManager (exact bila diizinkan, fallback inexact), dipasang ulang setelah HP restart.
- **Widget home screen**: lokasi, suhu, kondisi, peluang hujan, dan shalat berikutnya.
- **Kalender langit**: fase Bulan dan milestone berikutnya, puncak hujan meteor tahunan, gerhana terdekat dan peluang terlihatnya. Konjungsi planet tidak ditampilkan karena butuh efemeris presisi.
- **Mode Baca Awan**: pilih bentuk awan, dasar awan, angin, dan perubahannya untuk skor hujan 1–3 jam, dibandingkan dengan peluang hujan Open-Meteo.
- **Mode offline**: cache cuaca terakhir dan jadwal shalat bulan ini + bulan depan (≥30 hari ke depan) ditampilkan saat offline dengan label waktu cache.
- **Catatan pengamatan**: teks + lokasi + waktu + kondisi saat itu, opsi lampiran foto, bisa dihapus.
- **Mode gelap**: Terang / Gelap / Ikuti sistem, tersimpan.
- Lokasi GPS atau pencarian kota/kecamatan; lokasi terakhir tersimpan.

Prakiraan model ini bukan peringatan resmi BMKG. Jadwal masjid setempat bisa berbeda 1–2 menit karena ihtiyati.

## Build dari source

Butuh JDK 17 dan Android SDK dengan platform Android 34 serta build-tools 34.0.0.

```bash
export JAVA_HOME=/path/ke/jdk17
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_SDK_ROOT="$HOME/Android/Sdk"
./build.sh Cuaca-Lokasi.apk
```

Script build membuat debug keystore lokal bila belum ada. File `build/`, APK hasil build, dan keystore tidak ikut disimpan ke Git.
