package com.grimfox.shell

import android.os.ParcelFileDescriptor
import android.os.RemoteException
import com.grimfox.server.IGrimfoxService
import com.grimfox.server.IGrimshProcess
import com.grimfox.shared.GrimfoxApiConstant
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.CountDownLatch
import kotlin.concurrent.thread

/**
 * grimsh for an app that has the grimsh module and runs [GrimBroker]: a shell on GrimFox's server
 * as a [java.lang.Process], started in this process. Nothing is exec'd, so `libgrimsh.so` needn't be
 * extracted (no `useLegacyPackaging`), and there is no socket or handshake: one binder call.
 *
 * For libsu, wrap it: `Shell.Builder.create().build(Grimsh.newProcess())`. For a terminal emulator
 * in the app, [newTerminal]; for a program run as it is, [exec].
 */
object Grimsh {

    /** What libgrimsh runs too (REMOTE_SHELL in main.cpp). */
    private const val SHELL = "/system/bin/sh"

    /** A [newTerminal] shell: a [Process] whose PTY can be resized. */
    abstract class Terminal : Process() {
        /** The terminal's new size, in character cells; the shell gets SIGWINCH. */
        abstract fun setWindowSize(rows: Int, cols: Int)
    }

    /**
     * Starts `sh` with [args] (`sh` semantics: none for a shell reading stdin, `-c cmd`, …) on the
     * server, on pipes this process keeps: stdin, stdout and stderr apart, the shell's exit code.
     *
     * Blocks: call it off the main thread. With GrimFox's permission on Ask, it waits on the
     * dialog (up to 15 s). [GrimBroker.start] must have run, as it holds or fetches the binder.
     *
     * @throws SecurityException when this app isn't allowed in GrimFox
     * @throws IOException when the server is out of reach or the shell can't start
     */
    @JvmStatic
    @Throws(IOException::class)
    fun newProcess(vararg args: String): Process =
        start(arrayOf(SHELL, *args), env = null, dir = null, pty = false, rows = 0, cols = 0, terminalEnv = emptyMap())

    /**
     * Runs [argv] as it is (no shell around it, argv[0] looked up in PATH), as
     * `Runtime.getRuntime().exec(argv, env, dir)` would on the server; otherwise as [newProcess].
     *
     * @param env the whole environment, `NAME=value` each; null for GrimFox's (as in QuickShell)
     * @param dir the working directory; null for the server's
     */
    @JvmStatic
    @JvmOverloads
    @Throws(IOException::class)
    fun exec(argv: Array<String>, env: Array<String>? = null, dir: String? = null): Process {
        require(argv.isNotEmpty()) { "empty command" }
        return start(argv, env = env, dir = dir, pty = false, rows = 0, cols = 0, terminalEnv = emptyMap())
    }

    /**
     * Like [newProcess], with the shell on a PTY on the server: a prompt, line editing, job
     * control, full-screen programs (`vi`, `top`). Everything it prints comes on
     * [Process.getInputStream] (the PTY merges stderr in, [Process.getErrorStream] stays empty);
     * write keys as the terminal sends them, ^C included, to [Process.getOutputStream].
     *
     * The shell gets GrimFox's environment with [env] laid over it, of which only what describes
     * the terminal is taken, as from grimsh in a terminal app: TERM, COLORTERM, LANG and LC_*.
     */
    @JvmStatic
    @JvmOverloads
    @Throws(IOException::class)
    fun newTerminal(
        rows: Int,
        cols: Int,
        args: Array<String> = emptyArray(),
        env: Map<String, String> = mapOf("TERM" to "xterm-256color"),
    ): Terminal = start(arrayOf(SHELL, *args), env = null, dir = null, pty = true, rows = rows, cols = cols, terminalEnv = env)

    private fun start(
        argv: Array<out String>,
        env: Array<String>?,
        dir: String?,
        pty: Boolean,
        rows: Int,
        cols: Int,
        terminalEnv: Map<String, String>,
    ): Terminal {
        val service = GrimBroker.service() ?: throw IOException(
            GrimBroker.unavailableReason()?.let { "GrimFox server is not reachable [$it]" }
                ?: "GrimFox server is not reachable"
        )

        // [0] read end, [1] write end. The server gets stdin's read end and the others' write
        // ends. A PTY merges stderr into stdout, so it has no pipe of its own then.
        val stdin = ParcelFileDescriptor.createPipe()
        val stdout = ParcelFileDescriptor.createPipe()
        val stderr = if (pty) null else ParcelFileDescriptor.createPipe()
        // The server writes the shell's exit code into its write end.
        val status = ParcelFileDescriptor.createPipe()
        val remoteEnds = listOfNotNull(stdin[0], stdout[1], stderr?.get(1), status[1])
        val ourEnds = listOfNotNull(stdin[1], stdout[0], stderr?.get(0), status[0])

        val launch = {
            val base = env ?: service.getEnvironment(GrimfoxApiConstant.server.TYPE_ENV)?.env
            val shellEnv =
                if (pty) Sessions.ptyEnvironment(base, terminalEnv.map { "${it.key}=${it.value}" }) else base
            service.newGrimshProcess(
                argv, shellEnv, dir, stdin[0], stdout[1], stderr?.get(1),
                pty, if (pty) Sessions.windowSize(rows, cols) else 0, status[1]
            )
                // A server from before grimsh doesn't know the call, and answers with nothing.
                ?: throw IOException("GrimFox server is too old for grimsh")
        }
        val remote = try {
            try {
                launch()
            } catch (_: SecurityException) {
                if (!GrimBroker.awaitPermission(service)) throw SecurityException(Sessions.DENIED_MESSAGE)
                launch()
            }
        } catch (e: Throwable) {
            ourEnds.forEach { it.closeQuietly() }
            if (e is RemoteException) throw IOException("GrimFox server failed", e)
            throw e
        } finally {
            // The server has its own copies now; ours would hide the shell's EOF from the reader.
            remoteEnds.forEach { it.closeQuietly() }
        }
        return RemoteShell(remote, stdin[1], stdout[0], stderr?.get(0), status[0])
    }

    private fun ParcelFileDescriptor.closeQuietly() {
        try {
            close()
        } catch (_: IOException) {
        }
    }

    /** The shell's ends of the pipes, and its exit code once the server writes it to [status]. */
    private class RemoteShell(
        private val remote: IGrimshProcess,
        stdin: ParcelFileDescriptor,
        stdout: ParcelFileDescriptor,
        stderr: ParcelFileDescriptor?,
        status: ParcelFileDescriptor,
    ) : Terminal() {

        private val input: OutputStream = ParcelFileDescriptor.AutoCloseOutputStream(stdin)
        private val output: InputStream = ParcelFileDescriptor.AutoCloseInputStream(stdout)
        private val error: InputStream =
            stderr?.let { ParcelFileDescriptor.AutoCloseInputStream(it) } ?: ByteArrayInputStream(ByteArray(0))

        private val exited = CountDownLatch(1)

        @Volatile
        private var code = -1

        init {
            // exitValue() must answer without blocking (libsu asks it to see if the shell lives).
            // A local read, not IGrimshProcess.waitFor: libsu's cached shell lives as long as the
            // app, and would hold one of the server's few binder threads all that time.
            thread(name = "grimsh-wait", isDaemon = true) {
                code = Sessions.awaitExit(status, remote)
                exited.countDown()
            }
        }

        override fun getOutputStream() = input

        override fun getInputStream() = output

        override fun getErrorStream() = error

        override fun waitFor(): Int {
            exited.await()
            return code
        }

        override fun exitValue(): Int {
            if (exited.count > 0) throw IllegalThreadStateException("grimsh shell still running")
            return code
        }

        override fun destroy() {
            try {
                remote.destroy()
            } catch (_: RemoteException) {
            }
        }

        override fun setWindowSize(rows: Int, cols: Int) {
            try {
                remote.setWindowSize(Sessions.windowSize(rows, cols))
            } catch (_: RemoteException) {
            }
        }
    }
}
