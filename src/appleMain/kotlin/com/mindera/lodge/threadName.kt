package com.mindera.lodge

import platform.Foundation.NSThread

internal actual val threadName: String
    get() = with(NSThread.currentThread) {
        // hashCode() rather than hash: NSUInteger is 32-bit on watchOS arm32 and arm64_32, so it can't be shared.
        if (isMainThread) "main" else name.orEmpty().ifEmpty { hashCode().toString() }
    }
