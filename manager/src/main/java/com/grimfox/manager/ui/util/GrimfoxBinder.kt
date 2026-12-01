package com.grimfox.manager.ui.util

import com.grimfox.api.Grimfox
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Suspends until the Grimfox binder is received, or [timeoutMillis] passes. On a cold start
 * (e.g. launched from a home-screen shortcut) the binder arrives shortly after the process starts,
 * so callers must not treat "no binder yet" as "server not running" without waiting.
 */
suspend fun awaitGrimfoxBinder(timeoutMillis: Long = 5000): Boolean {
    if (Grimfox.pingBinder()) return true
    return withTimeoutOrNull(timeoutMillis) {
        suspendCancellableCoroutine { continuation ->
            val listener = object : Grimfox.OnBinderReceivedListener {
                override fun onBinderReceived() {
                    Grimfox.removeBinderReceivedListener(this)
                    if (continuation.isActive) continuation.resume(true)
                }
            }
            continuation.invokeOnCancellation { Grimfox.removeBinderReceivedListener(listener) }
            Grimfox.addBinderReceivedListenerSticky(listener)
        }
    } ?: false
}
