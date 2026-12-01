package com.grimfox.manager.data

import android.content.Context
import android.util.Log
import com.grimfox.api.Grimfox
import java.io.File

/**
 * `/sdcard/grimfox/grimsh`: a tiny `sh` wrapper around our libgrimsh.so, so a terminal has one name
 * to run however often GrimFox updates (and its /data/app path with it).
 *
 * /sdcard is noexec, so it is run as `sh /sdcard/grimfox/grimsh`, or copied once into a terminal's
 * own bin. Either way it heals itself: when the path it was written with is gone, `pm path`
 * finds the current one. It is rewritten whenever its content differs (on the server binder and
 * when the QuickShell card is opened); the manager can't write /sdcard itself, the server does.
 */
object GrimshLauncher {

    private const val TAG = "GrimshLauncher"

    const val PATH = "/sdcard/grimfox/grimsh"

    fun binaryPath(context: Context): String =
        File(context.applicationInfo.nativeLibraryDir, "libgrimsh.so").absolutePath

    /** `sh` + the launcher, for any terminal that can read /sdcard. */
    const val RUN_COMMAND = "sh $PATH"

    /** Once in Termux, then `grimsh` is a command like any other. */
    const val TERMUX_INSTALL_COMMAND = "install -m 700 $PATH \$PREFIX/bin/grimsh"

    fun script(context: Context): String {
        val binary = binaryPath(context)
        // nativeLibraryDir ends in the APK's lib folder name for this device: arm64, arm, x86_64.
        val abi = File(context.applicationInfo.nativeLibraryDir).name
        val pkg = context.packageName
        return """
            |#!/system/bin/sh
            |# grimsh launcher, written by GrimFox. Safe to copy anywhere.
            |# The path changes with every GrimFox update; pm then finds the new one.
            |GFSH='$binary'
            |[ -x "${'$'}GFSH" ] || GFSH="${'$'}(pm path $pkg | sed -n 's/^package://;s/base\.apk${'$'}//p')lib/$abi/libgrimsh.so"
            |exec "${'$'}GFSH" "${'$'}@"
            |""".trimMargin()
    }

    /**
     * Writes [PATH] when it is missing or differs from [script]. Blocking (binder + file I/O):
     * call it off the main thread. False when the server is out of reach or the write failed.
     */
    fun ensure(context: Context): Boolean {
        val fs = Grimfox.newFileService() ?: return false
        val wanted = script(context)
        val current = runCatching {
            if (!fs.exists(PATH)) null
            else fs.setFileInputStream(PATH).use { it.readBytes().decodeToString() }
        }.getOrNull()
        if (current == wanted) return true

        val session = fs.getStreamSession(PATH, true, false) ?: return false
        return try {
            session.outputStream.use { it.write(wanted.toByteArray()) }
            Log.i(TAG, "wrote $PATH")
            true
        } catch (e: Exception) {
            Log.w(TAG, "can't write $PATH", e)
            false
        }
    }
}
