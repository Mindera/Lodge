package com.mindera.lodge

import kotlinx.cinterop.ExperimentalForeignApi
import platform.posix.gettid

// Threads here have no portable name, so the kernel thread id stands in for one.
@OptIn(ExperimentalForeignApi::class)
internal actual val threadName: String
    get() = gettid().toString()
