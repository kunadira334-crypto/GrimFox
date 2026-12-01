# GrimFox 3.2.4 (32400) — build independen

Rilis ini memisahkan **GrimFox** dari aplikasi asal (AX Manager / Axeron, package
`frb.axeron.manager`) sehingga keduanya dapat **dipasang dan dijalankan berdampingan**
di satu perangkat.

## Yang berubah

| Area | Sebelum (3.2.3) | Sesudah (3.2.4) |
|---|---|---|
| applicationId / namespace | `frb.axeron.manager` | `com.grimfox.manager` |
| Package Kotlin + AIDL | `frb.axeron.*` | `com.grimfox.*` |
| Binder | `frb.axeron.server.IAxeronService` | `com.grimfox.server.IGrimfoxService` |
| Aksi intent | `AxRuntime.*`, `AxManager.*`, `AxServer.*` | `GrimRuntime.*`, `GrimManager.*`, `GrimServer.*` |
| Permission manager | `frb.axeron.manager.permission.MANAGER` | `com.grimfox.manager.permission.MANAGER` |
| Authority provider | `frb.axeron.manager.server` | `com.grimfox.manager.server` |
| Library native | `libaxeron.so`, `libaxsh*.so`, `libaxreignite.so` | `libgrimfox.so`, `libgrimsh*.so`, `libgrimreignite.so` |
| Proses server | `axeron_server` | `grimfox_server` |
| Environment | `AXERON`, `AXERONDIR`, `AXERONXBIN` | `GRIMFOX`, `GRIMFOXDIR`, `GRIMFOXXBIN` |
| Folder kerja di perangkat | `/data/adb/axeron/` | `/data/adb/grimfox/` |
| Key global settings | `axeron_adb_key_pair` | `grimfox_adb_key_pair` |
| Skema WebUI | `ax://` | `grimfox://` |
| Magic wire shell | `AXSH` | `GFSH` |

Yang **sengaja tidak** diubah: interop Shizuku (`moe.shizuku.server.*` AIDL dan
`moe.shizuku.manager.permission.API_V23`) — itu milik proyek Shizuku, bukan milik aplikasi
asal, dan tidak dipakai sebagai nama kelas atau authority GrimFox, jadi tidak menimbulkan
tabrakan. `libbusybox.so` dan `libresetprop.so` (binary pihak ketiga) juga tetap.
Atribusi lisensi di `LICENSE`/`NOTICE` tetap mencantumkan penulis dan proyek asal.

## Bukti

| Pemeriksaan | Hasil |
|---|---|
| Build debug + release (R8 + resource shrink) | BUILD SUCCESSFUL |
| Unit test + perbandingan screenshot | 52 test, 0 failure |
| Audit kemandirian source + APK | 0 temuan |
| Perbandingan identifier dengan APK 3.2.3 | 0 tabrakan global |
| Binary native | 16 berkas (4 binary × 4 ABI) dibangun ulang dari source |

## Unduhan

| Berkas | Keterangan |
|---|---|
| `GrimFox_v3.2.4_32400-release.apk` | APK rilis, sudah ditandatangani (APK Signature Scheme v2 + v3) |
| `GrimFox_v3.2.4_32400-debug.apk` | APK debug (debug key) |
| `GrimFox-v3.2.4-Independent-Source.zip` | Source lengkap (build dari nol) |

## Cara memasang

1. Unduh APK rilis, buka di perangkat.
2. `adb install GrimFox_v3.2.4_32400-release.apk` (atau pasang lewat file manager).
3. Berikan izin root saat diminta — GrimFox menjalankan server privileged-nya lewat
   `app_process`, seperti versi sebelumnya.
4. AX Manager (3.2.3) boleh tetap terpasang di sampingnya; keduanya tidak saling
   menimpa, merebut binder, maupun berebut folder data.

## Catatan

- **Kunci rilis berbeda dari 3.2.3.** Kunci privat 3.2.3 tidak ikut dalam paket yang
  dikirim, jadi 3.2.4 memakai sertifikat baru
  (`CN=GrimFox Release, O=GrimFox`, SHA-256 `d0d9d2a0d3692d75d07d9980655ae2e23a9574a7d29e54a215be5c05d9c33a66`).
  Karena package ID juga berubah, Android memperlakukan 3.2.4 sebagai aplikasi baru:
  bisa berdampingan dengan 3.2.3, tetapi tidak memperbarui instalasi lamanya.
- **Modul plugin versi lama tidak terbaca** — folder `/data/adb/axeron/` dan properti
  `axeronPlugin` sudah diganti menjadi `/data/adb/grimfox/` dan `grimfoxPlugin`.
  Pasang ulang modul dari zip-nya.
- **Belum ada uji perangkat fisik.** Yang diverifikasi di lingkungan build adalah sisi
  statis: manifest, dex, aset, binary native, dan audit source. Smoke test di perangkat
  tetap wajib sebelum distribusi luas.
- Build dari source: JDK 21, Android SDK platform 37 + build-tools 36.0.0,
  NDK r29 `29.0.14206865`, CMake. Lihat `README.md`.
