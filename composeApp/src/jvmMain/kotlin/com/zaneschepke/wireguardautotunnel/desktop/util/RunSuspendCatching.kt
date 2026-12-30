package com.zaneschepke.wireguardautotunnel.desktop.util

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** runCatching that lets the caller's cancellation through instead of turning it into a failure. */
suspend inline fun <R> runSuspendCatching(block: () -> R): Result<R> =
    try {
        Result.success(block())
    } catch (t: Throwable) {
        currentCoroutineContext().ensureActive()
        Result.failure(t)
    }
