package com.mindera.lodge

import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/**
 * How long the exit hook waits for queued logs, so a stuck appender can't hang the process on exit.
 */
private val EXIT_DRAIN_TIMEOUT = 2.seconds

/**
 * Registers a hook that runs [awaitIdleBeforeExit] when the process exits.
 * Called once, when [LOG] is initialised. No-op on JS and Wasm.
 */
internal expect fun drainOnExit()

/**
 * Waits, up to [EXIT_DRAIN_TIMEOUT], for [LOG] to finish its queued work.
 */
internal suspend fun awaitIdleBeforeExit() {
    withTimeoutOrNull(EXIT_DRAIN_TIMEOUT) { LOG.awaitIdle() }
}
