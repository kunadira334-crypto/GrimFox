package com.grimfox.manager

import android.os.Binder
import com.grimfox.manager.adb.OtgTargetMonitor
import android.os.Build
import android.os.Bundle
import android.os.Process
import com.grimfox.api.core.GrimfoxSettings
import androidx.core.os.bundleOf
import com.grimfox.api.Grimfox
import com.grimfox.ktx.workerHandler
import com.grimfox.provider.GrimfoxProvider
import com.grimfox.server.util.Logger
import com.grimfox.shared.ShizukuApiConstant.USER_SERVICE_ARG_PGID
import com.grimfox.shared.ShizukuApiConstant.USER_SERVICE_ARG_TOKEN
import moe.shizuku.api.BinderContainer
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

class GrimfoxManagerProvider : GrimfoxProvider() {

    companion object {
        private const val EXTRA_BINDER = "moe.shizuku.privileged.api.intent.extra.BINDER"
        private const val METHOD_SEND_USER_SERVICE = "sendUserService"

        /**
         * Asked over `adb shell content call` by a phone doing OTG activation on this one, so
         * TCP/IP follows *this* phone's TCP mode setting. Keys are parsed by OtgActivator.
         */
        const val METHOD_GET_TCP_CONFIG = "getTcpConfig"
        const val KEY_TCP_MODE = "tcp_mode"
        const val KEY_TCP_PORT = "tcp_port"

        private val LOGGER = Logger("GrimFoxProvider")
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        if (method == METHOD_GET_TCP_CONFIG) return tcpConfig()
        if (extras == null) return null

        return if (method == METHOD_SEND_USER_SERVICE) {
            LOGGER.d("sendUserService")
            try {
                extras.classLoader = BinderContainer::class.java.classLoader

                val token = extras.getString(USER_SERVICE_ARG_TOKEN) ?: return null
                val pgid = extras.getInt(USER_SERVICE_ARG_PGID)
                val binder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    extras.getParcelable(EXTRA_BINDER,  BinderContainer::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    extras.getParcelable(EXTRA_BINDER)
                }?.binder ?: return null
//                val binder = extras.getParcelableCompat(EXTRA_BINDER, BinderContainer::class.java)?.binder ?: return null

                val countDownLatch = CountDownLatch(1)
                var reply: Bundle? = Bundle()

                val listener = object : Grimfox.OnBinderReceivedListener {

                    override fun onBinderReceived() {
                        try {
                            Grimfox.attachUserService(binder, bundleOf(
                                USER_SERVICE_ARG_TOKEN to token,
                                USER_SERVICE_ARG_PGID to pgid
                            )
                            )
                            reply!!.putParcelable(EXTRA_BINDER,
                                BinderContainer(checkNotNull(Grimfox.getShizukuService()) { "No Shizuku service" }.asBinder())
                            )
                        } catch (e: Throwable) {
                            LOGGER.e(e, "attachUserService $token")
                            reply = null
                        }

                        Grimfox.removeBinderReceivedListener(this)

                        countDownLatch.countDown()
                    }
                }

                Grimfox.addBinderReceivedListenerSticky(listener, workerHandler)

                return try {
                    countDownLatch.await(5, TimeUnit.SECONDS)
                    reply
                } catch (e: TimeoutException) {
                    LOGGER.e(e, "Binder not received in 5s")
                    null
                }
            } catch (e: Throwable) {
                LOGGER.e(e, "sendUserService")
                null
            }
        } else {
            super.call(method, arg, extras)
        }
    }

    /** Only adb's shell (or root) gets an answer; nothing secret, but no reason to widen it. */
    private fun tcpConfig(): Bundle? {
        val uid = Binder.getCallingUid()
        if (uid != Process.SHELL_UID && uid != Process.ROOT_UID) {
            OtgTargetMonitor.note("TCP mode was asked by uid $uid — refused (only adb shell may ask)")
            return null
        }
        OtgTargetMonitor.note(
            "The other phone read this phone's TCP mode: " +
                    "${if (GrimfoxSettings.getTcpMode()) "on" else "off"}, port ${GrimfoxSettings.getTcpPort()}"
        )
        return bundleOf(
            KEY_TCP_MODE to GrimfoxSettings.getTcpMode(),
            KEY_TCP_PORT to GrimfoxSettings.getTcpPort()
        )
    }
}