# Catatan implementasi · GrimFox 3.2.4 / 32400 (build independen)

## Hasil yang dikirim

APK **release**, bukan debug, dengan R8 dan resource shrinking. Rilis memakai kunci privat yang
sama dengan GrimFox 3.2.3 (`RELEASE-CERTIFICATE-SHA256.txt`); kunci privat tidak ada dalam source,
backupnya di arsip **PRIVATE terpisah**.

Sumber versi dan identitas tetap satu berkas: `grimfox.properties`
(`app.versionName`, `app.versionCode`, `app.applicationId`, `update.githubRepo`).

## Yang membuat build ini bisa berdampingan dengan aplikasi asal

Aplikasi asal (`frb.axeron.manager`) tetap bisa terpasang di perangkat yang sama karena tidak ada
satu pun identifier yang lagi dipakai bersama. Yang dipisah:

1. **Package ID dan namespace.** `com.grimfox.manager` untuk aplikasi; `com.grimfox.*` untuk
   seluruh package Kotlin dan AIDL. Android memakai package ID sebagai identitas aplikasi,
   jadi dua aplikasi dengan package ID berbeda pasti terpisah: data, provider, permission,
   dan proses masing-masing.
2. **Protokol binder.** Deskripsi AIDL berubah dari `frb.axeron.server.IAxeronService` menjadi
   `com.grimfox.server.IGrimfoxService`, dan nama interface ikut berubah
   (`IAxshProcess` → `IGrimshProcess`). Aplikasi pihak ketiga yang masih memakai API lama tidak
   akan tersambung ke GrimFox, dan sebaliknya: tidak ada jalur yang membuat satu server
   menjawab permintaan aplikasi lain.
3. **Aksi intent.** `AxRuntime.REQUEST_PERMISSION`, `AxRuntime.REQUEST_ACCESS`,
   `AxRuntime.REQUEST_BINDER`, `AxManager.TOAST`, `AxManager.QUICK_SHELL`,
   `AxServer.BINDER_RECEIVED` → `GrimRuntime.*`, `GrimManager.*`, `GrimServer.*`.
   Tanpa ini, broadcast atau `am start` dari satu aplikasi bisa answered oleh aplikasi lain.
4. **Provider.** Authority `frb.axeron.manager.server` → `com.grimfox.manager.server`;
   suffix provider modul `.axeron` → `.grimfox`; receiver relay
   `frb.axeron.manager.receiver.BinderRequestReceiver` → `com.grimfox.manager.receiver.*`.
   Provider adalah komponen yang diekspor: nama yang sama berarti dua aplikasi berebut
   content provider yang sama.
5. **Permission.** `frb.axeron.manager.permission.MANAGER` → `com.grimfox.manager.permission.MANAGER`.
6. **Proses server dan environment.** `axeron_server` → `grimfox_server`;
   `AXERON`/`AXERONDIR`/`AXERONXBIN` → `GRIMFOX`/`GRIMFOXDIR`/`GRIMFOXXBIN`.
   Environment diwarisi ke semua proses anak; bila sama, satu server bisa mewarisi folder
   dan environment milik server lain.
7. **Folder data di perangkat.** `/data/adb/axeron/` → `/data/adb/grimfox/`, dengan
   `plugins/`, `plugins_update/`, `cache/`, `logs/`, `bin/`, `xbin/`, `zip/` di dalamnya.
   Dua aplikasi tidak boleh menulis ke folder yang sama.
8. **Kunci global ADB.** `settings put global axeron_adb_key_pair` → `grimfox_adb_key_pair`.
   Kunci ini dibaca server saat start; kalau sama, satu aplikasi bisa memakai pairing milik
   aplikasi lain.
9. **File flag.** `ax_stealth` → `grimfox_stealth`, `ax_stop_plugins_with_server` →
   `grimfox_stop_plugins_with_server`.
10. **Binary native.** `libaxeron.so` → `libgrimfox.so`, `libaxsh.so` → `libgrimsh.so`,
    `libaxsh_host.so` → `libgrimsh_host.so`, `libaxreignite.so` → `libgrimreignite.so`,
    `libaxshboot.so` → `libgrimshboot.so`. Nama file binary tidak bentrok antar-A APK, tapi
    nama proses dan string di dalamnya collided, jadi keduanya diganti.
11. **Protokol shell.** Magic wire `AXSH` → `GFSH`, di sisi native (`grimsh_protocol.h`) dan
    sisi Kotlin (`Sessions.kt`). Klien shell dari aplikasi lain tidak akan tercatat sebagai
    sesi milik GrimFox.
12. **WebUI modul.** Skema `ax://` → `grimfox://`, helper `assets/js/axeron.js` →
    `assets/js/grimfox.js`, objek global `Axeron` → `Grimfox`. Modul yang ditulis untuk
    aplikasi lama memakai skema lama; yang baru memakai skema baru.
13. **Metadata modul.** Properti `axeronPlugin` → `grimfoxPlugin`, env `AXERON_PLUGIN` →
    `GRIMFOX_PLUGIN`, env versi `AXERONVER` → `GRIMFOXVER`, binary contoh `axtest` →
    `grimfoxtest`, `system.prop` contoh `debug.axeron.test_function` →
    `debug.grimfox.test_function`.

## Yang sengaja tidak diubah

- **Interop Shizuku.** AIDL `moe.shizuku.server.*` dan permission
  `moe.shizuku.manager.permission.API_V23` tetap dipakai. Keduanya milik proyek Shizuku,
  bukan milik aplikasi asal, dan bukan nama kelas/authority milik GrimFox, sehingga tidak
  menimbulkan tabrakan. Server GrimFox tetap bisa menerima binder dari aplikasi Shizuku
  resmi, seperti sebelumnya.
  Catatan: permission itu *diminta* oleh aplikasi klien dan hanya diperiksa sebagai tanda
  "aplikasi ini ingin API tingkat tinggi"; keputusan izannya tetap milik server GrimFox
  sendiri, jadi tidak ada ibaratBridging antara dua aplikasi.
- `libbusybox.so` dan `libresetprop.so`: binary pihak ketiga (Magisk), tanpa identitas aplikasi.
- `LICENSE`, `NOTICE`, `api/LICENSE`, `api/NOTICE`: teks hukum apa adanya. `NOTICE` kini
  menyebut GrimFox di bagian atas dan tetap mencantumkan AxManager/Axeron, Shizuku, BusyBox,
  resetprop, dan pustaka pihak ketiga lain.

## Native

Empat binary dibangun ulang dari source dengan NDK r29, untuk empat ABI (API 26, PIE,
static NDK libc++, alignment LOAD 16 KB): `libgrimfox.so`, `libgrimsh.so`,
`libgrimsh_host.so`, `libadb.so`.

`tools/rebuild-native.py` sekarang membangun **juga** kedua library JNI, karena keduanya
mendaftarkan native method dengan `RegisterNatives` memakai nama kelas: begitu package Kotlin
berubah, `.so` lama akan mencari kelas lama dan native tidak akan pernah terikat. Skrip
menolak menghasilkan binary yang masih memuat `axeron`, `axmanager`, `axsh`, atau `frb/`.

Perbedaan ukuran: `libgrimsh_host.so` dan `libadb.so` rebuilt lebih besar dari versi lama
(sekitar +180 KB per ABI), karena build lama memakai libc++ dari prefab proyek lain sedangkan
build ini memakai static libc++ dari NDK r29. Yang penting: tidak ada dependensi
`libc++_shared.so` yang baru, sehingga tidak perlu，但不能 ada library baru di dalam APK.

## Verifikasi otomatis

- `tools/check-branding.py` menjadi **audit kemandirian**: memindai seluruh source dan resource
  untuk token identitas lama (`frb.axeron`, `Axeron`, `AxManager`, `axsh`, `AXERON`, `AXSH`,
  `libax*`, `ax://`, …), lalu memeriksa bahwa identifier baru benar-benar ada. Dengan
  `--apk` ia juga memindai dex, manifest, dan binary di dalam APK.
- `./tools/check.sh` menjalankan audit itu, lalu unit test dan perbandingan screenshot.
- Hasil rilis dan checksum ada di `QA-RESULTS.json`, `release-metadata/`, dan `SHA256SUMS.txt`.

### Batas pengujian

Robolectric/Roborazzi bukan emulator perangkat lengkap dan bukan pengujian ponsel fisik.
Aktivasi Root/Wireless/OTG, izin lintas-aplikasi, pemasangan/EXEC/WebUI/update/hapus modul,
terminal interaktif, vendor ROM, serta alur updater jaringan produksi **belum diuji end-to-end
di perangkat fisik**. coexistence dengan aplikasi asal diverifikasi secara statis (identifier,
manifest, dex, binary), bukan dengan kedua APK benar-benar terpasang pada satu perangkat.
Lakukan smoke test pada perangkat milik sendiri sebelum distribusi luas.
