package com.mindera.lodge

import kotlinx.coroutines.runBlocking
import kotlin.concurrent.thread

// The JVM doesn't wait for the worker's daemon threads on exit.
internal actual fun drainOnExit() {
    try {
        Runtime.getRuntime().addShutdownHook(
            thread(start = false, name = "lodge-drain") {
                runBlocking { awaitIdleBeforeExit() }
            },
        )
    } catch (_: IllegalStateException) {
        // Already shutting down.
    } catch (_: SecurityException) {
        // Hooks not allowed.
    }
}
