# Tasirin TV

Aplikasi TV live sederhana untuk HP Android dan Android TV/STB
(Android 6 ke atas). Buka aplikasi langsung putar, ringan, ramah
remote D-pad — tanpa popup, tanpa iklan, tanpa traktiran.

## Fitur

- **Channel Indonesia siap tonton** — daftar bawaan memakai playlist
  publik [iptv-org](https://github.com/iptv-org/iptv) untuk Indonesia
  (logo, kategori, dan header referer/user-agent per channel ikut dibaca).
- **Cari channel** dan **filter kategori** (Umum, Berita, Hiburan, dst).
- **Favorit** — tekan lama channel untuk menambah/menghapus favorit.
- **Terakhir ditonton** — riwayat channel dan channel terakhir otomatis
  diputar lagi saat aplikasi dibuka.
- **Playlist sendiri** — alamat playlist M3U bisa diganti dari menu
  Playlist; daftar terakhir tersimpan sebagai cache saat offline.
- **Otomatis play** — channel terakhir diputar lagi saat dibuka;
  channel yang mati otomatis dilewati ke berikutnya.
- **Layar penuh** dan ramah remote D-pad: CH +/- ganti channel,
  OK putar, tekan lama untuk favorit.
- Izin hanya `INTERNET` dan `ACCESS_NETWORK_STATE`.

## Catatan sumber siaran

Tasirin TV hanya pemutar. Siaran berasal dari playlist yang dipakai
(bawaan: iptv-org, yang mengumpulkan tautan siaran publik dari
stasiun TV). Ketersediaan tiap channel mengikuti stasiunnya —
sebagian bisa mati, dibatasi wilayah, atau tidak 24 jam.

## Build

Build penuh lewat GitHub Actions (`.github/workflows/build.yml`):
unit test + `assembleDebug`. Tag `vX.Y.Z` membuat GitHub Release
berisi APK.

## Aturan main

Lihat [AGENTS.md](AGENTS.md). Perubahan dicatat di
[CHANGELOG.md](CHANGELOG.md).
