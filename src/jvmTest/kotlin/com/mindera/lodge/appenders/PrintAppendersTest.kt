package com.mindera.lodge.appenders

import com.mindera.lodge.LOG.SEVERITY.ERROR
import com.mindera.lodge.LOG.SEVERITY.INFO
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PrintAppendersTest {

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
        val t = IllegalStateException("boom")

        val output = captureStdout { PrintAppender().log(ERROR, "tag", t, "message") }

        assertEquals("ERROR: tag message", output.first())
        assertEquals("ERROR: tag java.lang.IllegalStateException: boom", output[1])
        assertTrue(output.drop(2).any { it.contains("PrintAppendersTest") }, "stack frames are printed")
    }

    @Test
    fun colorPrintAppenderWrapsTheLogInTheSeverityColor() {
        val lines = captureStdout { ColorPrintAppender().log(INFO, "tag", null, "message") }

        assertEquals(listOf("🟢\u001B[32m | I | tag: message\u001B[0m"), lines)
    }

    @Test
    fun colorPrintAppenderWritesTheStackTraceWithTheSamePrefix() {
        val t = IllegalStateException("boom")

        val output = captureStdout { ColorPrintAppender().log(ERROR, "tag", t, "message") }.joinToString("\n")

        assertTrue(output.startsWith("🔴\u001B[31m | E | tag: message\u001B[0m\n🔴\u001B[31m | E | tag: java.lang.IllegalStateException: boom"))
        assertTrue(output.endsWith("\u001B[0m"))
    }
}
