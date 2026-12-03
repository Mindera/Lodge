package com.mindera.lodge.appenders

import com.mindera.lodge.LOG.SEVERITY
import com.mindera.lodge.LOG.SEVERITY.DEBUG
import com.mindera.lodge.LOG.SEVERITY.ERROR
import com.mindera.lodge.LOG.SEVERITY.FATAL
import com.mindera.lodge.LOG.SEVERITY.INFO
import com.mindera.lodge.LOG.SEVERITY.VERBOSE
import com.mindera.lodge.LOG.SEVERITY.WARN
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ConsoleAppenderTest {

    private val written = mutableListOf<Pair<ConsoleLevel, String>>()
    private val appender = ConsoleAppender("test", VERBOSE) { level, message -> written += level to message }

    @Test
    fun constructors() {
        assertEquals("ConsoleAppender" to VERBOSE, ConsoleAppender().let { it.loggerId to it.minLogLevel })
        assertEquals("custom" to VERBOSE, ConsoleAppender("custom").let { it.loggerId to it.minLogLevel })
        assertEquals("ConsoleAppender" to WARN, ConsoleAppender(WARN).let { it.loggerId to it.minLogLevel })
        assertEquals("custom" to WARN, ConsoleAppender("custom", WARN).let { it.loggerId to it.minLogLevel })
    }

    @Test
    fun mapsEachSeverityToItsConsoleMethod() {
        val expected = mapOf(
            VERBOSE to ConsoleLevel.DEBUG,
            DEBUG to ConsoleLevel.DEBUG,
            INFO to ConsoleLevel.INFO,
            WARN to ConsoleLevel.WARN,
            ERROR to ConsoleLevel.ERROR,
            FATAL to ConsoleLevel.ERROR,
        )
        SEVERITY.entries.forEach { appender.log(it, "Tag", null, "message") }
        assertEquals(SEVERITY.entries.map { expected.getValue(it) }, written.map { it.first })
    }

    @Test
    fun formatsTagAndMessage() {
        appender.log(WARN, "Tag", null, "message")
        assertEquals("W | Tag: message", written.single().second)
    }

    @Test
    fun appendsTheStackTraceToTheSameEntry() {
        appender.log(ERROR, "Tag", IllegalStateException("boom"), "message")
        val message = written.single().second
        assertTrue(message.startsWith("E | Tag: message\n"), message)
        assertTrue("boom" in message, message)
    }

    @Test
    fun writesToTheRealConsole() {
        SEVERITY.entries.forEach { ConsoleAppender().log(it, "ConsoleAppenderTest", null, "smoke test") }
    }
}
