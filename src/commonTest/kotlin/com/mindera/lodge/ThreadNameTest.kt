package com.mindera.lodge

import kotlin.test.Test
import kotlin.test.assertTrue

class ThreadNameTest {

    @Test
    fun namesTheCurrentThread() {
        assertTrue(threadName.isNotBlank(), "threadName is blank")
    }
}
