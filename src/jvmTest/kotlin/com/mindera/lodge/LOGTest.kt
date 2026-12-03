package com.mindera.lodge

import com.mindera.lodge.LOG.SEVERITY
import com.mindera.lodge.LOG.SEVERITY.DEBUG
import com.mindera.lodge.LOG.SEVERITY.ERROR
import com.mindera.lodge.LOG.SEVERITY.FATAL
import com.mindera.lodge.LOG.SEVERITY.INFO
import com.mindera.lodge.LOG.SEVERITY.VERBOSE
import com.mindera.lodge.LOG.SEVERITY.WARN
import kotlinx.coroutines.runBlocking
import java.util.Collections
import kotlin.concurrent.thread
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LOGTest {

    private data class Entry(val severity: SEVERITY, val tag: String, val t: Throwable?, val message: String)

    private class RecordingAppender(
        override val loggerId: String,
        override val minLogLevel: SEVERITY = VERBOSE,
    ) : Appender {
        val entries: MutableList<Entry> = Collections.synchronizedList(mutableListOf())

        /** The `[T#thread]` prefix LOG adds to each log, kept apart from the message. */
        val prefixes: MutableList<String> = Collections.synchronizedList(mutableListOf())

        val messages: List<String> get() = entries.map { it.message }

        override fun log(severity: SEVERITY, tag: String, t: Throwable?, log: String) {
            prefixes += log.substringBefore(" | ")
            entries += Entry(severity, tag, t, log.substringAfter(" | "))
        }
    }

    /** LOG is a process-wide singleton, so every test removes the appenders it registered. */
    private val registered = mutableSetOf<String>()

    private fun register(vararg appenders: Appender) {
        registered += appenders.map { it.loggerId }
        appenders.forEach { LOG.add(it) }
    }

    @AfterTest
    fun tearDown() = runBlocking {
        LOG.remove(registered)
        LOG.awaitIdle()
    }

    @Test
    fun awaitIdleWaitsForQueuedLogs() = runBlocking {
        val appender = RecordingAppender("idle")
        register(appender)

        LOG.i("tag", "message")
        LOG.awaitIdle()

        assertEquals(listOf("message"), appender.messages)
    }

    @Test
    fun everyLoggingMethodUsesItsSeverityTagThrowableAndMessage() = runBlocking {
        val appender = RecordingAppender("all")
        register(appender)
        val t = IllegalStateException("cause")
        val calls: List<Pair<Entry, () -> Unit>> = listOf(
            Entry(VERBOSE, "v", null, "text") to { LOG.v("v", "text") },
            Entry(VERBOSE, "v", null, "lazy") to { LOG.v("v") { "lazy" } },
            Entry(VERBOSE, "v", t, "text") to { LOG.v("v", t, "text") },
            Entry(VERBOSE, "v", t, "lazy") to { LOG.v("v", t) { "lazy" } },
            Entry(DEBUG, "d", null, "text") to { LOG.d("d", "text") },
            Entry(DEBUG, "d", null, "lazy") to { LOG.d("d") { "lazy" } },
            Entry(DEBUG, "d", t, "text") to { LOG.d("d", t, "text") },
            Entry(DEBUG, "d", t, "lazy") to { LOG.d("d", t) { "lazy" } },
            Entry(INFO, "i", null, "text") to { LOG.i("i", "text") },
            Entry(INFO, "i", null, "lazy") to { LOG.i("i") { "lazy" } },
            Entry(INFO, "i", t, "text") to { LOG.i("i", t, "text") },
            Entry(INFO, "i", t, "lazy") to { LOG.i("i", t) { "lazy" } },
            Entry(WARN, "w", null, "text") to { LOG.w("w", "text") },
            Entry(WARN, "w", null, "lazy") to { LOG.w("w") { "lazy" } },
            Entry(WARN, "w", t, "text") to { LOG.w("w", t, "text") },
            Entry(WARN, "w", t, "lazy") to { LOG.w("w", t) { "lazy" } },
            Entry(ERROR, "e", null, "text") to { LOG.e("e", "text") },
            Entry(ERROR, "e", null, "lazy") to { LOG.e("e") { "lazy" } },
            Entry(ERROR, "e", t, "text") to { LOG.e("e", t, "text") },
            Entry(ERROR, "e", t, "lazy") to { LOG.e("e", t) { "lazy" } },
            Entry(FATAL, "wtf", null, "text") to { LOG.wtf("wtf", "text") },
            Entry(FATAL, "wtf", null, "lazy") to { LOG.wtf("wtf") { "lazy" } },
            Entry(FATAL, "wtf", t, "text") to { LOG.wtf("wtf", t, "text") },
            Entry(FATAL, "wtf", t, "lazy") to { LOG.wtf("wtf", t) { "lazy" } },
        )

        calls.forEach { (_, call) -> call() }
        LOG.awaitIdle()

        assertEquals(calls.map { (expected, _) -> expected }, appender.entries)
    }

    @Test
    fun appenderOnlyReceivesLogsAtOrAboveItsMinimumLevel() = runBlocking {
        val appender = RecordingAppender("warnings", WARN)
        register(appender)

        LOG.v("tag", "verbose")
        LOG.d("tag", "debug")
        LOG.i("tag", "info")
        LOG.w("tag", "warn")
        LOG.e("tag", "error")
        LOG.wtf("tag", "fatal")
        LOG.awaitIdle()

        assertEquals(listOf(WARN, ERROR, FATAL), appender.entries.map { it.severity })
    }

    @Test
    fun lazyMessageIsNotBuiltWhenNoAppenderAcceptsIt() = runBlocking {
        register(RecordingAppender("errors", ERROR))
        var built = false

        LOG.v("tag") {
            built = true
            "message"
        }
        LOG.awaitIdle()

        assertFalse(built)
    }

    @Test
    fun lazyMessageIsBuiltOnceForAllAppenders() = runBlocking {
        val first = RecordingAppender("first")
        val second = RecordingAppender("second")
        register(first, second)
        var builds = 0

        LOG.i("tag") {
            builds++
            "message"
        }
        LOG.awaitIdle()

        assertEquals(1, builds)
        assertEquals(listOf("message"), first.messages)
        assertEquals(listOf("message"), second.messages)
    }

    @Test
    fun logsAreDeliveredInTheOrderTheyWereQueued() = runBlocking {
        val appender = RecordingAppender("order")
        register(appender)

        repeat(100) { LOG.i("tag", "$it") }
        LOG.awaitIdle()

        assertEquals((0 until 100).map { "$it" }, appender.messages)
    }

    @Test
    fun logIsPrefixedWithTheCallingThreadName() = runBlocking {
        val appender = RecordingAppender("thread")
        register(appender)

        thread(name = "caller-thread") { LOG.i("tag", "message") }.join()
        LOG.awaitIdle()

        assertEquals(listOf("[T#caller-thread]"), appender.prefixes)
    }

    @Test
    fun failingAppenderDoesNotBlockTheNextOne() = runBlocking {
        val failing = object : Appender {
            override val loggerId = "failing"
            override val minLogLevel = VERBOSE
            override fun log(severity: SEVERITY, tag: String, t: Throwable?, log: String) = error("boom")
        }
        val next = RecordingAppender("next")
        register(failing, next)

        LOG.i("tag", "message")
        LOG.awaitIdle()

        assertEquals(listOf("message"), next.messages)
    }

    @Test
    fun throwingMessageDoesNotStopLaterLogs() = runBlocking {
        val appender = RecordingAppender("throwing")
        register(appender)

        LOG.i("tag") { error("boom") }
        LOG.i("tag", "after")
        LOG.awaitIdle()

        assertEquals(listOf("after"), appender.messages)
    }

    @Test
    fun appenderWithDuplicateIdIsDiscardedWithAWarning() = runBlocking {
        val original = RecordingAppender("duplicate")
        val duplicate = RecordingAppender("duplicate")
        register(original, duplicate)

        LOG.i("tag", "message")
        LOG.awaitIdle()

        val (warnings, logs) = original.entries.partition { it.tag == "LOG" }
        val warning = warnings.single()
        assertEquals(WARN, warning.severity)
        assertTrue("'duplicate'" in warning.message, warning.message)
        assertEquals(listOf("message"), logs.map { it.message })
        assertEquals(emptyList(), duplicate.messages)
    }

    @Test
    fun addingAListRegistersEveryAppender() = runBlocking {
        val first = RecordingAppender("list-first")
        val second = RecordingAppender("list-second")
        registered += setOf(first.loggerId, second.loggerId)

        LOG.add(listOf(first, second))
        LOG.i("tag", "message")
        LOG.awaitIdle()

        assertEquals(listOf("message"), first.messages)
        assertEquals(listOf("message"), second.messages)
    }

    @Test
    fun removeByIdStopsOnlyThatAppender() = runBlocking {
        val removed = RecordingAppender("removed")
        val kept = RecordingAppender("kept")
        register(removed, kept)

        LOG.remove("removed")
        LOG.i("tag", "message")
        LOG.awaitIdle()

        assertEquals(emptyList(), removed.messages)
        assertEquals(listOf("message"), kept.messages)
    }

    @Test
    fun removeByIdsStopsEveryMatchingAppender() = runBlocking {
        val first = RecordingAppender("ids-first")
        val second = RecordingAppender("ids-second")
        val kept = RecordingAppender("ids-kept")
        register(first, second, kept)

        LOG.remove(setOf("ids-first", "ids-second"))
        LOG.i("tag", "message")
        LOG.awaitIdle()

        assertEquals(emptyList(), first.messages)
        assertEquals(emptyList(), second.messages)
        assertEquals(listOf("message"), kept.messages)
    }

    @Test
    fun removedIdCanBeRegisteredAgain() = runBlocking {
        val first = RecordingAppender("reused")
        val second = RecordingAppender("reused")
        register(first)
        LOG.remove("reused")
        register(second)

        LOG.i("tag", "message")
        LOG.awaitIdle()

        assertEquals(emptyList(), first.messages)
        assertEquals(listOf("message"), second.messages)
    }

    @Test
    fun logQueuedBeforeRemoveIsStillDelivered() = runBlocking {
        val appender = RecordingAppender("removed-later")
        register(appender)

        LOG.i("tag", "message")
        LOG.remove("removed-later")
        LOG.awaitIdle()

        assertEquals(listOf("message"), appender.messages)
    }

    @Test
    fun awaitIdleWaitsForTheDuplicateAppenderWarning() = runBlocking {
        val warnings = Collections.synchronizedList(mutableListOf<String>())
        register(object : Appender {
            override val loggerId = "warned"
            override val minLogLevel = VERBOSE
            override fun log(severity: SEVERITY, tag: String, t: Throwable?, log: String) {
                // Both are slow: the first keeps the queue busy, so anything add() leaves for the queue runs
                // after awaitIdle() is queued, and the second stops a warning awaitIdle() didn't wait for from still
                // arriving before the assertion.
                if (tag == "slow" || tag == "LOG") Thread.sleep(100)
                if (tag == "LOG") warnings += log
            }
        })
        LOG.i("slow", "message")
        register(RecordingAppender("warned"))

        LOG.awaitIdle()

        assertTrue(warnings.single().contains("'warned'"), "$warnings")
    }
}
