package com.mindera.lodge

import kotlinx.cinterop.ExperimentalForeignApi
import platform.posix.pthread_self

// The pthread id stands in for a thread name.
@OptIn(ExperimentalForeignApi::class)
internal actual val threadName: String
    get() = pthread_self().toString()
