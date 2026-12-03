package com.mindera.lodge.appenders

import com.mindera.lodge.Appender
import com.mindera.lodge.LOG.SEVERITY
import com.mindera.lodge.LOG.SEVERITY.VERBOSE
import com.mindera.lodge.LOG.SEVERITY.WARN
import kotlin.test.Test
import kotlin.test.assertEquals

class AppenderDefaultsTest {

    private fun Appender.assert(id: String, level: SEVERITY) {
        assertEquals(id, loggerId)
        assertEquals(level, minLogLevel)
    }

    @Test
    fun printAppenderConstructors() {
        PrintAppender().assert("PrintAppender", VERBOSE)
        PrintAppender("custom").assert("custom", VERBOSE)
        PrintAppender(WARN).assert("PrintAppender", WARN)
        PrintAppender("custom", WARN).assert("custom", WARN)
    }

    @Test
    fun colorPrintAppenderConstructors() {
        ColorPrintAppender().assert("ColorPrintAppender", VERBOSE)
        ColorPrintAppender("custom").assert("custom", VERBOSE)
        ColorPrintAppender(WARN).assert("ColorPrintAppender", WARN)
        ColorPrintAppender("custom", WARN).assert("custom", WARN)
    }
}
