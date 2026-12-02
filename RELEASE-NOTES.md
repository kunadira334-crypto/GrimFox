# GrimFox 3.2.4 (32400) — build independen

Rilis ini memisahkan **GrimFox** dari aplikasi asal (AX Manager / Axeron, package
`frb.axeron.manager`) sehingga keduanya dapat **dipasang dan dijalankan berdampingan**
di satu perangkat.

## Perbaikan: status Nonaktif setelah idle (build ulang 3.2.4)

Masalah yang diperbaiki: pada mode **Wireless ADB (tanpa root)**, status kembali menjadi
*Nonaktif* setelah beberapa menit tidak dipakai, dan aplikasi tidak menghidupkan server
kembali sendiri sampai pengguna menekan Aktifkan manual.

| Perbaikan | Berkas |
|---|---|
| Hidupkan otomatis saat *cold start* kini benar-benar jalan. Proses aplikasi yang start ulang tanpa binder menunggu push server sampai 3 detik, lalu melaporkan Nonaktif — status inilah yang memicu revive diam-diam. Sebelumnya flow tidak pernah mengirim status apa pun, jadi server tidak pernah dibangkitkan. | `ActivateViewModel.kt` |
| Tiga kegagalan revive tidak lagi menghentikan auto-revive: kegagalan hanya menunda percobaan berikutnya 60 detik, dan percobaan terus berjalan selama ponsel menyala — hitungan direset begitu server kembali. | `ActivateViewModel.kt` |
| Heartbeat 10 detik: selama aplikasi berjalan, status dicek ulang terus; server yang mati (atau kartu yang basi karena event kematian terlewat) dibangkitkan sendiri begitu jalur adb tersedia, misalnya setelah WiFi bangun dari tidur. Status kembali Aktif tanpa perlu menekan Aktifkan, kecuali memang setelah reboot. | `ActivateViewModel.kt` |
| Jendela bind setelah starter dipoll sampai 10 detik (bukan tidur tetap 6 detik): server yang telat hidup dianggap berhasil, bukan kegagalan. | `ActivateViewModel.kt` |
| Revive menunggu binder yang telat sampai 3 detik sebelum menjalankan starter (starter selalu mematikan server lama dahulu), agar server yang sehat tidak ikut terbunuh. | `ActivateViewModel.kt` |
| Push binder ke aplikasi lewat ContentProvider di-retry satu kali bila provider null atau proses mati di tengah panggilan — sebelumnya hanya dicatat dan hilang, sehingga aplikasi tampil Nonaktif walau server hidup. | `GrimfoxService.kt` |
| Crash guard di server: exception tak tertangkap pada thread background dicatat ke log debug tanpa mematikan server; crash pada thread utama tetap mematikan server lalu dibangkitkan oleh revive. | `GrimfoxService.kt` |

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
| `GrimFox-3.2.4-r4-Source.zip` | Source lengkap (build dari nol; nama file mengikuti tag, dibuat CI dari `git archive`) |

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
