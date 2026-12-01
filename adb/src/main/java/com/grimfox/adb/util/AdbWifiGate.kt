package com.grimfox.adb.util

import android.Manifest.permission.WRITE_SECURE_SETTINGS
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings

class AdbWifiGate(
    private val ctx: Context,
    private val timeoutMs: Long = 5_000,
    private val onReady: () -> Unit,
    private val onFail: () -> Unit
) {
    private val handler = Handler(Looper.getMainLooper())
    private val startAt = SystemClock.uptimeMillis()

    fun start() {
        check()
    }

    private fun check() {
        // Android 17 (API 37)+: Settings.Global reads of ADB toggles return a fake 0 to
        // apps, so this gate can no longer see the real state. Skip it — the mDNS lookup
        // and TLS handshake that follow are the real check.
        val enabled =
            if (Build.VERSION.SDK_INT >= 37) {
                true
            } else {
                Settings.Global.getInt(
                    ctx.contentResolver,
                    "adb_wifi_enabled",
                    0
                ) == 1
            }

        if (enabled) {
            onReady()
            return
        }

        val permission =
            ctx.checkSelfPermission(WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

        if (!permission) {
            onFail()
            return
        }

        if (SystemClock.uptimeMillis() - startAt > timeoutMs) {
            onFail()
            return
        }

        handler.postDelayed({ check() }, 300)
    }
}
