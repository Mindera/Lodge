package com.mindera.lodge

import kotlinx.cinterop.ExperimentalForeignApi
import platform.posix.gettid

// The kernel thread id, which logcat also shows, stands in for a thread name.
@OptIn(ExperimentalForeignApi::class)
internal actual val threadName: String
    get() = gettid().toString()
