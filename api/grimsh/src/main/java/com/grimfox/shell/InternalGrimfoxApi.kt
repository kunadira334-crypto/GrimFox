package com.grimfox.shell

/**
 * Public only because GrimFox's own modules (manager, server) reach it across module bounds,
 * where Kotlin's `internal` can't. Not for apps: it changes with GrimFox, without notice.
 *
 * GrimFox's builds opt in for every module of theirs (`optIn` in the root build). An app that
 * uses one gets a compile error; it should use the public API instead (Grimsh, GrimBroker.start,
 * GrimShellService). Java callers aren't checked.
 */
@RequiresOptIn(
    message = "GrimFox's own API, not for apps: it changes without notice. " +
            "Use Grimsh, GrimBroker.start or GrimShellService instead.",
    level = RequiresOptIn.Level.ERROR
)
@Retention(AnnotationRetention.BINARY)
@Target(
    AnnotationTarget.CLASS,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.PROPERTY,
    AnnotationTarget.CONSTRUCTOR,
    AnnotationTarget.TYPEALIAS
)
annotation class InternalGrimfoxApi
