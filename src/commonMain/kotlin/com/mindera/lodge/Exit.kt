package com.mindera.lodge

import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

// Caps the wait so a stuck appender can't hold up exit.
private val EXIT_DRAIN_TIMEOUT = 2.seconds

// Waits for queued logs when the process exits.
internal expect fun drainOnExit()

internal suspend fun awaitIdleBeforeExit() {
    withTimeoutOrNull(EXIT_DRAIN_TIMEOUT) { LOG.awaitIdle() }
}
