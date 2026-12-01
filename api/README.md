# API protokol GrimFox

Source lokal untuk komunikasi client/server GrimFox melalui ADB atau Root.
Folder ini disertakan penuh dalam proyek, bukan submodule remote yang harus diunduh.

Protocol ini adalah turunan dari API Axeron/Shizuku. **GrimFox memakai namespace dan nama
miliknya sendiri** (`com.grimfox.*`), sehingga library di sini tidak bisa memakai binder,
provider, atau aksi intent dari aplikasi lain — dan sebaliknya. Klien yang masih memakai
API lama tidak akan tersambung ke GrimFox, dan GrimFox tidak akan menjawab permintaan
klien lama. Atribusi asli ada di `api/LICENSE` dan `api/NOTICE`.

Petunjuk build aplikasi dan konfigurasi rilis ada di [README utama](../README.md).

## Modules

| Module | What it is |
|---|---|
| `api` | Client API: `Grimfox` (binder, permission, listener), `relaunchServer`, file service, plugin, server info |
| `aidl` | Binder interface server (`IGrimfoxService`, `IGrimshProcess`, file service, Shizuku's) |
| `shared` | Konstanta bersama server dan klien (`GrimfoxApiConstant`, `ShizukuApiConstant`) |
| `provider` | `GrimfoxProvider`, lewat mana server menyerahkan binder ke aplikasi |
| `server-shared` | Kode sisi server yang dipakai bersama dengan manager |
| `grimsh` | Shell `grimsh`: klien native `libgrimsh.so`, broker in-app, bootstrap `app_process`, dan `GrimShellService` |
| `demo-grimsh` | Aplikasi uji untuk `grimsh` (lihat di bawah) |

## Kontrak protocol

| Yang | Nilai |
|---|---|
| Deskripsi binder | `com.grimfox.server.IGrimfoxService` |
| Package AIDL | `com.grimfox.server` |
| Provider | `<package aplikasi>.server`, suffix `.grimfox` untuk provider modul |
| Aksi intent | `GrimRuntime.REQUEST_PERMISSION`, `GrimRuntime.REQUEST_ACCESS`, `GrimRuntime.REQUEST_BINDER`, `GrimManager.TOAST`, `GrimManager.QUICK_SHELL`, `GrimServer.BINDER_RECEIVED` |
| Permission manager | `com.grimfox.manager.permission.MANAGER` |
| Socket shell | abstrak, nama acak `grimfox.<16 hex>` per start server |
| Magic wire shell | `GFSH` |

## Memakainya

### Sebagai proyek Gradle (cara yang dipakai GrimFox)

Modul-modul di folder ini sudah termasuk dalam build utama dan dipakai langsung:

```kotlin
dependencies {
    implementation(project(":api"))       // API klien
    implementation(project(":grimsh"))    // shell jarak jauh
}
```

### Sebagai pustaka Maven

Modul `grimsh` (dan `aidl` yang dipakainya) bisa diterbitkan sendiri untuk dipakai aplikasi
lain. Koordinat JitPack milik proyek asal (`com.github.fahrez182.Axeron-API`) **tidak** lagi
berlaku untuk folder ini: Gritus ini adalah API GrimFox dengan namespace sendiri, dan
diterbitkan dari repositori GrimFox. Rilis upstream tetap tersedia di JitPack dengan
nama-nama lamanya, dan tidak kompatibel dengan GrimFox.

API publik `grimsh` diawali `Grim`: `Grimsh`, `GrimBroker`, `GrimShellService`.

## Versioning

Konstanta versi API ada di `api/manifest.gradle.kts` (`api_version_major/minor/patch`).
Modul yang dipakai klien menampilkan versinya di `Grimfox.getAxeronInfo()`.

## demo-grimsh

Aplikasi uji untuk `grimsh`: menjalankan shell dari app biasa, memakai `GrimshRunner` dan
`UserService`. Ada dua service yang berjalan: `AxshService` (bawaan, `app_process`) dan
`UserService` (milik app, membutuhkan aktivasi root dari GrimFox). Lihat `api/grimsh/README.md`
untuk detailnya.
