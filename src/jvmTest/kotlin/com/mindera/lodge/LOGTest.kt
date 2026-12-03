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
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit.SECONDS
import kotlin.concurrent.thread
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class LOGTest {

    private data class Entry(val severity: SEVERITY, val tag: String, val t: Throwable?, val log: String)

    private class TestAppender(
        override val loggerId: String,
        override val minLogLevel: SEVERITY,
        private val onLog: () -> Unit,
    ) : Appender {
        override fun log(severity: SEVERITY, tag: String, t: Throwable?, log: String) = onLog()
    }

    private class RecordingAppender(
        override val loggerId: String,
        override val minLogLevel: SEVERITY = VERBOSE,
    ) : Appender {
        val entries: MutableList<Entry> = Collections.synchronizedList(mutableListOf())

        /** Messages without the `[T#thread] | ` prefix that LOG adds. */
        val messages: List<String> get() = entries.map { it.log.substringAfter(" | ") }

        override fun log(severity: SEVERITY, tag: String, t: Throwable?, log: String) {
            entries += Entry(severity, tag, t, log)
        }
    }

    /** LOG is a process-wide singleton, so every test removes the appenders it registered. */
    private val registered = mutableSetOf<String>()

    private fun register(vararg appenders: Appender) {
        appenders.forEach { registered += it.loggerId }
        LOG.add(appenders.toList())
    }

    @AfterTest
    fun tearDown() = runBlocking {
        LOG.remove(registered)
        LOG.flush()
    }

    @Test
    fun failingAppenderDoesNotBlockTheNextOne() {
        val received = CountDownLatch(1)
        register(TestAppender("failing", VERBOSE) { error("boom") })
        register(TestAppender("next", VERBOSE) { received.countDown() })

        LOG.i("tag", "message")

        assertTrue(received.await(5, SECONDS))
    }

    @Test
    fun lazyMessageIsNotBuiltWhenNoAppenderAcceptsIt() {
        val received = CountDownLatch(1)
        var built = false
        register(TestAppender("errors", ERROR) { received.countDown() })

        LOG.v("tag") {
            built = true
            "message"
        }
        LOG.e("tag", "done")

        assertTrue(received.await(5, SECONDS))
        assertFalse(built)
    }

    @Test
    fun flushWaitsForQueuedLogs() = runBlocking {
        var logged = false
        register(TestAppender("flush", VERBOSE) { logged = true })

        LOG.i("tag", "message")
        LOG.flush()

        assertTrue(logged)
    }

    @Test
    fun everyLoggingMethodUsesItsSeverityTagThrowableAndMessage() = runBlocking {
        val appender = RecordingAppender("all")
        register(appender)
        val t = IllegalStateException("cause")
        val calls: List<Pair<SEVERITY, (String) -> Unit>> = listOf(
            VERBOSE to { m -> LOG.v("tag", m) },
            VERBOSE to { m -> LOG.v("tag") { m } },
            VERBOSE to { m -> LOG.v("tag", t, m) },
            VERBOSE to { m -> LOG.v("tag", t) { m } },
            DEBUG to { m -> LOG.d("tag", m) },
            DEBUG to { m -> LOG.d("tag") { m } },
            DEBUG to { m -> LOG.d("tag", t, m) },
            DEBUG to { m -> LOG.d("tag", t) { m } },
            INFO to { m -> LOG.i("tag", m) },
            INFO to { m -> LOG.i("tag") { m } },
            INFO to { m -> LOG.i("tag", t, m) },
            INFO to { m -> LOG.i("tag", t) { m } },
            WARN to { m -> LOG.w("tag", m) },
            WARN to { m -> LOG.w("tag") { m } },
            WARN to { m -> LOG.w("tag", t, m) },
            WARN to { m -> LOG.w("tag", t) { m } },
            ERROR to { m -> LOG.e("tag", m) },
            ERROR to { m -> LOG.e("tag") { m } },
            ERROR to { m -> LOG.e("tag", t, m) },
            ERROR to { m -> LOG.e("tag", t) { m } },
            FATAL to { m -> LOG.wtf("tag", m) },
            FATAL to { m -> LOG.wtf("tag") { m } },
            FATAL to { m -> LOG.wtf("tag", t, m) },
            FATAL to { m -> LOG.wtf("tag", t) { m } },
        )

        calls.forEachIndexed { index, (_, call) -> call("message $index") }
        LOG.flush()

        assertEquals(calls.size, appender.entries.size)
        calls.forEachIndexed { index, (severity, _) ->
            val entry = appender.entries[index]
            assertEquals(severity, entry.severity, "call $index")
            assertEquals("tag", entry.tag, "call $index")
            assertEquals("message $index", appender.messages[index], "call $index")
            // Overloads alternate: without throwable (0, 1), with throwable (2, 3).
            if (index % 4 >= 2) assertSame(t, entry.t, "call $index") else assertEquals(null, entry.t, "call $index")
        }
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
        LOG.flush()

        assertEquals(listOf(WARN, ERROR, FATAL), appender.entries.map { it.severity })
    }

    @Test
    fun logsAreDeliveredInTheOrderTheyWereQueued() = runBlocking {
        val appender = RecordingAppender("order")
        register(appender)

        repeat(500) { LOG.i("tag", "$it") }
        LOG.flush()

        assertEquals((0 until 500).map { "$it" }, appender.messages)
    }

    @Test
    fun logIsPrefixedWithTheCallingThreadName() = runBlocking {
        val appender = RecordingAppender("thread")
        register(appender)

        thread(name = "caller-thread") { LOG.i("tag", "message") }.join()
        LOG.flush()

        assertEquals("[T#caller-thread] | message", appender.entries.single().log)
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
        LOG.flush()

        assertEquals(1, builds)
        assertEquals(listOf("message"), first.messages)
        assertEquals(listOf("message"), second.messages)
    }

    @Test
    fun throwingMessageDoesNotStopLaterLogs() = runBlocking {
        val appender = RecordingAppender("throwing")
        register(appender)

        LOG.i("tag") { error("boom") }
        LOG.i("tag", "after")
        LOG.flush()

        assertEquals(listOf("after"), appender.messages)
    }

    @Test
    fun appenderWithDuplicateIdIsDiscardedWithAWarning() = runBlocking {
        val original = RecordingAppender("duplicate")
        val duplicate = RecordingAppender("duplicate")
        register(original)
        register(duplicate)

        LOG.i("tag", "message")
        LOG.flush()

        // The warning is queued while the add runs, so it can land after logs queued before it.
        val warning = original.entries.single { it.tag == "LOG" }
        assertEquals(WARN, warning.severity)
        assertEquals("Appender 'duplicate' discarded: an appender with that id is already registered.", warning.log.substringAfter(" | "))
        assertEquals(listOf("message"), original.entries.filter { it.tag == "tag" }.map { it.log.substringAfter(" | ") })
        assertTrue(duplicate.entries.isEmpty())
    }

    @Test
    fun addingAListRegistersEveryAppender() = runBlocking {
        val first = RecordingAppender("list-first")
        val second = RecordingAppender("list-second")
        register(first, second)

        LOG.i("tag", "message")
        LOG.flush()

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
        LOG.flush()

        assertTrue(removed.entries.isEmpty())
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
        LOG.flush()

        assertTrue(first.entries.isEmpty())
        assertTrue(second.entries.isEmpty())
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
        LOG.flush()

        assertTrue(first.entries.isEmpty())
        assertEquals(listOf("message"), second.messages)
    }
}
