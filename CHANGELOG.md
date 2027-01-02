# Changelog

Semua perubahan penting dicatat di sini (Keep a Changelog).

## [Unreleased]

### Security

- Semua GitHub Action di workflow dipin ke SHA commit
  penuh (versi sama, tag dicatat sebagai komentar)
  supaya tag yang digeser pemilik action tidak bisa
  menyuntikkan kode ke CI.

## [0.2.0] - 2026-12-29

Repo dibuat ulang dengan arah sederhana (tidak meniru aplikasi
lain), sumber playlist publik iptv-org Indonesia.

### Added

- Otomatis play saat aplikasi dibuka: channel terakhir, atau
  channel pertama bila belum ada riwayat.
- Channel mati/gagal otomatis dilewati ke channel berikutnya
  (error player atau 12 detik tidak jalan, maks 15 kali).
- Tombol remote CH +/-, media next/previous, dan page up/down
  untuk ganti channel; fokus D-pad awal di channel pertama.

### Changed

- Tampilan disederhanakan: pil Favorit/Terakhir, gembok, dan
  indikator LIVE dihapus; Favorit/Terakhir pindah ke menu gear.
- Lebih ringan: satu player dipakai ulang untuk semua channel,
  dependensi DASH dibuang, timeout koneksi lebih cepat.

## [0.1.4] - 2026-12-29

### Removed

- Fitur auto-close popup Aura TV (layanan aksesibilitas) dicabut
  atas perintah pemilik. Tasirin TV kembali hanya pemutar TV live
  dengan izin INTERNET dan ACCESS_NETWORK_STATE.

## [0.1.3] - 2026-12-29

### Added

- Auto-close popup donasi Aura TV di dalam aplikasi ini: layanan
  aksesibilitas opt-in yang hanya mengawasi paket Aura TV dan
  mengklik tombol "Nanti" begitu popup donasinya terdeteksi
  (wajib ada penanda khas popup, supaya tombol "Nanti" lain tidak
  ikut terklik). APK Aura TV tidak diubah. Aktifkan lewat gear
  pengaturan > "Auto-close popup Aura TV", atau Pengaturan >
  Aksesibilitas > "Tasirin TV — Auto-close Popup Aura".

## [0.1.2] - 2026-12-29

### Changed

- Kontrol player dibuat mirip pola aplikasi TV: logo + nama channel
  + kategori di kiri atas, tombol suara dan bintang favorit di kanan
  atas, prev/play/next besar di tengah, indikator LIVE di kiri
  bawah, gear pengaturan dan ikon layar penuh di kanan bawah, dan
  gembok kunci layar di kiri. Kontrol sembunyi sendiri sesudah
  3,5 detik; ketuk player untuk menampilkannya lagi.
- Urutan channel: stasiun nasional populer di depan (RCTI, GTV,
  Trans7, Trans TV, Indosiar, SCTV, Moji, tvOne, ANTV, MDTV,
  Kompas TV, Metro TV, RTV, TVRI, dst), sisanya urutan playlist.
  MNCTV dan iNews tidak ada di playlist publik iptv-org Indonesia.
- Kartu channel yang sedang diputar berbingkai putih; nama channel
  tampil apa adanya (tidak dipaksa huruf besar).
- Tombol playlist di header dihapus; pindah ke gear pengaturan
  player (playlist, muat ulang, tentang).

## [0.1.1] - 2026-12-29

### Changed

- Tampilan dimiripkan ke pola aplikasi TV pada umumnya: logo
  Tasirin TV + tombol cari bulat + pil kategori "INDONESIA" di
  bawah player, grid 4 kolom kartu logo terang dengan nama channel
  huruf besar, dan dua tombol pil besar Favorit (hijau) / Terakhir
  (oranye) di bawah. Nama channel dan tombol layar penuh kini
  melayang di atas player. Ketuk logo untuk kembali ke Semua;
  ketuk pil yang sedang aktif untuk kembali ke Semua juga.

## [0.1.0] - 2026-12-29

### Added

- Aplikasi Tasirin TV pertama: player Media3 (HLS/DASH) di atas,
  grid channel Indonesia dari playlist publik iptv-org, cari channel,
  filter kategori, favorit (tekan lama), terakhir ditonton + putar
  ulang channel terakhir, ganti alamat playlist M3U sendiri, cache
  playlist untuk offline, layar penuh, dan dukungan D-pad STB/TV.
- Tanpa popup, tanpa iklan, tanpa donasi. Izin hanya INTERNET dan
  ACCESS_NETWORK_STATE.
- Unit test parser M3U dan workflow CI build APK + rilis per tag.
