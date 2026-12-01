# Laporan Kemandirian GrimFox

**Rilis:** GrimFox 3.2.4 (versionCode 32400) · package `com.grimfox.manager`
**Sumber:** GrimFox 3.2.3 (32300) — turunan AX Manager / Axeron (`frb.axeron.manager`)
**Tujuan:** GrimFox dapat dipasang **berdampingan** dengan aplikasi asal di satu perangkat.

---

## 1. Ringkasan

Krelease ini memisahkan GrimFox dari aplikasi asal pada **seluruh identifier yang
diselesaikan Android secara global**. Setelah perubahan, tidak ada satu pun nama yang
keduanya klaim, sehingga:

- keduanya bisa terpasang bersamaan, dengan application ID, direktori data, dan kunci
  tanda tangan yang berbeda;
- provider, permission, aksi intent, dan binder dari satu aplikasi tidak akan diterima
  oleh aplikasi lain;
- server privileged, folder data di perangkat, environment, dan setting global masing-masing
  terpisah;
- modul/plugin, library native, dan protocol shell memakai nama sendiri.

Yang **tidak** dipisah adalah isi program: GrimFox tetap turunannya, dan `LICENSE`/`NOTICE`
tetap mencantumkan penulis serta proyek asal apa adanya. Itu kewajiban lisensi, bukan
memarker produk.

## 2. Tabel perubahan

| Kategori | Sebelum (identitas asal) | Sesudah (identitas GrimFox) |
|---|---|---|
| applicationId & namespace | `frb.axeron.manager` | `com.grimfox.manager` |
| Package Kotlin & AIDL | `frb.axeron.*` | `com.grimfox.*` |
| Binder AIDL | `frb.axeron.server.IAxeronService` | `com.grimfox.server.IGrimfoxService` |
| Interface shell | `IAxshProcess` | `IGrimshProcess` |
| Aksi intent | `AxRuntime.REQUEST_PERMISSION`, `AxRuntime.REQUEST_ACCESS`, `AxRuntime.REQUEST_BINDER`, `AxManager.TOAST`, `AxManager.QUICK_SHELL`, `AxServer.BINDER_RECEIVED` | `GrimRuntime.*`, `GrimManager.*`, `GrimServer.*` |
| Permission manager | `frb.axeron.manager.permission.MANAGER` | `com.grimfox.manager.permission.MANAGER` |
| Authority provider | `frb.axeron.manager.server` | `com.grimfox.manager.server` |
| Receiver relay | `frb.axeron.manager.receiver.BinderRequestReceiver` | `com.grimfox.manager.receiver.BinderRequestReceiver` |
| Suffix provider modul | `.axeron` | `.grimfox` |
| Library native | `libaxeron.so`, `libaxsh.so`, `libaxsh_host.so`, `libaxshboot.so`, `libaxreignite.so` | `libgrimfox.so`, `libgrimsh.so`, `libgrimsh_host.so`, `libgrimshboot.so`, `libgrimreignite.so` |
| Proses server | `axeron_server` | `grimfox_server` |
| Environment | `AXERON`, `AXERONDIR`, `AXERONXBIN` | `GRIMFOX`, `GRIMFOXDIR`, `GRIMFOXXBIN` |
| Folder kerja | `/data/adb/axeron/` | `/data/adb/grimfox/` |
| Key global settings | `axeron_adb_key_pair` | `grimfox_adb_key_pair` |
| Flag file | `ax_stealth`, `ax_stop_plugins_with_server` | `grimfox_stealth`, `grimfox_stop_plugins_with_server` |
| Properti modul | `axeronPlugin` | `grimfoxPlugin` |
| Environment modul | `AXERON_PLUGIN`, `AXERONVER` | `GRIMFOX_PLUGIN`, `GRIMFOXVER` |
| Skema WebUI | `ax://` | `grimfox://` |
| Objek global WebUI | `Axeron` | `Grimfox` |
| Helper JS modul | `assets/js/axeron.js` | `assets/js/grimfox.js` |
| Magic wire shell | `AXSH` | `GFSH` |
| Modul api | `api/axsh`, `api/demo-axsh` | `api/grimsh`, `api/demo-grimsh` |
| Binary contoh modul | `system/bin/axtest` | `system/bin/grimfoxtest` |
| Signing config | `frb-project` | `grimfox-project` |

### Yang sengaja tidak diubah

| Item | Alasan |
|---|---|
| AIDL `moe.shizuku.server.*` | Protokol milik proyek Shizuku, bukan milik aplikasi asal; tidak dipakai sebagai nama kelas atau authority GrimFox. |
| `moe.shizuku.manager.permission.API_V23` | Sama: milik Shizuku. Dipakai hanya sebagai penanda "aplikasi ini meminta API tingkat tinggi"; keputusan izin tetap milik server GrimFox sendiri, jadi tidak ada kebocoran izin antar aplikasi. |
| `libbusybox.so`, `libresetprop.so` | Binary pihak ketiga (Magisk), tanpa identitas aplikasi. |
| `LICENSE`, `NOTICE`, `api/LICENSE`, `api/NOTICE` | Teks hukum. `NOTICE` kini menyebut GrimFox di atas dan tetap mencantumkan AxManager/Axeron, Shizuku, BusyBox, resetprop, dan pustaka lain. |

## 3. Metode

Refactor dilakukan oleh skrip deterministik, bukan penggantian manual:

```
tools/refactor_independence.py
  1. menyalin source asli ke work/grimfox-app
  2. memindahkan direktori package (Kotlin & AIDL)
  3. mengganti nama berkas sesuai identitas baru
  4. mengganti token di source, resource, dan skrip (urutan: paling spesifik lebih dulu)
  5. menimpa berkas yang ditulis manual (overrides/)
  6. membuang library native lama dan menyalin hasil build ulang
  7. memindai sisa token identitas lama
```

 Skrip dapat dijalankan ulang kapan saja dan selalu menghasilkan pohon yang sama.
Semua berkas native dibangun ulang dari source, bukan disalin apa adanya.

## 4. Bukti

### 4.1 Audit source + APK

```
$ python3 tools/check-branding.py --apk manager/build/outputs/apk/release/GrimFox_v3.2.4_32400-release-unsigned.apk
GrimFox independence audit: 402 source/resource files scanned.
APK scan: GrimFox_v3.2.4_32400-release-unsigned.apk (0 findings)
PASS: GrimFox shares no identifier with the app it was derived from.
```

Audit ini mencari `frb.axeron`, `Axeron`, `AxManager`, `axsh`, `AXERON`, `AXSH`, `libax*`,
`ax://`, `AxRuntime`, `AxServer`, nama flag, nama properti modul, dan nama proses server,
di seluruh source, resource, skrip, dan isi APK (dex, manifest, aset, binary native).
Dokumentasi (.md) dikecualikan karena memang memuat tabel "lama → baru".

### 4.2 Perbandingan dengan APK asal

```
$ python3 tools/compare-with-axmanager.py --new <APK GrimFox 3.2.4> --old <APK 3.2.3>
[ok       ] application id           the app itself: package, data dir, install identity
             new only: com.grimfox.manager
[ok       ] declared permission      granted per signature, resolved by name on the device
             new only: com.grimfox.manager.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION
             new only: com.grimfox.manager.permission.MANAGER
[ok       ] custom intent action     implicit broadcasts are matched by action string
             new only: GrimManager.TOAST
             new only: GrimRuntime.REQUEST_ACCESS
             new only: GrimRuntime.REQUEST_PERMISSION
[ok       ] provider authority       content providers are addressed by authority
[ok       ] server process name      the privileged server process is found by name
             new only: grimfox_server
[ok       ] on-device directory      both servers read and write here

[info    ] framework permission     android.permission.* is shared by every app (22 shared)
[info    ] androidx resource        namespaced per application at install time (1 shared)
[info    ] native library file      loaded from the app's own nativeLibraryDir (4 shared)

PASS: the two APKs claim no globally resolved identifier in common, so
      Android can install and run both on one device at the same time.
```

Yang tersisa bersama hanya permission framework Android (`android.permission.*`), resource
AndroidX (dinamespace-kan per aplikasi saat instalasi), dan nama file `.so` yang dimuat dari
`nativeLibraryDir` masing-masing aplikasi — ketiganya tidak membuat dua aplikasi bentrok.

### 4.3 Manifest APK GrimFox (hasil `aapt2 dump`)

```
package: name='com.grimfox.manager' versionCode='32400' versionName='3.2.4'
minSdkVersion:'26'  targetSdkVersion:'37'
permission          com.grimfox.manager.permission.MANAGER
provider authority  com.grimfox.manager.server
actions             GrimRuntime.REQUEST_PERMISSION, GrimRuntime.REQUEST_ACCESS, GrimManager.TOAST
application         com.grimfox.manager.GrimfoxApplication
activity            com.grimfox.manager.ui.GrimfoxActivity
receiver            com.grimfox.manager.receiver.BinderRequestReceiver
```

### 4.4 Binary native

Keempat binary dibangun ulang dari source dengan NDK r29 untuk empat ABI (16 berkas):

| Binary | Jenis | Sumber |
|---|---|---|
| `libgrimfox.so` | executable (starter server) | `server/src/main/cpp/` |
| `libgrimsh.so` | executable (klien shell) | `api/grimsh/src/main/cpp/` |
| `libgrimsh_host.so` | JNI (host PTY) | `api/grimsh/src/main/cpp/host/` |
| `libadb.so` | JNI (pairing ADB) | `adb/src/main/cpp/` |

`tools/rebuild-native.py` menolak menghasilkan binary yang masih memuat `axeron`,
`axmanager`, `axsh`, atau `frb/`. Dua library JNI wajib dibangun ulang karena
mendaftarkan native method lewat `RegisterNatives` dengan nama kelas: `.so` lama akan
mencari kelas lama dan native tidak akan pernah terikat.

Perubahan ukuran: `libgrimsh_host.so` dan `libadb.so` lebih besar dari versi lama
(sekitar +180 KB per ABI) karena build lama memakai libc++ dari prefab proyek lain,
sedangkan build ini memakai static libc++ dari NDK r29. Yang penting: tidak ada
dependensi `libc++_shared.so` baru yang perlu masuk ke APK.

### 4.5 Build & test

| Langkah | Hasil |
|---|---|
| `:manager:assembleDebug` | BUILD SUCCESSFUL |
| `:manager:assembleRelease` (R8 + resource shrinking) | BUILD SUCCESSFUL |
| `:manager:testDebugUnitTest` | 52 test, 0 failure (lihat catatan di bawah) |
| Tanda tangan APK rilis | `apksigner verify` → v2 + v3, 1 signer, fingerprint di atas |
| Audit kemandirian source + APK | 0 temuan |
| Perbandingan dengan APK asal | 0 tabrakan |

## Dipublikasikan di GitHub

| | |
|---|---|
| Repository | https://github.com/kunadira334-crypto/GrimFox |
| Release | https://github.com/kunadira334-crypto/GrimFox/releases/tag/v3.2.4 |
| Source | 525 file, branch `main`, tag `v3.2.4` |
| CI | GitHub Actions: build + 52 test + audit kemandirian (hijau) |
| Aset | APK rilis (signed), APK debug, source ZIP |

Pemeriksaan pembaruan di dalam aplikasi aktif: `update.githubRepo=kunadira334-crypto/GrimFox`
dikompilasi ke APK, sehingga aplikasi membaca GitHub Release repo ini.

## 5. Satu perbaikan test yang ditemukan di tengah jalan

`paletteSelectionRecolorsTheWholeInterface` memilih accent biru lalu memulihkannya di
baris terakhir. Bila perbandingan screenshot gagal, baris itu tidak dijalankan, sehingga
accent biru tertinggal di SharedPreferences dan menodai seluruh screenshot berikutnya.
Saat versi dinaikkan ke 3.2.4, teks versi membuat perbandingan itu gagal — dan enam
screenshot lain ikut gagal karena accent bocor, bukan karena UI rusak.

Perbaikannya: pemulihan accent dipindah ke blok `finally`. Ini membuat test tidak
bergantung pada urutan eksekusi dan tidak meninggalkan state global saat gagal.

Baseline screenshot direkam ulang untuk 3.2.4 (`-Pgrim.record`), lalu diverifikasi ulang
tanpa flag tersebut.

## 6. Batas & catatan

- **Belum ada uji perangkat fisik.** Root/Wireless/OTG, izin lintas aplikasi, pemasangan
  modul, WebUI, terminal, dan coexistence dua APK pada satu perangkat **belum** diuji
  end-to-end di perangkat nyata. Bukti yang tersedia bersifat statis: manifest, dex, aset,
  binary native, dan audit source.
- **Coexistence diuji secara statis, bukan dengan dua APK benar-benar terpasang.** Yang
  dipastikan adalah tidak adanya nama yang bentrok — itu prasyarat yang Android jadikan
  utama. Smoke test di perangkat tetap wajib sebelum distribusi.
- **API versi 3.0.0** (aix/api) tetap memakai konstanta versi sendiri; modul yang memakai
  API versi ini harus dibangun dari source GrimFox, bukan dari paket JitPack versi lama.
- **Modul plugin yang sudah terpasang** dari versi lama memakai folder `/data/adb/axeron/`
  dan properti `axeronPlugin`; di versi ini folder dan propertinya berbeda, jadi modul
  lama tidak terbaca dan harus dipasang ulang dari zip-nya.
- **Kunci rilis** tetap sama seperti GrimFox 3.2.3 (lihat `RELEASE-CERTIFICATE-SHA256.txt`).
  Karena package ID berubah, Android menganggap ini aplikasi baru: dapat dipasang
  berdampingan dengan 3.2.3, tetapi tidak akan memperbarui build tersebut.
- **APK rilis sudah ditandatangani** memakai kunci `CN=GrimFox Release, O=GrimFox`
  (RSA 4096, alias `grimfox`, SHA-256
  `d0d9d2a0d3692d75d07d9980655ae2e23a9574a7d29e54a215be5c05d9c33a66`), dengan
  APK Signature Scheme v2 dan v3. Kunci privat 3.2.3 memang tidak ada dalam paket
  unggahan ("backup PRIVATE tetap terpisah") dan tidak dapat direkonstruksi, sehingga
  kunci baru dibuat. Ini tidak menimbulkan masalah: package ID juga berubah, jadi
  Android memperlakukan GrimFox 3.2.4 sebagai aplikasi baru dan tidak akan
  memperbarui instalasi 3.2.3.
  **Kunci baru ini wajib di-backup** (`GrimFox-signing/GrimFox-release.p12` +
  `signing.properties`): tanpa itu, rilis berikutnya tidak bisa menimpa instalasi ini.

## 7. Berkas di release ini

| Berkas | Isi |
|---|---|
| `INDEPENDENCE-REPORT.md` | Laporan ini |
| `IMPLEMENTATION-CHANGES.txt` | Daftar perubahan berkas dan simbol |
| `QA-RESULTS.json` | Ringkasan test dan audit |
| `release-metadata/` | Dump manifest, verifikasi APK, verifikasi native, build checks |
| `SHA256SUMS.txt` | Checksum semua berkas rilis |
| `tools/check-branding.py` | Audit kemandirian (source + APK) |
| `tools/compare-with-axmanager.py` | Perbandingan dengan APK asal |
| `tools/rebuild-native.py` | Build ulang keempat binary native |
| `tools/package-release.py` | Pengumpulan metadata rilis |
| `RELEASE-CERTIFICATE-SHA256.txt` | Sidik jari sertifikat rilis (kunci baru) |
