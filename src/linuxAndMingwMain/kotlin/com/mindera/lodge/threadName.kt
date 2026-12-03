package com.mindera.lodge

import kotlinx.cinterop.ExperimentalForeignApi
import platform.posix.pthread_self

// Threads here have no portable name, so the pthread id stands in for one.
@OptIn(ExperimentalForeignApi::class)
internal actual val threadName: String
    get() = pthread_self().toString()
