# Panduan aplikasi Android FerTune versi Capacitor

Mulai Desember 2026, aplikasi FerTune di Play Store dibuat dengan **Capacitor** (folder `app/`), menggantikan
PWABuilder/TWA. Nama paket tetap **`com.gitarsakti.fertune`**, jadi versi ini diunggah sebagai **update** aplikasi
yang sama (pengguna lama tinggal memperbarui, langganan tetap).

## Apa bedanya dengan versi lama (TWA)?

| | TWA (lama) | Capacitor (baru) |
|---|---|---|
| Isi aplikasi | dari fertune.gitarsakti.com | sama, dari fertune.gitarsakti.com (update tampilan tetap cukup `git push`) |
| Keyboard MIDI kabel | lewat Chrome | lewat MIDI bawaan Android (plug-in **FerMidi**) |
| Langganan Premium | Digital Goods API Chrome | Play Billing Library (plug-in **FerBilling**) |
| Masuk dengan Google | tombol Google di web | layar pilih akun Android (plug-in **FerGoogle**) |
| Getar, layar menyala, layar miring | Chrome | plug-in **FerDevice** |
| Izin mikrofon | setelan Chrome | setelan aplikasi Android |
| Perlu Chrome terpasang | ya | tidak |

Yang **wajib update Play Store**: perubahan di folder `app/` (kode Android). Perubahan `index.html` cukup push seperti biasa.

## Cara membuat file .aab (otomatis, tanpa Android Studio)

GitHub Actions membuatnya setiap ada perubahan di folder `app/`, atau bisa dijalankan sendiri:
1. Buka https://github.com/gitarsaktipol/yuner/actions → **Aplikasi Android** → **Run workflow**.
2. Tunggu ±5–10 menit sampai centang hijau, buka hasilnya, bagian **Artifacts**:
   - `fertune-release-aab` → file untuk Play Console.
   - `fertune-release-apk` → bisa dipasang langsung di HP untuk dicoba.
   - `fertune-debug-apk` → versi uji (Masuk dengan Google & langganan tidak jalan di versi ini).
3. Nomor versi (`versionCode`) naik sendiri: 100 + nomor jalannya. Selalu lebih besar dari versi TWA lama.

## Langkah sekali saja (butuh tangan Ferdi)

### 1. Kunci tanda tangan → GitHub Secrets
Play Store hanya menerima update yang ditandatangani **kunci upload yang sama** dengan versi TWA
(file `signing.keystore` + `signing-key-info.txt` dari ZIP PWABuilder, disimpan di tempat rahasia).
Isi di https://github.com/gitarsaktipol/yuner/settings/secrets/actions → **New repository secret**:

| Nama | Isi |
|---|---|
| `FERTUNE_KEYSTORE_BASE64` | isi file `signing.keystore` dalam bentuk base64 (PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("signing.keystore"))`) |
| `FERTUNE_KEYSTORE_PASSWORD` | "Key store password" di `signing-key-info.txt` |
| `FERTUNE_KEY_ALIAS` | "Key alias" di `signing-key-info.txt` (biasanya `my-key-alias`) |
| `FERTUNE_KEY_PASSWORD` | "Key password" di `signing-key-info.txt` |

Kalau file kunci hilang: Play Console → **Uji dan rilis → Integritas aplikasi → Minta reset kunci upload**.

### 2. Masuk dengan Google di aplikasi → client Android di Google Cloud
Google Cloud Console (akun pemilik Play Console FerTune) → proyek **FerTune** → **APIs & Services → Credentials →
Create credentials → OAuth client ID → Android**:
- Package name: `com.gitarsakti.fertune`
- SHA-1: dari Play Console → **Uji dan rilis → Integritas aplikasi → Penandatanganan aplikasi** →
  *Sertifikat kunci penandatanganan aplikasi* → **SHA-1**.
- Buat satu lagi dengan SHA-1 *Sertifikat kunci upload* (supaya APK yang dipasang langsung juga bisa masuk).

Client ID web yang sudah ada (`493955072584-6oiv…`) tetap dipakai aplikasi; client Android hanya "izin" untuk paket ini.
Supabase tidak perlu diubah.

### 3. Unggah ke Play Console
1. **Uji dan rilis → Pengujian → Pengujian internal → Buat rilis baru** → unggah `.aab` dari Artifacts.
2. Pasang dari link pengujian internal, coba: login (email & Google), Tuner (mikrofon), keyboard MIDI lewat OTG di
   Arcade, langganan (akun Penguji Beli), Ekspor PDF (tersimpan di folder Download/FerTune).
3. Kalau sudah baik → **Promosikan rilis** ke Produksi.
4. Keamanan Data: tidak ada data baru yang dikumpulkan (sama dengan versi web).

## Catatan teknis (untuk Claude / programmer)
- `app/capacitor.config.json`: `server.url` = https://fertune.gitarsakti.com/, `android.appendUserAgent` = `FerTuneApp/1`,
  `server.errorPath` = `offline.html` (folder `app/www`).
- `native.js` (akar repo, ikut PRECACHE `sw.js`) dimuat `index.html` hanya bila user agent berisi `FerTuneApp/`.
- Ubah kode Android → jalankan `npx cap sync android` di folder `app/` (Node 24) lalu push; build di GitHub Actions
  (lingkungan Claude tidak punya Android SDK).
- `assetlinks.json` hanya untuk TWA; dibiarkan (tidak mengganggu).

## Update wajib
Aplikasi menampilkan jendela "Ada versi baru FerTune" dan tidak bisa dipakai sebelum diperbarui.
1. Mulai versi sesudah 2.0.11, aplikasi bertanya sendiri ke Google Play. Tidak ada yang perlu diatur.
2. Untuk versi 2.0.11 ke bawah: naikkan `min` di `app-version.json` ke versionCode baru (100 + nomor jalan workflow), lalu push ke `main`.
   Lakukan HANYA setelah versi baru sudah bisa diunduh di Play Store oleh semua pengguna. Kalau terlalu cepat, mereka terkunci.
