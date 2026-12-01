package com.grimfox.manager.ui.util

import android.util.Log
import com.topjohnwu.superuser.Shell
import com.grimfox.manager.GrimfoxApplication.Companion.grimfoxApp
import java.io.File

private const val TAG = "GrimfoxCli"

/** The manager's own grimsh client; it reaches the server through the in-process GrimBroker. */
private val grimshPath: String
    get() = File(grimfoxApp.applicationInfo.nativeLibraryDir, "libgrimsh.so").absolutePath

fun createShellBuilder(globalMnt: Boolean = false): Shell.Builder {
    return Shell.Builder.create().run {
        val cmd = buildString {
            append("'$grimshPath'")
            append(" || ")
            append("su")
            if (globalMnt) append(" --mount-master")
        }
        setCommands("sh", "-c", cmd)
    }
}

fun createShell(globalMnt: Boolean = false): Shell {
    return runCatching {
        createShellBuilder(globalMnt).build()
    }.getOrElse { e ->
        Log.w(TAG, "su failed: ", e)
        Shell.Builder.create().apply {
            if (globalMnt) setFlags(Shell.FLAG_MOUNT_MASTER)
        }.build()
    }
}

inline fun <T> withNewShell(
    globalMnt: Boolean = false,
    block: Shell.() -> T
): T {
    return createShell(globalMnt).use(block)
}
