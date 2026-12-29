# AGENTS.md — tasirin-tv

Aturan kerja repo ini (owner: tasirin1):

- Aplikasi Android Kotlin satu modul, paket `id.tasirin.tv`,
  minSdk 23 (STB B860H Android 6), targetSdk 34, compileSdk 34.
  HP dan Android TV/STB sama-sama sasaran; UI ramah D-pad.
- UI dan komentar kode Bahasa Indonesia. Arah pemilik
  2026-12-29: tampilan sederhana, jangan terlalu meniru aplikasi
  lain; yang penting otomatis play, ringan, ramah D-pad.
- Tanpa iklan, tanpa billing/donasi/popup, tanpa SDK pelacak.
  Izin hanya INTERNET dan ACCESS_NETWORK_STATE, kecuali pemilik
  memerintahkan lain.
- Sumber channel bawaan playlist publik iptv-org Indonesia;
  pengguna bisa mengganti alamat playlist M3U sendiri.
  Jangan menanam server/API pihak ketiga yang terkunci tanda
  tangan atau payload terenkripsi milik aplikasi lain.
- Jangan install SDK/toolchain lokal; build penuh lewat GitHub
  Actions. Verifikasi lokal hanya baca/grep/parse.
- Jangan commit secret/keystore.
- Commit gaya `feat:`/`fix:`/`docs:`/`chore:`. Satu tujuan per commit.
- Perubahan kode wajib entri CHANGELOG (Keep a Changelog).
- Rilis = bump versi di `app/build.gradle.kts` + tag `vX.Y.Z`,
  Release berisi tepat 1 APK.
- Audit = baca-saja + temuan `file:baris` + dampak + skenario + level;
  perbaiki = akar masalah, patch minimal, build gagal didahulukan.
- Klaim selesai wajib bukti verifikasi nyata (tes/CI dibaca, cek di
  perangkat pemilik). CI hijau saja bukan bukti selesai.
