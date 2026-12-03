package com.mindera.lodge

import com.mindera.lodge.LOG.SEVERITY
import com.mindera.lodge.LOG.SEVERITY.VERBOSE
import java.io.File
import java.lang.ProcessBuilder.Redirect.INHERIT
import java.util.concurrent.TimeUnit.SECONDS
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals

class ExitDrainTest {

    // Runs [main] in a separate JVM and returns its stdout.
    private fun runMain(main: Class<*>): List<String> {
        val java = File(System.getProperty("java.home"), "bin/java").path
        val process = ProcessBuilder(java, "-cp", System.getProperty("java.class.path"), main.name)
            .redirectError(INHERIT)
            .start()
        if (!process.waitFor(30, SECONDS)) {
            process.destroyForcibly()
            error("The child process did not exit")
        }
        return process.inputStream.bufferedReader().readLines()
    }

    @Test
    fun queuedLogsAreWrittenWhenTheProcessExits() {
        assertEquals(listOf("line 0", "line 1", "line 2"), runMain(ExitingMain::class.java))
    }

    @Test
    fun logWorksWhenFirstUsedDuringShutdown() {
        assertEquals(listOf("ok"), runMain(FirstUseOnShutdownMain::class.java))
    }
}

// Slow enough that logs are still queued at exit. Prints the message without the thread prefix.
private fun slowAppender() = object : Appender {
    override val loggerId = "slow"
    override val minLogLevel: SEVERITY = VERBOSE
    override fun log(severity: SEVERITY, tag: String, t: Throwable?, log: String) {
        Thread.sleep(50)
        println(log.substringAfter(" | "))
    }
}

object ExitingMain {
    @JvmStatic
    fun main(args: Array<String>) {
        LOG.add(slowAppender())
        repeat(3) { LOG.i("tag", "line $it") }
    }
}

// Touches LOG for the first time during shutdown.
object FirstUseOnShutdownMain {
    @JvmStatic
    fun main(args: Array<String>) {
        Runtime.getRuntime().addShutdownHook(
            thread(start = false) {
                LOG.remove("none")
                println("ok")
            },
        )
    }
}
