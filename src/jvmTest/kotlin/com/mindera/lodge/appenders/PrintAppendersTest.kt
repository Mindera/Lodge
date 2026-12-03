package com.mindera.lodge.appenders

import com.mindera.lodge.LOG.SEVERITY.ERROR
import com.mindera.lodge.LOG.SEVERITY.INFO
import com.mindera.lodge.extensions.emoji
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PrintAppendersTest {

    private val ansiReset = "\u001B[0m"

    private fun captureStdout(block: () -> Unit): List<String> {
        val original = System.out
        val buffer = ByteArrayOutputStream()
        System.setOut(PrintStream(buffer, true, "UTF-8"))
        try {
            block()
        } finally {
            System.setOut(original)
        }
        return buffer.toString("UTF-8").lines().dropLastWhile { it.isEmpty() }
    }

    @Test
    fun printAppenderWritesSeverityTagAndLog() {
        val lines = captureStdout { PrintAppender().log(INFO, "tag", null, "message") }

        assertEquals(listOf("INFO: tag message"), lines)
    }

    @Test
    fun printAppenderWritesTheStackTraceAfterTheLog() {
        val lines = captureStdout { PrintAppender().log(ERROR, "tag", IllegalStateException("boom"), "message") }

        assertEquals(
            listOf("ERROR: tag message", "ERROR: tag java.lang.IllegalStateException: boom"),
            lines.take(2),
        )
        assertTrue(lines.drop(2).any { "PrintAppendersTest" in it }, "stack frames are printed")
    }

    @Test
    fun colorPrintAppenderWritesEmojiInitialTagAndLog() {
        val line = captureStdout { ColorPrintAppender().log(INFO, "tag", null, "message") }.single()

        assertTrue(line.startsWith(INFO.emoji), line)
        assertTrue(line.endsWith(" | I | tag: message$ansiReset"), line)
    }

    @Test
    fun colorPrintAppenderWritesTheStackTraceWithTheSamePrefix() {
        val lines = captureStdout { ColorPrintAppender().log(ERROR, "tag", IllegalStateException("boom"), "message") }

        val prefix = lines.first().removeSuffix("message$ansiReset")
        assertTrue(prefix.endsWith(" | E | tag: "), prefix)
        assertEquals("${prefix}java.lang.IllegalStateException: boom", lines[1])
        assertTrue(lines.last().endsWith(ansiReset), lines.last())
    }
}
