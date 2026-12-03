package com.mindera.lodge

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.staticCFunction
import kotlinx.coroutines.runBlocking
import platform.posix.atexit

// exit() doesn't wait for the worker thread, so an atexit handler waits instead.
@OptIn(ExperimentalForeignApi::class)
internal actual fun drainOnExit() {
    atexit(
        staticCFunction<Unit> {
            runBlocking { awaitIdleBeforeExit() }
        },
    )
}
