# Catatan tampilan FerTune di Android (aplikasi Capacitor)

Dibaca sebelum mengubah tampilan HP. Pemeriksaan pertama: 22 Des 2026, versi 2.0.11, 59 layar × 9 ukuran (tegak & miring).

## Penyebab utama tombol tertutup
1. Aplikasi Android menggambar sampai ke balik jam, poni kamera, dan tombol sistem (WebView 140 ke atas). Tinggi halaman
   dulu tidak dikurangi bagian itu, jadi tombol paling bawah terdorong ke balik menu.
2. Posisi miring hanya setinggi ±360–410 px, tetapi tampilannya masih susunan tegak.

## Sudah diperbaiki (`fertune-v259`)
| Layar | Dulu | Sekarang |
|---|---|---|
| Tuner, Metronome | Aktifkan mikrofon / Mulai separuh di balik menu | selalu di atas menu; miring = dua kolom |
| Metronome + Naik otomatis | Mulai tidak terlihat di layar pendek | terlihat |
| Latihan langkah 5 | Kembali menutupi Mulai berlatih | Kembali dan Mulai berlatih sebaris |
| Menu bawah (miring) | masuk ke balik poni / tombol sistem | bergeser ke dalam, lebih tipis |
| Jeda, Sambungkan alat musik, halaman gunung | tertutup jam / tombol sistem | diberi jarak |
| Dialog (Playlist, Hapus, Bikin Partitur Baru, gambar, audio, ekspor) | tertutup menu, atau Batal/Tutup di luar layar | di atas menu dan bisa digulir |
| Menulis partitur (miring) | hanya kertas terlihat, tuts piano di bawah layar | kertas di kiri, tuts & nilai not di kanan |
| Pilihan mode Vokal di HP 360 px | baris melebar keluar layar | muat |
| Arcade di layar 360 px | centang Tempo & PLAY terhimpit | muat |
| HP kecil miring (tersisa 556 px, temuan emulator) | masih susunan tegak; Bunyikan nada & pilihan Arcade keluar layar | dua kolom, muat |
| Mode Vokal dengan huruf HP diperbesar (temuan emulator) | tombol Urutan keluar layar | muat |
| Arcade sesudah mengetik nama karakter (`fertune-v260`) | layar bergeser ke kiri, huruf A dan N di Pilih level terpotong | kembali lurus sendiri |
| Layar masuk (miring) | tombol Masuk di bawah layar | terlihat |
| Kebijakan Privasi di Pengaturan / Partitur Saya | tertutup menu | bisa digulir sampai terlihat |
| Sesudah HP diputar / keluar Arcade | posisi tombol memakai ukuran lama | diukur ulang otomatis |

Semua hanya di HP (`body.mob`). Tampilan PC diperiksa identik piksel: 9 layar × 4 ukuran.

## Untuk perbaikan berikutnya
- [ ] Pengaturan › Izin alat musik masih menulis "izin Chrome"; di aplikasi seharusnya "izin HP".
- [ ] Hapus akun: kotak pilihan alasan masih kecil (13 px); barisnya sudah lebih tinggi sehingga mudah diketuk.
- [ ] Layar 640×360 (sangat kecil) miring: cord, lirik, dan urutan birama menyisakan sedikit ruang untuk kertas; perlu digulir.
- [ ] Huruf HP diperbesar 115%: tulisan "Interlude" di Struktur lagu masih sedikit melewati tombolnya.
- [ ] Dialog audio di layar miring setinggi 360 px: tombol Tutup perlu sedikit digulir.
- [ ] PC: dialog Playlist / Hapus partitur berada di bawah menu utama (dalam `.app` z-index 1). HP sudah diperbaiki.
- [ ] Belum diperiksa: tema Dark & Biru Laut, tablet, HP lipat, kartu Langganan versi gratis, keyboard HP saat mengetik.
- [ ] Cek di HP sungguhan dengan WebView 140+ (emulator GitHub masih WebView 113 dan 133, lihat di bawah).

## Aturan supaya tidak terulang
- Tombol `position:fixed/absolute` baru di HP wajib memakai `--iT --iR --iB --iL` (jarak sistem atas/kanan/bawah/kiri) dan,
  bila di atas menu bawah, `--mBot`.
- Aturan posisi miring ditaruh di `@media (orientation:landscape) and (max-height:600px) and (min-width:520px)` (HP 640 px dengan tombol sistem di samping tinggal 556 px).
- Tinggi setelah dikurangi menu dan jam di HP kecil miring hanya ±250 px: selalu uji 640×360 dan 740×360.

## Cara menguji
Alat ada di branch **`uji-emulator`** folder `uji/` (JANGAN digabung ke `main`).
- **Emulator Android sungguhan**: salin `index.html` & `sw.js` ke branch itu lalu push. GitHub Actions "Uji emulator" (±15 menit)
  menjalankan APK uji di Android 14 dan 16, memotret semua layar, dan mendorong hasil ke branch `uji-hasil-sesudah-<api>-<ukuran>`
  (`log.txt`, foto). Akun uji tiruan, Supabase diblokir.
- **Simulasi cepat (±2 menit per ukuran)**: `node uji/lokal.js p-besar,l-kecil` (Playwright; meniru jarak jam/poni/tombol sistem; `BESAR=1` = huruf HP 115%).
  `node uji/pc.js` = PC harus identik, `node uji/putar.js p-besar` = HP diputar bolak-balik.
- `TEKS TERPOTONG` pada tombol merah (`#start`, `#splay`, `#pgo`) = kilau animasi, bukan masalah.
  `TERTUTUP … <= #wxFmt` = menu format unduh yang memang menutupi pengaturan.
- Emulator GitHub memakai WebView < 140: Android memberi jarak sendiri, jadi masalah "di balik jam/poni" hanya terlihat di simulasi.
