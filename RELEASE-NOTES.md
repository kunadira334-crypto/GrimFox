## Pembaruan v3.2.6

- **Server benar-benar bisa dimatikan.** Shutdown dari menu daya tidak lagi dianggap crash lalu dihidupkan diam-diam oleh auto-revive. Status "dimatikan sengaja" disimpan di `server_stopped_by_user` dan hanya dibersihkan saat aktivasi manual, Restart, atau Start-on-Boot. Auto-revive untuk crash sungguhan tetap bekerja.
- **Animasi perpindahan menu dilengkapi.** Gravity Drop, Liquid Slingshot, Magnetic Spring, dan Jelly Wobble sekarang punya gerak sendiri (sebelumnya geser generik). Tombol Back membalik animasi maju, dan halaman detail tenggelam saat kembali.

## Cara memasang

1. Unduh `GrimFox_v3.2.6_32600-release.apk` di bawah.
2. Buka file APK di perangkat (izinkan pemasangan dari sumber tidak dikenal bila diminta), atau lewat komputer: `adb install GrimFox_v3.2.6_32600-release.apk`.
3. Buka GrimFox dan tekan **Aktifkan** sekali.
4. Setelah ponsel dimatikan atau diulang, buka GrimFox lalu aktifkan kembali.

**Modul plugin:** menu **Plugin** → pilih file zip modul → tunggu sampai log berakhir `- Done`.
