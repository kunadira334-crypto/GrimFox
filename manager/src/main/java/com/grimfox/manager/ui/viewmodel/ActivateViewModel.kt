package com.grimfox.manager.ui.viewmodel

import android.app.AppOpsManager
import android.app.ForegroundServiceStartNotAllowedException
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.topjohnwu.superuser.Shell
import com.grimfox.adb.AdbPairingService
import com.grimfox.adb.util.AdbEnvironment
import com.grimfox.api.Grimfox
import com.grimfox.api.GrimfoxInfo
import com.grimfox.api.GrimfoxPluginService
import com.grimfox.api.core.GrimfoxSettings
import com.grimfox.api.core.Starter
import com.grimfox.manager.R
import com.grimfox.manager.GrimfoxApplication
import com.grimfox.manager.adb.ActivationLog
import com.grimfox.manager.adb.AdbStarter
import com.grimfox.manager.adb.AdbStarter.stopTcp
import com.grimfox.manager.adb.AdbStateInfo
import com.grimfox.manager.ui.component.ActionLog
import com.grimfox.manager.ui.util.Stealth
import com.grimfox.manager.ui.util.awaitGrimfoxBinder
import com.grimfox.shared.GrimfoxApiConstant
import com.grimfox.shared.PathHelper
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlinx.coroutines.withTimeoutOrNull

class ActivateViewModel : ViewModel() {

    companion object {
        const val TAG = "AdbViewModel"
        const val ACTIVATE_FAILED = -1
        const val ACTIVATE_PROCESS = 0
        const val ACTIVATE_SUCCESS = 1

        /** How long an update may take, from the starter's run to the new server's binder. */
        const val UPDATE_TIMEOUT = 15000L

        /**
         * Cold start: how long a live server gets to push its binder before the flow reports
         * "not running". The push normally lands in under a second (BinderSender re-pushes
         * when this uid becomes active), so three seconds only separates "late" from "down".
         */
        private const val COLD_BINDER_WAIT_MS = 3_000L

        /**
         * Revive: how long a binder that is merely late gets before the starter is re-run.
         * The starter kills a running server first, so it must not race a push in flight.
         */
        private const val REVIVE_BINDER_WAIT_MS = 3_000L

        /**
         * Revive: after repeated failures the next try waits this long — enough not to hammer
         * a channel that is down, little enough that the card returns to Active on its own
         * while the phone is still on. Failures never stop the retries for good.
         */
        private const val REVIVE_BACKOFF_MS = 60_000L

        /**
         * Revive: how long the binder may take to appear after the starter has run. Polled,
         * not slept, so a server back sooner ends the wait sooner.
         */
        private const val REVIVE_BIND_UP_MS = 10_000L

        /**
         * Heartbeat: how often a live app process re-checks that the server is up. The death
         * listeners only report what this process happens to see, and a revive that failed
         * while no adb channel existed (WiFi asleep, adbd not listening after idle) used to
         * leave the status at "not running" until the user pressed Activate by hand. This
         * tick retries until the server is back — trySilentRevive throttles itself — so while
         * the phone is on the status heals alone. After a reboot nothing is running until the
         * user activates, which is exactly the intended behaviour.
         */
        private const val HEARTBEAT_MS = 10_000L

        /**
         * Revive: hard cap for one whole attempt (port lookup + starter + bind window). The
         * wireless port lookup below API 37 has no inner timeout: a lookup that never reports
         * used to leave the revive job active forever, which every later call read as "an
         * attempt is already on its way" — no further revive ever ran and the card stayed at
         * "not running" until the user activated by hand. The cap bounds every attempt, and
         * the job clears its own reference in a finally, so a stuck attempt cannot block the
         * next one.
         */
        private const val REVIVE_TOTAL_MS = 45_000L
    }

    // As grimfoxObserve decides it: an Updating set here is kept through the Disable that a
    // refused server's release sends (see isStillUpdating), so the card would wait forever.
    var activateStatus by mutableStateOf<ActivateStatus>(
        if (Grimfox.pingBinder() && !releaseIfRefused()) getStatus(Grimfox.getGrimfoxInfo())
        else ActivateStatus.Disable
    )
    private set

    /** The running update (see startUpdate); above init, whose collector may already set it. */
    private var updateJob: Job? = null

    var grimfoxInfo by mutableStateOf(GrimfoxInfo())
        private set

    /** Whether the server holds its wakelock, as the server reports it. */
    var wakeLockHeld by mutableStateOf(false)
        private set

    /** Saves the choice so it is applied again on every (re)connect, then asks the server. */
    fun setWakeLock(enabled: Boolean) {
        GrimfoxSettings.setWakeLock(enabled)
        applyWakeLock(enabled)
    }

    /**
     * False once the server was asked to hold its wakelock and doesn't: its acquire failed (a
     * ROM or mode that refuses it), so the toggle has nothing to switch. While it is off there
     * is no way to tell, and the toggle stays.
     */
    var wakeLockUsable by mutableStateOf(true)
        private set

    private fun applyWakeLock(enabled: Boolean) {
        viewModelScope.launch {
            wakeLockHeld = withContext(Dispatchers.IO) {
                Grimfox.setWakeLock(enabled)
                Grimfox.isWakeLockHeld()
            }
            wakeLockUsable = !enabled || wakeLockHeld
        }
    }

    var isShizukuActive by mutableStateOf(
        Grimfox.getShizukuService() != null
    )
        private set

    fun setShizukuIntercept(enable: Boolean) {
        viewModelScope.launch(Dispatchers.Main) {
            isShizukuActive = enable
            Grimfox.enableShizukuService(enable)
        }
    }

    fun checkShizukuIntercept() {
        viewModelScope.launch(Dispatchers.Main) {
            isShizukuActive = Grimfox.pingBinder() && Grimfox.getShizukuService() != null
        }
    }

    /**
     * Whether every plugin is stopped once the server dies. The setting is a flag file the
     * server's death watchdog reads at that moment, so it holds without the app running. It
     * lives in the current mode's folder and is written through the server, as its own uid.
     */
    var isStopPluginsWithServer by mutableStateOf(false)
        private set

    private fun stopPluginsFlag(): String = File(
        PathHelper.getWorkingPath(Grimfox.getGrimfoxInfo().isRoot(), GrimfoxApiConstant.folder.PARENT),
        GrimfoxApiConstant.folder.STOP_PLUGINS_WITH_SERVER
    ).absolutePath

    fun checkStopPluginsWithServer() {
        viewModelScope.launch {
            isStopPluginsWithServer = withContext(Dispatchers.IO) {
                runCatching { Grimfox.newFileService()?.exists(stopPluginsFlag()) == true }
                    .getOrDefault(false)
            }
        }
    }

    /** The flag as it is on disk now, not as last shown. */
    private fun readStopPluginsFlag(): Boolean =
        runCatching { Grimfox.newFileService()?.exists(stopPluginsFlag()) == true }.getOrDefault(false)

    /**
     * Stops the server from the power menu. With the stop-plugins setting on, the plugins are
     * stopped first, in [log] and cancellable, which leaves the death watchdog nothing to do.
     * The stop is recorded as deliberate first: without that, the binder-dead listener and the
     * heartbeat read the death as a crash and silently revive the server the user just
     * switched off.
     */
    suspend fun shutdownServer(log: ActionLog): Boolean = withContext(Dispatchers.IO) {
        if (readStopPluginsFlag() && !GrimfoxPluginService.stopAllPlugins(log::out, log::err)) {
            return@withContext false
        }
        GrimfoxSettings.setServerStoppedByUser(true)
        log.setCancellable(false)
        log.out("- Stopping the server\n")
        Grimfox.destroy()
        log.out("- Server stopped\n")
        true
    }

    /**
     * Restarts the server from the power menu, then ignites in [log]. With the stop-plugins
     * setting on, the plugins are stopped before the old server goes: left to its death
     * watchdog, they would be killed while the new server's igniter already skips them as
     * running, and stay stopped. Cancel is off while the server is replaced, as a starter cut
     * short after killing the old server leaves none.
     */
    suspend fun restartServer(log: ActionLog): Boolean = withContext(Dispatchers.IO) {
        if (readStopPluginsFlag() && !GrimfoxPluginService.stopAllPlugins(log::out, log::err)) {
            return@withContext false
        }
        // A restart is a deliberate start: any earlier deliberate stop no longer applies.
        GrimfoxSettings.setServerStoppedByUser(false)

        log.setCancellable(false)
        val old = Grimfox.getBinder()
        val received = CompletableDeferred<Unit>()
        val failed = CompletableDeferred<Unit>()
        // A new binder, not the old server pushing its own again.
        val listener = Grimfox.OnBinderReceivedListener {
            if (Grimfox.getBinder() !== old) received.complete(Unit)
        }
        Grimfox.addBinderReceivedListener(listener)
        // The ignite below runs in view instead of the one the new binder would start.
        Grimfox.suppressAutoIgnite = true
        val up = try {
            Grimfox.relaunchServer({ failed.complete(Unit) }) { line, error ->
                if (error) log.err(line) else log.out(line)
            }
            withTimeoutOrNull(UPDATE_TIMEOUT) {
                merge(flow { received.await(); emit(true) }, flow { failed.await(); emit(false) })
                    .first()
            } == true
        } finally {
            Grimfox.removeBinderReceivedListener(listener)
        }
        if (!up) {
            Grimfox.suppressAutoIgnite = false
            log.err(
                if (failed.isCompleted) "! The starter can't be run from here: start the server again\n"
                else "! No new server within ${UPDATE_TIMEOUT / 1000}s\n"
            )
            return@withContext false
        }
        log.out("- Server is up\n")

        log.setCancellable(true)
        GrimfoxPluginService.igniteSuspendService(onStdout = log::out, onStderr = log::err)
    }

    fun updateStopPluginsWithServer(enable: Boolean) {
        viewModelScope.launch {
            isStopPluginsWithServer = enable
            withContext(Dispatchers.IO) {
                runCatching {
                    val fs = Grimfox.newFileService() ?: return@runCatching
                    val flag = stopPluginsFlag()
                    if (enable) fs.createNewFile(flag) else fs.delete(flag)
                }
            }
            // Show what is really on disk, in case the write failed.
            checkStopPluginsWithServer()
        }
    }

    /** See [Stealth]: shown as on disk, which the request-access activity is kept in line with. */
    var isStealth by mutableStateOf(false)
        private set

    fun checkStealth(context: Context) {
        viewModelScope.launch {
            isStealth = withContext(Dispatchers.IO) { Stealth.isOn().also { Stealth.sync(context, it) } }
        }
    }

    fun updateStealth(context: Context, enable: Boolean) {
        viewModelScope.launch {
            isStealth = enable
            isStealth = withContext(Dispatchers.IO) { Stealth.set(context, enable) }
        }
    }

    var isNotificationEnabled by mutableStateOf(false)
        private set

    var devSettings by mutableStateOf(false)
        private set

    fun setLaunchDevSettings(launch: Boolean) {
        viewModelScope.launch(Dispatchers.Main) {
            devSettings = launch
        }
    }

    var tryActivate by mutableStateOf(false)
        private set

    fun setTryToActivate(activate: Boolean) {
        viewModelScope.launch(Dispatchers.Main) {
            tryActivate = activate
        }
    }

    fun resetStatus() {
        activateStatus = ActivateStatus.Disable
    }

    suspend fun awaitRunning(timeout: Long = 10000) {
        if (activateStatus is ActivateStatus.Running || activateStatus is ActivateStatus.NeedExtraStep) return
        withTimeoutOrNull(timeout) {
            snapshotFlow { activateStatus }.first {
                it is ActivateStatus.Running || it is ActivateStatus.NeedExtraStep
            }
        }
    }


    sealed class ActivateStatus {
        object Disable : ActivateStatus()
        class NeedExtraStep(val grimfoxInfo: GrimfoxInfo) : ActivateStatus()
        class Updating(val grimfoxInfo: GrimfoxInfo) : ActivateStatus()
        class Running(val grimfoxInfo: GrimfoxInfo) : ActivateStatus()
    }

    private fun getStatus(grimfoxInfo: GrimfoxInfo): ActivateStatus {
        val isNeedExtraStep = grimfoxInfo.isNeedExtraStep() || (grimfoxInfo.isRunning() && Grimfox.checkRemotePermission("android.permission.GRANT_RUNTIME_PERMISSIONS") != PackageManager.PERMISSION_GRANTED)
        return when {
            grimfoxInfo.isNeedUpdate() -> {
                ActivateStatus.Updating(grimfoxInfo)
            }

            isNeedExtraStep -> {
                ActivateStatus.NeedExtraStep(grimfoxInfo)
            }

            grimfoxInfo.isRunning() -> {
                ActivateStatus.Running(grimfoxInfo)
            }

            else -> ActivateStatus.Disable
        }
    }

    /**
     * A server that refuses us (left running across a reinstall, it knows our old uid) is taken
     * as stopped: its binder is let go, nothing is updated through it, and the user starts the
     * server again, which kills it. Its exit() refuses us too, so destroy() only lets go.
     */
    private fun releaseIfRefused(): Boolean {
        if (!Grimfox.isRefusedByServer()) return false
        Log.w("GrimFoxBinder", "server refuses the manager, taking it as stopped")
        Grimfox.destroy()
        return true
    }

    private var reviveJob: Job? = null
    private var lastReviveAt = 0L
    private var consecutiveReviveFailures = 0

    /**
     * The card can be parked at "not running" while the server actually answers — a cold-start
     * race, a serverInfo call that failed once, an update that gave up. Nothing else corrects
     * that state in a living process: the server's re-push of its binder is deduped per pid, so
     * the received listener never fires again. Re-reading the real state here is what brings the
     * card back by itself.
     */
    private fun restoreFromLiveBinder(): Boolean {
        if (!Grimfox.pingBinder()) return false
        if (releaseIfRefused()) return false
        val info = Grimfox.getGrimfoxInfo()
        val restored = getStatus(info)
        // Only states whose side effects are safe to apply here. A genuine "needs update"
        // reaches the collector through the binder-received listener, and restoring into
        // Updating without startUpdate() would park the card just as dead as Disable.
        if (restored !is ActivateStatus.Running && restored !is ActivateStatus.NeedExtraStep) return false
        Log.i("GrimFoxBinder", "card was at Disable with a live binder -> ${restored::class.simpleName}")
        grimfoxInfo = info
        activateStatus = restored
        if (restored is ActivateStatus.Running) {
            consecutiveReviveFailures = 0
            // The same side effects a fresh connection runs in the collector, idempotent here.
            Grimfox.setPreferSystemBinaries(GrimfoxSettings.getPreferSystemBinaries())
            applyWakeLock(GrimfoxSettings.getWakeLock())
            checkShizukuIntercept()
        }
        return true
    }

    /** The starter over root, for a server that was started that way. True when it ran. */
    private suspend fun startViaRoot(mode: Int): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val command = if (mode == GrimfoxSettings.LaunchMethod.ROOT_AS_SHELL) {
                "su 2000 -c \"${Starter.internalCommand}\""
            } else {
                Starter.internalCommand
            }
            val result = Shell.cmd(command).exec()
            result.out.forEach(ActivationLog::output)
            result.err.forEach(ActivationLog::output)
            result.isSuccess
        }.getOrDefault(false)
    }

    /**
     * Bring a dead server back without involving the user: re-run the starter over whichever
     * channel this phone has — the adb channel (TCP port when adbd listens there, otherwise
     * wireless debugging), or root when the server was started that way. Returns false when no
     * revive channel exists right now; the caller keeps the card as it is, since the heartbeat
     * retries and a channel that appears later (Wi-Fi back on, backoff expired) heals the
     * status alone. [onFailed] runs when the attempt itself could not bring the server back.
     */
    private fun trySilentRevive(reason: String, onFailed: () -> Unit = {}): Boolean {
        if (reviveJob?.isActive == true) return true
        // A stop the user asked for is not a death to undo.
        if (GrimfoxSettings.getServerStoppedByUser()) return false
        if (!GrimfoxSettings.getAutoRevive()) return false
        val now = SystemClock.uptimeMillis()
        if (consecutiveReviveFailures >= 3) {
            // Failures only slow the next try down: wait REVIVE_BACKOFF_MS since the last one,
            // then count from scratch — while the phone is on, the retrying never ends.
            if (now - lastReviveAt < REVIVE_BACKOFF_MS) return false
            consecutiveReviveFailures = 0
        }
        if (now - lastReviveAt < 30_000L) return true  // an attempt is already on its way
        lastReviveAt = now

        val ctx = GrimfoxApplication.grimfoxApp
        val tcpPort = AdbEnvironment.getAdbTcpPort()
        val canTcp = tcpPort > 0
        val canWifi = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                AdbEnvironment.isWifiConnected(ctx)
        val launchMode = GrimfoxSettings.getLastLaunchMode()
        // Root only when the server was started that way: the starter above killed nothing, so
        // su is the natural channel — and never a known-denied one (no surprise su prompt).
        val canRoot = (launchMode == GrimfoxSettings.LaunchMethod.ROOT ||
                launchMode == GrimfoxSettings.LaunchMethod.ROOT_AS_SHELL) &&
                Shell.isAppGrantedRoot() != false
        if (!canTcp && !canWifi && !canRoot) return false

        reviveJob = viewModelScope.launch {
            try {
                // adbd and the process need a moment after the death. Poll instead of waiting a
                // fixed beat: a server that is alive but slow to reach this (restarted) process
                // would otherwise be killed and started again by the starter below, which takes
                // the running server down first.
                val deadline = SystemClock.uptimeMillis() + REVIVE_BINDER_WAIT_MS
                while (SystemClock.uptimeMillis() < deadline && !Grimfox.pingBinder()) delay(200)
                if (Grimfox.pingBinder()) {
                    restoreFromLiveBinder()
                    return@launch
                }
                ActivationLog.warn("Server $reason — starting it again silently…")
                var failed = false
                // One attempt is bounded end to end; see REVIVE_TOTAL_MS for why.
                withTimeoutOrNull(REVIVE_TOTAL_MS) {
                    when {
                        canTcp -> AdbStarter.startAdbClient(ctx, tcpPort) { info ->
                            if (info !is AdbStateInfo.Success) failed = true
                        }

                        canWifi -> AdbStarter.startAdbWireless(ctx) { info ->
                            if (info !is AdbStateInfo.Success) failed = true
                        }

                        else -> if (!startViaRoot(launchMode)) failed = true
                    }
                    // The starter's bind window: poll instead of sleeping through it, so a server
                    // that is back sooner ends the wait sooner.
                    val bindDeadline = SystemClock.uptimeMillis() + REVIVE_BIND_UP_MS
                    while (SystemClock.uptimeMillis() < bindDeadline && !Grimfox.pingBinder()) delay(200)
                }
                if (Grimfox.pingBinder()) {
                    consecutiveReviveFailures = 0
                    restoreFromLiveBinder()
                    ActivationLog.success("Server is back — no activation needed")
                } else {
                    consecutiveReviveFailures++
                    ActivationLog.error(
                        "Couldn't revive the server (${consecutiveReviveFailures}×)" +
                            if (failed) " — starter failed" else ""
                    )
                    onFailed()
                }
            } finally {
                // Released whatever happens (including cancellation): a stuck attempt can never
                // read as "already on its way" and block every later revive.
                reviveJob = null
            }
        }
        return true
    }

    fun grimfoxObserve(): Flow<ActivateStatus> = callbackFlow {
        if (Grimfox.pingBinder() && releaseIfRefused()) {
            trySend(ActivateStatus.Disable)
        } else if (Grimfox.pingBinder()) {
            val grimfoxInfo = Grimfox.getGrimfoxInfo()
            val status = getStatus(grimfoxInfo)
            Log.i("GrimFoxBinder", "Initial status determined: ${status::class.simpleName}")
            trySend(status)
        } else {
            // No binder in this process yet: a fresh process after the system dropped the old
            // one while the phone sat idle. The server's push normally arrives within a second
            // (BinderSender re-pushes when this uid becomes active), so wait for it — but when
            // none comes, the server really is down, and this Disable is what makes the
            // cold-start revive in init run at all. Without an emission here the flow stayed
            // silent, the status sat at "not running", and the server was never brought back
            // until the user activated by hand.
            // One evaluation decides, so a push landing between two checks can't leave the
            // flow silent either: the listeners below are registered only after this block
            // and would not catch an arrival made in here. Refused and never-arrived both
            // mean "stopped", and both must reach the collector so its revive runs.
            awaitGrimfoxBinder(COLD_BINDER_WAIT_MS)
            val status = when {
                releaseIfRefused() -> ActivateStatus.Disable
                Grimfox.pingBinder() -> getStatus(Grimfox.getGrimfoxInfo())
                else -> ActivateStatus.Disable
            }
            Log.i(
                "GrimFoxBinder",
                "Cold start after ${COLD_BINDER_WAIT_MS}ms: ${status::class.simpleName}"
            )
            trySend(status)
        }
        val receivedListener = Grimfox.OnBinderReceivedListener {
            Log.i("GrimFoxBinder", "onBinderReceived listener triggered")
            // destroy() tells the dead listener below, which sends Disable.
            if (releaseIfRefused()) return@OnBinderReceivedListener
            val grimfoxInfo = Grimfox.getGrimfoxInfo()
            val status = getStatus(grimfoxInfo)
            Log.i("GrimFoxBinder", "New status after binder received: ${status::class.simpleName}")
            trySend(status)
        }
        val deadListener = Grimfox.OnBinderDeadListener {
            Log.i("GrimFoxBinder", "onBinderDead")
            // A dead server used to mean the user had to activate again. Revive it silently
            // over whichever channel is open, and keep the card's state while the heartbeat
            // keeps retrying: the phone being on must never end in a manual activation. Only
            // when revive is turned off is the death shown as it happens — and a stop the user
            // asked for is always shown, never revived.
            if (!trySilentRevive("died") &&
                (!GrimfoxSettings.getAutoRevive() || GrimfoxSettings.getServerStoppedByUser())
            ) {
                trySend(ActivateStatus.Disable)
            }
        }
        Grimfox.addBinderReceivedListener(receivedListener)
        Grimfox.addBinderDeadListener(deadListener)
        awaitClose {
            Grimfox.removeBinderReceivedListener(receivedListener)
            Grimfox.removeBinderDeadListener(deadListener)
        }
    }

    init {
        viewModelScope.launch {
            grimfoxObserve().collect { status ->
                // The old server dies as the starter replaces it: wait for the new one, but only
                // while the update runs.
                val isStillUpdating = status is ActivateStatus.Disable &&
                        activateStatus is ActivateStatus.Updating && updateJob?.isActive == true
                grimfoxInfo = when (status) {
                    is ActivateStatus.Running -> {
                        consecutiveReviveFailures = 0
                        checkShizukuIntercept()
                        // Re-apply the PATH preference on every (re)connect.
                        Grimfox.setPreferSystemBinaries(GrimfoxSettings.getPreferSystemBinaries())
                        // The server forgets the wakelock when it stops; hold it again if wanted.
                        applyWakeLock(GrimfoxSettings.getWakeLock())
                        status.grimfoxInfo
                    }

                    is ActivateStatus.Updating -> {
                        status.grimfoxInfo
                    }

                    is ActivateStatus.NeedExtraStep -> {
                        status.grimfoxInfo
                    }

                    else -> {
                        if (isStillUpdating) {
                            (activateStatus as ActivateStatus.Updating).grimfoxInfo
                        } else {
                            GrimfoxInfo()
                        }
                    }
                }
                if (isStillUpdating) return@collect
                Log.i("GrimFoxBinder", "status: $status")
                activateStatus = status
                if (status is ActivateStatus.Updating) startUpdate() else setTryToActivate(false)
                if (status is ActivateStatus.Disable) {
                    // Cold start with the server down: quietly try to bring it back before
                    // the user even reaches for the Activate button.
                    trySilentRevive("wasn't running")
                }
            }
        }

        // Heartbeat: while this process lives, keep the server up by itself. See
        // HEARTBEAT_MS for why this exists: without it, one failed revive left the card on
        // "not running" until the user acted, even though the phone never rebooted.
        viewModelScope.launch {
            while (true) {
                delay(HEARTBEAT_MS)
                if (updateJob?.isActive == true) continue
                // The card parked at "not running" while the server answers: only this loop
                // corrects it in a living process (the re-push is deduped per pid) — this is
                // what makes the status heal by itself.
                if (activateStatus is ActivateStatus.Disable && Grimfox.pingBinder()) {
                    restoreFromLiveBinder()
                }
                val down = when {
                    activateStatus is ActivateStatus.Disable -> true
                    activateStatus is ActivateStatus.Running && !Grimfox.pingBinder() -> true
                    else -> false
                }
                if (!down) continue
                if (!trySilentRevive("heartbeat")) {
                    // Park only when revive is off. While it may still come back — a channel
                    // that returns, a backoff that expires — the card stays as it is and the
                    // next tick tries again.
                    if (!GrimfoxSettings.getAutoRevive()) showStopped()
                }
            }
        }
    }

    /** The card's honest state when nothing runs and no revive attempt is on its way. */
    private fun showStopped() {
        if (activateStatus is ActivateStatus.Disable) return
        activateStatus = ActivateStatus.Disable
        grimfoxInfo = GrimfoxInfo()
        setTryToActivate(false)
    }

    /**
     * Replaces a server that needs updating, wherever its Updating came from. Gives up at once
     * when the starter can't be run (a server from before grimsh hasn't the call for it), or when
     * no new server comes within [UPDATE_TIMEOUT]: the card goes to Disable, the old server is
     * let go, and the user starts the server again, which kills whatever is left of it.
     */
    private fun startUpdate() {
        if (updateJob?.isActive == true) return
        Log.i("GrimFoxBinder", "Server needs update, starting update process")
        setTryToActivate(true)
        updateJob = viewModelScope.launch {
            val failed = CompletableDeferred<Unit>()
            Grimfox.relaunchServer { failed.complete(Unit) }
            val updated = withTimeoutOrNull(UPDATE_TIMEOUT) {
                merge(
                    snapshotFlow { activateStatus }
                        .filter { it is ActivateStatus.Running || it is ActivateStatus.NeedExtraStep }
                        .map { true },
                    flow { failed.await(); emit(false) }
                ).first()
            } == true
            if (updated) return@launch
            Log.w(
                "GrimFoxBinder",
                if (failed.isCompleted) "server can't be updated in place, giving up"
                else "server update timed out after $UPDATE_TIMEOUT ms, giving up"
            )
            activateStatus = ActivateStatus.Disable
            grimfoxInfo = GrimfoxInfo()
            setTryToActivate(false)
            // On a timeout the old server may live on; a new one that came just now is kept.
            if (!failed.isCompleted) withContext(Dispatchers.IO) {
                if (Grimfox.pingBinder() && !Grimfox.isUpdated()) Grimfox.destroy()
            }
        }
    }

    suspend fun startRoot(): Int = startRootInternal(GrimfoxSettings.LaunchMethod.ROOT)

    suspend fun startRootAsShell(): Int = startRootInternal(GrimfoxSettings.LaunchMethod.ROOT_AS_SHELL)

    private suspend fun startRootInternal(mode: Int): Int = withContext(Dispatchers.IO) {
        runCatching {
            if (tryActivate) return@withContext ACTIVATE_PROCESS
            setTryToActivate(true)
            GrimfoxSettings.setServerStoppedByUser(false)

            ActivationLog.info("Requesting root access…")
            if (!Shell.getShell().isRoot) {
                ActivationLog.error("Root access wasn't granted (no su, or the request was denied)")
                Shell.getCachedShell()?.close()
                return@withContext ACTIVATE_FAILED
            }
            ActivationLog.success("Root access granted")

            val command = if (mode == GrimfoxSettings.LaunchMethod.ROOT_AS_SHELL) {
                "su 2000 -c \"${Starter.internalCommand}\""
            } else {
                Starter.internalCommand
            }

            ActivationLog.info(
                if (mode == GrimfoxSettings.LaunchMethod.ROOT_AS_SHELL) "Running the starter as shell (uid 2000)…"
                else "Running the starter as root…"
            )
            val result = Shell.cmd(command).exec()
            result.out.forEach(ActivationLog::output)
            result.err.forEach(ActivationLog::output)
            if (result.isSuccess) {
                ActivationLog.success("Starter finished")
                GrimfoxSettings.setLastLaunchMode(mode)
                ACTIVATE_SUCCESS
            } else {
                ActivationLog.error("Starter exited with code ${result.code}")
                ACTIVATE_FAILED
            }
        }.getOrElse {
            ActivationLog.error("Root activation failed", it)
            ACTIVATE_FAILED
        }.also {
            Shell.getCachedShell()?.close()
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    fun updateNotificationState(context: Context) {
        viewModelScope.launch {
            isNotificationEnabled = checkNotificationEnabled(context)
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    suspend fun startAdbWireless(
        context: Context
    ): AdbStateInfo = withContext(Dispatchers.IO) {
        if (tryActivate) return@withContext AdbStateInfo.Process("Trying to activate")
        setTryToActivate(true)
        GrimfoxSettings.setServerStoppedByUser(false)
        resetStatus()

        // An app can't switch Wi-Fi on, so the user does, in Wi-Fi settings; the attempt goes on
        // once it is connected, and only then can pairing be the fallback.
        if (!AdbEnvironment.isWifiConnected(context)) {
            ActivationLog.warn("Wi-Fi is off — turn it on in the panel, the activation continues once it is connected")
            requestEnableWifi(context)
            val connected = withTimeoutOrNull(WIFI_WAIT_MS) {
                while (!AdbEnvironment.isWifiConnected(context)) delay(500)
                true
            }
            if (connected != true) {
                ActivationLog.error("Wi-Fi wasn't connected within ${WIFI_WAIT_MS / 1000} s")
                return@withContext AdbStateInfo.Failed("WiFi is required")
            }
            ActivationLog.success("Wi-Fi is connected")
        }

        val resultChannel = kotlinx.coroutines.channels.Channel<AdbStateInfo>(1)
        val job = launch {
            AdbStarter.startAdbWireless(context) {
                resultChannel.trySend(it)
            }
        }

        val result = withTimeoutOrNull(15000) {
            resultChannel.receive()
        } ?: AdbStateInfo.Failed("Timeout waiting for connection").also {
            ActivationLog.error("Timed out after 15 s waiting for wireless debugging")
        }

        job.cancel()
        result
    }

    suspend fun startAdbTcp(
        context: Context
    ): AdbStateInfo = withContext(Dispatchers.IO) {
        if (tryActivate) return@withContext AdbStateInfo.Process("Trying to activate")
        setTryToActivate(true)
        GrimfoxSettings.setServerStoppedByUser(false)
        try {
            resetStatus()

            val tcpPort = AdbEnvironment.getAdbTcpPort()

            val resultChannel = kotlinx.coroutines.channels.Channel<AdbStateInfo>(1)
            AdbStarter.startAdbClient(context, tcpPort) {
                resultChannel.trySend(it)
            }
            withTimeoutOrNull(15000) { resultChannel.receive() }
                ?: AdbStateInfo.Failed("Timeout waiting for connection").also {
                    ActivationLog.error("Timed out after 15 s waiting for adbd on TCP")
                }
        } finally {
            setTryToActivate(false)
        }
    }

    suspend fun stopAdbTcp(
        context: Context, result: (AdbStateInfo) -> Unit = {}
    ) = withContext(Dispatchers.IO) {
        if (tryActivate) return@withContext result(AdbStateInfo.Process("Trying to activate"))
        setTryToActivate(true)
        try {
            // An explicit Stop always stops (TCP mode only decides what activation switches to),
            // and the outcome is always reported back.
            val tcpPort = AdbEnvironment.getAdbTcpPort()
            if (tcpPort > 0) {
                stopTcp(context, tcpPort, result)
            } else {
                result(AdbStateInfo.Failed(context.getString(R.string.adb_tcp_not_active)))
            }
        } finally {
            setTryToActivate(false)
        }
    }

    /** How long the user gets to turn Wi-Fi on and see it connect. */
    private val WIFI_WAIT_MS = 60_000L

    fun requestEnableWifi(context: Context) {
        // The Wi-Fi panel is a sheet over the app with the switch on it; below Android 10 only
        // the settings page exists.
        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_WIFI
        else Settings.ACTION_WIFI_SETTINGS
        val intent = Intent(action).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_NO_HISTORY or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
        }
        context.startActivity(intent)
    }


    @RequiresApi(Build.VERSION_CODES.R)
    fun startPairingService(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            if (!isNotificationEnabled) return@launch
            setLaunchDevSettings(true)

            val intent = AdbPairingService.startIntent(context)
            try {
                context.startForegroundService(intent)
            } catch (e: Throwable) {
                Log.e("GrimFox", "startForegroundService", e)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    && e is ForegroundServiceStartNotAllowedException
                ) {
                    val mode = context.getSystemService(AppOpsManager::class.java)
                        .noteOpNoThrow(
                            "android:start_foreground",
                            android.os.Process.myUid(),
                            context.packageName,
                            null,
                            null
                        )
                    if (mode == AppOpsManager.MODE_ERRORED) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                context,
                                "OP_START_FOREGROUND is denied. What are you doing?",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                    context.startService(intent)
                }
            }
        }
    }


    /**
     * Cek notifikasi aktif atau tidak
     */
    @RequiresApi(Build.VERSION_CODES.R)
    private fun checkNotificationEnabled(context: Context): Boolean {
        val nm = context.getSystemService(NotificationManager::class.java)
        val channel = nm.getNotificationChannel(AdbPairingService.NOTIFICATION_CHANNEL)
        return nm.areNotificationsEnabled() &&
                (channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE)
    }
}