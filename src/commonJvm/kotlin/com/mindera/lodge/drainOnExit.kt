package com.mindera.lodge

import kotlinx.coroutines.runBlocking
import kotlin.concurrent.thread

// The worker runs on daemon threads, which the JVM doesn't wait for, so a shutdown hook waits instead.
// Android rarely runs shutdown hooks, as the system kills app processes, but the hook is harmless there.
internal actual fun drainOnExit() {
    try {
        Runtime.getRuntime().addShutdownHook(
            thread(start = false, name = "lodge-drain") {
                runBlocking { awaitIdleBeforeExit() }
            },
        )
    } catch (_: IllegalStateException) {
        // LOG was first used while the JVM is already shutting down, when hooks can no longer be added.
    } catch (_: SecurityException) {
        // A security manager forbids shutdown hooks. Logging still works; queued logs may be lost on exit.
    }
}
