# Catatan masukan penguji & perubahan (untuk pengajuan Produksi)

Setelah uji tertutup selesai (minimal 12 penguji, 14 hari), Play Console meminta **Ajukan akses produksi**
dan menanyakan beberapa hal, antara lain:

- *Ringkasan masukan dari penguji dan cara mengumpulkannya*
- *Perubahan apa yang dibuat berdasarkan hasil uji tertutup*
- *Bagaimana memutuskan aplikasi siap produksi*

Setiap masukan penguji + perubahan yang dibuat **dicatat di sini** (terbaru di bawah), supaya saat mengisi
formulir itu tinggal disalin. Jawaban di formulir boleh bahasa Inggris; draf bahasa Inggris ada di tiap entri.

Cara masukan dikumpulkan: email masukan uji tertutup **fertune.support@gmail.com** dan pesan langsung
dari penguji ke Ferdi.

---

## 1. Halaman Pengaturan terlalu panjang (10 Nov 2026)

**Masukan penguji:** halaman Pengaturan menampilkan semua bagian (Langganan, Akun, Izin, Tema, Bantuan)
berderet ke bawah sehingga terasa berat dan melelahkan untuk di-scroll. Saran: jadikan menu bertingkat;
pisahkan Langganan jadi tombol/halaman sendiri; Akun & Bantuan dibuat ringkas.

**Perubahan (PR #192, tayang 10 Nov 2026, `fertune-v200`):**
- Halaman awal Pengaturan sekarang hanya daftar menu (Akun, Izin alat musik, Tampilan, Bantuan,
  Kebijakan Privasi, Syarat & Ketentuan), masing-masing dengan keterangan singkat (email, status izin, tema).
- Tiap menu membuka halamannya sendiri dengan tombol "◀ Pengaturan"; tombol Kembali Android kembali ke daftar.
- Langganan dipindah ke halaman sendiri, dibuka lewat spanduk "Langganan: Gratis — Upgrade ke Premium".
- Akun: form masuk langsung tampil bila belum masuk; "Hapus akun" dilipat.
- Bantuan: topik berbentuk baris dengan panah, satu topik terbuka sekaligus.

**Draf jawaban (Inggris):**
> A tester reported that the Settings screen was too long: subscription info, account, permissions, theme and
> help were all stacked on one scrolling page, which felt heavy. We redesigned Settings into a nested menu:
> the main screen is now a short list (Account, Instrument permissions, Appearance, Help, Privacy Policy,
> Terms) with a one-line status under each item, and each item opens its own page with a back button
> (Android back also returns to the list). The subscription details moved to a dedicated page opened from a
> compact "Plan: Free — Upgrade" banner, the sign-in form only appears on the Account page, account deletion
> is collapsed, and Help topics are shown as expandable rows with only one open at a time.

---

## 2. Pemeriksaan menyeluruh sebelum produksi (10 Nov 2026)

**Sumber:** audit internal (kestabilan, keamanan, tampilan) selama uji tertutup.

**Perubahan (PR #194 `fertune-v201` dan PR berikutnya `fertune-v202`):**
- Data partitur yang rusak tidak lagi membuat aplikasi macet; isian teks disaring.
- Pembaruan aplikasi tidak lagi memuat ulang halaman di tengah permainan.
- Aplikasi ditinggal ke latar: permainan dijeda dan mikrofon dimatikan otomatis.
- HP dipakai bergantian: partitur satu akun tidak ikut terunggah ke akun lain.
- Editor Partitur di HP: menu bawah disembunyikan supaya tuts piano tidak tertutup.
- Latihan: tombol "Seperti terakhir" (langsung ke soal), teks lebih kontras, layar kecil 320×568 dirapikan.

**Draf jawaban (Inggris):**
> During closed testing we also ran an internal stability, security and usability review. We hardened loading of
> saved data so a corrupted item can no longer prevent the app from starting, sanitized user-entered text, and made
> app updates wait until the user is not in the middle of a game. The app now pauses the game and releases the
> microphone when it goes to the background. On shared phones, one account's cloud-saved scores are no longer
> uploaded to another account. On phones, the score editor hides the bottom navigation so the on-screen piano is
> fully visible, the practice flow got a "same as last time" shortcut, text contrast was improved, and the tuner
> layout was fixed for very small screens (320×568).


---

## 3. Animasi "tahan" terpotong di not penuh akhir lagu (11 Nov 2026)

**Masukan penguji:** di Arcade, animasi tekan-lama (tahan tuts) pada not penuh terpotong keluar layar — hanya terjadi
bila not penuh itu berada di bagian akhir (ending).

**Perubahan (`fertune-v206`):** bilah animasi tahan untuk not terakhir di sebuah baris sekarang berhenti di garis birama
sesudahnya (tidak lagi memanjang melewati tepi partitur); bila ruangnya sempit, bilah dimulai sedikit lebih ke kiri dan
angka hitungan yang terlalu rapat diringkas.

**Draf jawaban (Inggris):**
> A tester reported that the "hold the key" animation on a whole note was cut off at the edge of the screen when that
> note was the last one of the piece. The hold-progress bar is now limited to the final bar line of the line it is on,
> so it always stays fully visible; in tight spaces it starts slightly further left and the beat counters are simplified.

**Lanjutan (`fertune-v207`, permintaan Ferdi):** animasi tahan untuk not ½ dan not penuh dibuat seperti kembang api:
bilah berwarna api, ujungnya memercikkan bunga api selama tuts ditahan, dan saat berhasil meledak kembang api kecil
warna-warni (tetap di dalam layar).
> We also made the hold animation more rewarding: while a half or whole note is held, the progress bar burns like a
> sparkler, and a small firework bursts when the note is held long enough (kept fully on screen; disabled when the
> system "reduce motion" setting is on).

---

## 4. Laporan "sempat kres" → pemeriksaan menyeluruh (23 Nov 2026)

**Masukan penguji:** aplikasi "sempat kres".

**Pemeriksaan:** semua menu diuji otomatis sebagai pengguna (±25 sesi acak ±14.000 ketukan di HP/tablet/PC, mode gratis,
Premium, aplikasi Play; Arcade 10 menit dengan keyboard MIDI tiruan; Partitur, ekspor, impor audio, offline, langganan Play
tiruan, data penyimpanan rusak). Ditemukan:
1. **Partitur kosong setelah aplikasi dibuka ulang** (sejak `fertune-v203`, 10 Nov): dua fungsi bernama sama `cleanNotes`
   (pengaman partitur & pembersih not impor audio) saling menimpa, sehingga saat dibuka semua not partitur terbuang dari
   memori dan terhapus permanen pada penyimpanan berikutnya (juga di cloud bila masuk akun).
2. Data level Arcade yang rusak (angka negatif) membuat aplikasi gagal menyala.

**Perubahan (`fertune-v226`):** fungsi impor audio diganti nama (`bpCleanNotes`), level Arcade dari penyimpanan dibatasi
A1–Z9. Partitur yang masih utuh di penyimpanan HP tampil lagi; yang sudah terlanjur tersimpan kosong tidak bisa dipulihkan.

**Draf jawaban (Inggris):**
> A tester reported a crash. We ran a full automated review of every screen (thousands of simulated taps on phone, tablet
> and desktop, long Arcade sessions with a virtual MIDI keyboard, offline mode, simulated Play billing and corrupted local
> data). We found and fixed a bug where saved scores could appear empty after reopening the app (two internal functions
> had the same name), and made the app start safely even if stored game-progress data is corrupted.

**Lanjutan (`fertune-v227`, pengaman tambahan dari pemeriksaan yang sama):**
- Mikrofon terputus di tengah latihan (headset dicabut, telepon masuk, aplikasi lain memakai mikrofon): dulu aplikasi
  mengira mikrofon masih aktif dan semua not jadi "Terlewat"; sekarang mikrofon dimatikan dengan benar, permainan dijeda,
  dan muncul pesan untuk menyambung lagi.
- Partitur di cloud yang terlanjur kosong karena bug di atas tidak lagi menimpa salinan yang masih utuh di HP lain;
  salinan HP itu dikirim ulang ke cloud.
- Pengaman kecil: "Mulai berlatih" tanpa soal yang siap membuat soal baru (bukan galat); ekspor PDF/gambar yang gagal
  tidak membuat tombol Unduh macet.
> Additional safeguards: if the microphone disconnects during practice (headset unplugged, incoming call), the app now
> pauses and asks the user to reconnect instead of marking every note as missed; scores that were emptied in the cloud by
> the bug above no longer overwrite intact copies on other devices; and a failed PDF/image export no longer leaves the
> download button stuck.

---

## 5. Tombol kadang sulit dipencet (23 Nov 2026)

**Masukan penguji:** tombol kadang sulit dipencet.

**Penyebab:** tombol "jelly" mengecil saat ditekan (sampai 90%). Bila jari menekan dekat pinggir tombol, saat jari diangkat
posisinya sudah di luar tombol yang sedang mengecil, sehingga browser tidak menganggapnya klik (animasi berjalan, tetapi
jendela tidak terbuka). Uji otomatis mengetuk pinggir semua tombol di 10 layar: ±15–23% ketukan pinggir gagal di HP, ±20% di PC.

**Perubahan (`fertune-v228`):** "penjaga ketukan": kotak tombol dicatat sebelum mengecil; kalau jari diangkat masih di dalam
kotak asli itu (tanpa menggeser) tetapi klik tidak sampai, klik dikirim ke tombol itu. Tampilan & animasi tombol tidak
berubah. Diuji ulang: ketukan pinggir yang gagal turun ke ±0, tanpa klik dobel, menggeser layar tidak dianggap klik.

**Draf jawaban (Inggris):**
> Testers reported that buttons were sometimes hard to press. Our buttons play a short "squeeze" animation when pressed;
> when a finger landed near the edge, it ended up outside the shrinking button on release, so the tap was ignored. We now
> remember each button's original area when it is pressed and accept the tap if the finger is released inside it. Automated
> edge-tap tests on every screen went from roughly 1 in 5 missed edge taps to essentially none, with no double taps.

---

## 6. Tombol "Edit urutan" sulit dicari + pesan daftar akun menyesatkan (27 Nov 2026)

**Masukan penguji:** tombol Edit urutan (memindah/menyalin birama) di Partitur tidak kelihatan, sulit dicari.

**Penyebab:** di HP tombol itu tersembunyi di dalam "🧰 Alat lainnya" di bagian paling bawah halaman (di bawah tuts piano);
di PC terselip di antara banyak tombol Struktur lagu.

**Perubahan (`fertune-v239`, PR #232):** HP: tombol **🔀 Urutan** di baris atas editor (sebelah Tulis / Rekam / Cord);
PC: tombol **🔀 Urutan birama** di bilah cepat tepat di atas partitur. Ditemukan saat pengujian ulang alur akun: daftar dengan
email yang sudah terdaftar dulu menampilkan "Akun dibuat! Buka email…" padahal email tidak pernah datang; sekarang tampil
"Email ini sudah terdaftar". Pesan galat masuk (email belum diverifikasi, terlalu banyak percobaan) kini bahasa Indonesia.

**Draf jawaban (Inggris):**
> Testers said the "reorder bars" tool in the score editor was hard to find: on phones it was hidden in a collapsed
> "more tools" panel at the bottom of the screen. We added a clearly visible "Reorder" button to the editor's top bar on
> phones and to the quick toolbar above the score on desktop. While re-testing the account flow we also fixed sign-up with
> an already-registered email (it wrongly said a verification email had been sent) and translated the remaining English
> sign-in error messages into Indonesian.

---

## 7. TAB gitar di Latihan & Arcade (28 Nov 2026)

**Masukan:** permintaan supaya Latihan dan Arcade yang memakai Gitar juga menampilkan tablatur (TAB), tidak hanya not balok /
not angka (sebelumnya TAB hanya ada di menu Partitur).

**Perubahan (`fertune-v241`, PR #235):** saat pemain memilih Gitar, di bawah not muncul baris TAB (6 senar + nomor fret),
di pratinjau soal maupun di layar berlatih, untuk Acak, Custom, Partitur saya, dan semua level Arcade. Ada saklar
"🎸 TAB gitar" (bawaan menyala) di kartu Tempo Latihan & Arcade; saklar ini menggantikan "Tuts petunjuk" yang hanya berlaku
untuk piano, sehingga layar Arcade tetap muat satu layar. Cara menilai nada tidak berubah.

**Draf jawaban (Inggris):**
> Guitar players asked for tablature in the practice and arcade modes, which previously showed only standard or numbered
> notation (tablature existed only in the score editor). When Guitar is selected, every exercise and arcade level now shows a
> TAB staff (string and fret numbers) under the notes, both in the preview and on the playing screen, with a "Guitar TAB"
> toggle (on by default). Note detection and scoring were not changed.

---

## 8. Perbaikan masuk dan daftar akun (28 Des 2026)

**Masukan penguji:** "Gabisa masuk" (21 sampai 25 Nov 2026, tanpa keterangan HP atau versi). Sebab laporan itu sendiri TIDAK
terbukti; dua laporan pertama masuk sebelum akun diwajibkan. Pemeriksaannya menemukan tiga masalah lain yang nyata.

**Perubahan (`fertune-v276`):**
- HP dengan Chrome/WebView di bawah versi 85 dulu tidak bisa masuk sama sekali; sekarang bisa (diuji di simulasi mulai Chrome 70).
- Daftar lewat email: petunjuk sesudah daftar diperbaiki, ditambah tombol "Saya sudah verifikasi" dan "Kirim ulang".
- Masuk dengan Google yang batal sekarang menampilkan pesan.

**Draf jawaban (Inggris):**
> A tester reported being unable to get in, without device details. We could not reproduce that exact report, but reviewing the
> whole sign-in flow uncovered three real problems, now fixed: sign-in did not work on devices with an outdated WebView
> (below version 85), the instructions after email sign-up were misleading in the app (we added "I have verified" and
> "Resend email" buttons), and a cancelled Google sign-in gave no feedback.
