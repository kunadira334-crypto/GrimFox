package com.grimfox.manager.receiver

import android.Manifest.permission.WRITE_SECURE_SETTINGS
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.topjohnwu.superuser.Shell
import com.grimfox.api.Grimfox
import com.grimfox.api.core.GrimfoxSettings
import com.grimfox.api.core.Starter
import com.grimfox.manager.adb.AdbStarter
import com.grimfox.manager.adb.BootWatchdogService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class BootCompleteReceiver : BroadcastReceiver() {

    companion object {
        const val TAG = "BootCompleteReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        // Hanya handle BOOT_COMPLETED
        val isBootAction =
            intent.action == Intent.ACTION_BOOT_COMPLETED ||
                    intent.action == Intent.ACTION_LOCKED_BOOT_COMPLETED

        if (!isBootAction || !GrimfoxSettings.getStartOnBoot()) {
            return
        }

        // Start on boot is its own deliberate start: it lifts a deliberate stop from before
        // the reboot, so auto-revive works as usual for the server it brings up.
        GrimfoxSettings.setServerStoppedByUser(false)

        if (context.packageManager.isSafeMode) {
            Log.d(TAG, "safeMode: ${context.packageManager.isSafeMode}")
            return
        }

        if (Grimfox.pingBinder()) {
            Log.d(TAG, "status: ${Grimfox.pingBinder()}")
            return
        }

        // The wait for Wi-Fi can take minutes, which a broadcast can't: a foreground service
        // does it and shows the steps (it ignores the second of the two boot broadcasts).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            context.checkSelfPermission(WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED &&
            GrimfoxSettings.getLastLaunchMode() == GrimfoxSettings.LaunchMethod.ADB
        ) {
            try {
                BootWatchdogService.start(context)
            } catch (e: Throwable) {
                // The start matters more than showing it: go on without the notification.
                Log.e(TAG, "Couldn't start the boot watchdog, starting directly", e)
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        AdbStarter.startAdbWireless(context.applicationContext)
                    } finally {
                        safeFinish(pending)
                    }
                }
            }
        } else if (GrimfoxSettings.getLastLaunchMode() == GrimfoxSettings.LaunchMethod.ROOT ||
            GrimfoxSettings.getLastLaunchMode() == GrimfoxSettings.LaunchMethod.ROOT_AS_SHELL
        ) {
            val pending = goAsync()
            val mode = GrimfoxSettings.getLastLaunchMode()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    startRoot(mode)
                } finally {
                    safeFinish(pending)
                }
            }
        } else {
            Log.w(TAG, "No support start on boot")
        }

        Log.d(TAG, "onReceive: ${intent.action}")
    }

    private fun startRoot(mode: Int) {
        if (!Shell.getShell().isRoot) {
            Shell.getCachedShell()?.close()
            return
        }

        val command = if (mode == GrimfoxSettings.LaunchMethod.ROOT_AS_SHELL) {
            "su 2000 -c \"${Starter.internalCommand}\""
        } else {
            Starter.internalCommand
        }

        Shell.cmd(command).exec()
    }

    fun safeFinish(pending: PendingResult) {
        try {
            pending.finish()
        } catch (e: Exception) {
            Log.e(TAG, "safeFinish failed", e)
        }
    }
}
