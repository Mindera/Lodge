package com.mindera.lodge.appenders

import com.mindera.lodge.Appender
import com.mindera.lodge.LOG.SEVERITY
import com.mindera.lodge.LOG.SEVERITY.VERBOSE
import com.mindera.lodge.LOG.SEVERITY.WARN
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Shared with the platform appender tests.
 */
internal fun assertIdAndLevel(id: String, level: SEVERITY, appender: Appender) {
    assertEquals(id, appender.loggerId)
    assertEquals(level, appender.minLogLevel)
}

class AppenderDefaultsTest {

    @Test
    fun printAppenderConstructors() {
        assertIdAndLevel("PrintAppender", VERBOSE, PrintAppender())
        assertIdAndLevel("custom", VERBOSE, PrintAppender("custom"))
        assertIdAndLevel("PrintAppender", WARN, PrintAppender(WARN))
        assertIdAndLevel("custom", WARN, PrintAppender("custom", WARN))
    }

    @Test
    fun colorPrintAppenderConstructors() {
        assertIdAndLevel("ColorPrintAppender", VERBOSE, ColorPrintAppender())
        assertIdAndLevel("custom", VERBOSE, ColorPrintAppender("custom"))
        assertIdAndLevel("ColorPrintAppender", WARN, ColorPrintAppender(WARN))
        assertIdAndLevel("custom", WARN, ColorPrintAppender("custom", WARN))
    }
}
