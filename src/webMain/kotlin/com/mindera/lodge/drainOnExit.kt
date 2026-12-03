package com.mindera.lodge

// Node.js runs queued work before it exits, and browsers don't exit.
internal actual fun drainOnExit() = Unit
