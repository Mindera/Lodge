@file:OptIn(ExperimentalForeignApi::class, ExperimentalNativeApi::class)

package com.mindera.lodge

import com.mindera.lodge.LOG.SEVERITY
import com.mindera.lodge.LOG.SEVERITY.VERBOSE
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.toKString
import platform.posix.fclose
import platform.posix.fgets
import platform.posix.fopen
import platform.posix.getenv
import platform.posix.remove
import platform.posix.system
import platform.posix.usleep
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.OsFamily
import kotlin.native.Platform
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Reruns this test binary as a child process, where [ExitDrainChild] logs and returns,
 * and checks that the atexit hook wrote every queued log before the child exited.
 */
class ExitDrainTest {

    @Test
    fun queuedLogsAreWrittenWhenTheProcessExits() {
        val binary = checkNotNull(testBinary()) { "Gradle didn't pass LODGE_TEST_BINARY" }
        val output = "$binary.exit-drain.log"
        touch(binary.childMarker())
        val status = try {
            run("\"$binary\" --ktest_filter=${ExitDrainChild::class.qualifiedName}.* > \"$output\" 2>&1")
        } finally {
            remove(binary.childMarker())
        }
        val lines = readLines(output)
        remove(output)
        assertEquals(0, status, "The child process failed:\n${lines.joinToString("\n")}")
        assertEquals(listOf("line 0", "line 1", "line 2"), lines.filter { it.startsWith("line ") })
    }

    // cmd.exe strips the outermost quotes of a command that has more than two, so Windows gets an extra pair.
    private fun run(command: String): Int =
        system(if (Platform.osFamily == OsFamily.WINDOWS) "\"$command\"" else command)

    private fun touch(path: String) {
        fclose(checkNotNull(fopen(path, "w")) { "Couldn't create $path" })
    }

    private fun readLines(path: String): List<String> {
        val file = checkNotNull(fopen(path, "r")) { "Couldn't open $path" }
        return try {
            buildList {
                memScoped {
                    val line = allocArray<ByteVar>(LINE_LENGTH)
                    while (fgets(line, LINE_LENGTH, file) != null) add(line.toKString().trimEnd())
                }
            }
        } finally {
            fclose(file)
        }
    }
}

/**
 * The child process's work, run by [ExitDrainTest]. Does nothing in a normal test run.
 */
class ExitDrainChild {

    @Test
    fun logAndReturn() {
        val marker = fopen(testBinary()?.childMarker() ?: return, "r") ?: return
        fclose(marker)
        LOG.add(slowAppender())
        repeat(3) { LOG.i("tag", "line $it") }
    }
}

// Set by Gradle, and inherited by the child.
private fun testBinary(): String? = getenv("LODGE_TEST_BINARY")?.toKString()

// Exists only while the parent runs the child, so the child test knows to log.
private fun String.childMarker() = "$this.exit-drain-child"

// Slow enough that logs are still queued when the child returns. Prints the message without the thread prefix.
private fun slowAppender() = object : Appender {
    override val loggerId = "slow"
    override val minLogLevel: SEVERITY = VERBOSE
    override fun log(severity: SEVERITY, tag: String, t: Throwable?, log: String) {
        usleep(50_000u)
        println(log.substringAfter(" | "))
    }
}

private const val LINE_LENGTH = 4096
