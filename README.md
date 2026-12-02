# GrimFox 3.2.4 · Soft Glow — build independen

[![Rilis](https://img.shields.io/github/v/release/kunadira334-crypto/GrimFox)](https://github.com/kunadira334-crypto/GrimFox/releases/latest)
[![Lisensi](https://img.shields.io/badge/license-GPL--3.0-blue.svg)](LICENSE)


Aplikasi Android native untuk lingkungan Root/ADB: manajemen akses aplikasi, modul, dan terminal.
Ini proyek aplikasi yang dapat dibangun, bukan mockup atau WebView pengganti UI.

**Rilis ini adalah build independen.** GrimFox tidak lagi berbagi satu pun identifier dengan
aplikasi asal dari mana kodenya diturunkan (AX Manager / Axeron, `frb.axeron.manager`).
Keduanya dapat dipasang berdampingan di satu perangkat tanpa saling menimpa, saling merebut binder,
maupun berebut folder data. Lihat `INDEPENDENCE-REPORT.md` untuk daftar lengkap perubahan.

## Unduh

Rilis terbaru: **[kunadira334-crypto/GrimFox](https://github.com/kunadira334-crypto/GrimFox/releases/latest)**

| Berkas | Keterangan |
|---|---|
| `GrimFox_v3.2.4_32400-release.apk` | APK rilis, sudah ditandatangani (v2 + v3) |
| `GrimFox_v3.2.4_32400-debug.apk` | APK debug |
| `GrimFox-3.2.4-r4-Source.zip` | Source lengkap (dibuat CI dari `git archive` tag) |

```bash
adb install GrimFox_v3.2.4_32400-release.apk
```

Pemeriksaan pembaruan di dalam aplikasi memakai GitHub Release repo ini, jadi
rilis berikutnya otomatis terdeteksi setelah aset `GrimFox_v<versi>-release.apk`
diunggah ke release terbaru.

## Identitas teknis

- Versi: **3.2.4**, versionCode **32400**.
- Package ID: **`com.grimfox.manager`** — milik sendiri, bukan lagi `frb.axeron.manager`.
- Minimum Android 8 / API 26; compile/target SDK 37.
- Java 21, Gradle Wrapper 8.13, Build Tools 36.0.0, NDK r29 `29.0.14206865`.
- Folder `api/` disertakan penuh sebagai source lokal, bukan submodule.

## Apa yang berubah dari build 3.2.3 (yang masih memakai identitas lama)

| Area | Sebelum | Sesudah |
|---|---|---|
| Package ID | `frb.axeron.manager` | `com.grimfox.manager` |
| Package Kotlin | `frb.axeron.*` | `com.grimfox.*` |
| Binder AIDL | `frb.axeron.server.IAxeronService` | `com.grimfox.server.IGrimfoxService` |
| Aksi intent | `AxRuntime.*`, `AxManager.*`, `AxServer.*` | `GrimRuntime.*`, `GrimManager.*`, `GrimServer.*` |
| Provider | `frb.axeron.manager.server` | `com.grimfox.manager.server` |
| Native lib | `libaxeron.so`, `libaxsh*.so`, `libaxreignite.so` | `libgrimfox.so`, `libgrimsh*.so`, `libgrimreignite.so` |
| Proses server | `axeron_server` | `grimfox_server` |
| Env | `AXERON`, `AXERONDIR`, `AXERONXBIN` | `GRIMFOX`, `GRIMFOXDIR`, `GRIMFOXXBIN` |
| Folder kerja | `/data/adb/axeron/` | `/data/adb/grimfox/` |
| Key global settings | `axeron_adb_key_pair` | `grimfox_adb_key_pair` |
| Skema WebUI | `ax://` | `grimfox://` |
| Magic protokol shell | `AXSH` | `GFSH` |
| Flag & properti modul | `ax_stealth`, `ax_stop_plugins_with_server`, `axeronPlugin` | `grimfox_stealth`, `grimfox_stop_plugins_with_server`, `grimfoxPlugin` |

Atribusi lisensi (`LICENSE`, `NOTICE`) tetap menyebut，作者 dan proyek asal apa adanya — itu
kewajiban lisensi, bukan penandaan produk.

## Perubahan rilis ini

- Panel memakai kurva membulat kontinu 24/18/13 dp, outline 2 dp, dan cahaya tepi yang lebih lembut.
- Glow, tombol terpilih, navigasi, ilustrasi tema, dan highlight mengikuti warna **Tampilan → Warna Aksen** atau warna dinamis. Tidak dikunci ke copper.
- Glow panel bersifat statis; tidak menambah animasi blur yang terus berjalan.
- ENGINE hanya mempunyai satu pintu pemasangan: **INSTALL**.
- Identitas layar, Tentang, panduan, notifikasi, installer, dan pesan operasional menggunakan GrimFox.
- Logo serigala dan ikon launcher bawaan dipertahankan. Layout bento, grid aplikasi dua kolom, status nyata, pengaturan, dan alur backend tetap digunakan.
- Versi dan sumber update dikonfigurasi dari satu berkas, `grimfox.properties`.

Fitur yang membutuhkan hak istimewa tetap memerlukan aktivasi Root/Wireless/OTG yang sesuai perangkat.

## Build

1. Instal Java 21 dan Android SDK. Buka root proyek ini di Android Studio atau gunakan terminal.
2. Salin `local.properties.example` menjadi `local.properties`, lalu isi `sdk.dir`.
3. Instal platform 37, Build Tools 36.0.0, dan NDK r29. Jika SDK Manager menyediakan platform dengan
   nama direktori `android-37.0`, buat alias `platforms/android-37` ke direktori itu:
   `ln -s android-37.0 "$ANDROID_SDK_ROOT/platforms/android-37"`.
4. Untuk rilis, pulihkan kunci privat sesuai bagian di bawah. Untuk mencoba source tanpa kunci produksi, build debug.

```bash
# Debug selalu menggunakan Android Debug key, tidak menggunakan kunci rilis.
./gradlew :manager:assembleDebug -I gradle/low-memory.gradle --no-daemon

# Release: R8 + resource shrinking; signing dibaca dari local.properties.
./tools/build-release.sh

# Audit kemandirian (identifier yang tidak boleh bocor) + unit test + screenshot.
./tools/check.sh
```

APK ada di `manager/build/outputs/apk/release/`. Mapping R8 ada di
`manager/build/outputs/mapping/release/mapping.txt`; simpan bersama setiap rilis untuk membaca crash stack trace.
Source tanpa konfigurasi signing menghasilkan APK release **unsigned**, ditandai pada nama berkas.

## Native

Empat binary native dibangun dari source di `tools/rebuild-native.py` (NDK r29, empat ABI, API 26,
PIE, static NDK libc++, alignment LOAD 16 KB):

| Binary | Kegunaan |
|---|---|
| `libgrimfox.so` | starter server (root/app_process) |
| `libgrimsh.so` | klien shell jarak jauh |
| `libgrimsh_host.so` | JNI: host PTY (natives didaftarkan per nama kelas) |
| `libadb.so` | JNI: pairing ADB (natives didaftarkan per nama kelas) |

```bash
python3 tools/rebuild-native.py --ndk /path/to/android-ndk-r29
```

Dua library JNI harus dibangun ulang setiap kali package Kotlin berubah: mereka mendaftarkan
native method lewat `RegisterNatives` dengan nama kelas, jadi `.so` lama akan mencari kelas lama
dan native tidak akan pernah terikat. Skrip juga menolak menghasilkan binary yang masih memuat
string identitas lama.

`libbusybox.so` dan `libresetprop.so` adalah binary pihak ketiga (Magisk) yang tidak diubah.

## Kunci rilis: wajib dipertahankan

Rilis ini memakai kunci rilis yang sama dengan GrimFox 3.2.3 (`RELEASE-CERTIFICATE-SHA256.txt`).
Kunci privat **tidak** disertakan dalam ZIP source; backupnya ada di arsip **PRIVATE terpisah**.

Jangan unggah arsip PRIVATE, keystore, password, atau local.properties ke GitHub/GitHub Releases.
Simpan backup terenkripsi/offline di tempat yang aman. Arsip backup juga memuat password agar
pemulihan bisa dilakukan; perlakukan seluruh arsip sebagai rahasia.

Android tidak menerima pemasangan menimpa aplikasi yang ditandatangani kunci berbeda. Karena
package ID juga berubah, rilis ini dianggap aplikasi baru oleh Android dan Play: ia dapat
dipasang berdampingan dengan build 3.2.3, tetapi tidak akan memperbarui build tersebut.

## Membuat pembaruan berikutnya

1. Edit hanya versi di `grimfox.properties`:
   ```properties
   app.versionName=3.2.5
   app.versionCode=32500
   update.githubRepo=
   ```
2. Jalankan `./tools/check.sh` (memerlukan Python 3 untuk audit kemandirian). Bila UI berubah,
   rekam baseline dengan `./tools/check.sh -Pgrim.record`, periksa gambar di
   `manager/src/test/screenshots/`, kemudian jalankan lagi **tanpa** `-Pgrim.record`.
3. Build dengan `./tools/build-release.sh`, menggunakan backup kunci yang sama.
4. Verifikasi APK dengan Android Build Tools: `apksigner verify --verbose --print-certs APK.apk`.
5. Simpan APK, source/tag, mapping R8, dan SHA-256. Uji aktivasi serta workflow utama di perangkat sebelum distribusi luas.

### Update melalui repositori sendiri

Repositori rilis GrimFox adalah **`kunadira334-crypto/GrimFox`** dan `update.githubRepo` sudah
diisi di `grimfox.properties`, sehingga pemeriksaan update aplikasi membaca GitHub Release
repo tersebut. Update modul tetap mengikuti metadata masing-masing modul.

Kalau repo ini dipindahkan, ubah `update.githubRepo` lalu build ulang. Nama aset universal
yang dikenali:

```
GrimFox_v3.2.5_32500-release.apk
```

Selector juga mendukung akhiran ABI `-arm64-v8a`, `-armeabi-v7a`, `-x86_64`, atau `-universal`.
Aset debug/unsigned, merek lain, versionCode tidak valid, dan URL non-HTTPS ditolak.

## Native dan validasi

Lihat `INDEPENDENCE-REPORT.md` dan `QA-RESULTS.json` untuk hasil rilis ini.
Screenshot menggunakan Robolectric/Roborazzi, bukan perangkat fisik. Root, Wireless, OTG,
pemasangan modul, WebUI, dan terminal belum diuji end-to-end pada perangkat fisik dalam pengerjaan ini.
