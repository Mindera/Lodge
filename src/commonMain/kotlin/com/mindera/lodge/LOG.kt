package com.mindera.lodge

import com.mindera.lodge.LOG.SEVERITY.DEBUG
import com.mindera.lodge.LOG.SEVERITY.ERROR
import com.mindera.lodge.LOG.SEVERITY.FATAL
import com.mindera.lodge.LOG.SEVERITY.INFO
import com.mindera.lodge.LOG.SEVERITY.VERBOSE
import com.mindera.lodge.LOG.SEVERITY.WARN
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers.Default
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.Channel.Factory.UNLIMITED
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * LOG static class. It is used to abstract the LOG and have multiple possible implementations
 * It is used also to serve as static references for logging methods to be called.
 */
object LOG {

    /**
     * Registered appenders. The list is replaced as a whole on every change, so [log] can
     * read it from any thread and drop a message there when no appender would accept it.
     */
    private val appenders = MutableStateFlow(emptyList<Appender>())

    /**
     * Work queue
     */
    private val tasks = Channel<() -> Unit>(UNLIMITED)

    /**
     * A dedicated coroutine that pulls lambdas out of `tasks` and executes
     * them one-by-one, preserving the exact order in which they were queued.
     */
    @Suppress("unused")
    private val scope = CoroutineScope(SupervisorJob() + Default).apply {
        launch {
            for (task in tasks) {
                runCatching { task() }
            }
        }
    }

    /**
     * Enable log appender. No-op if an appender with the same [Appender.loggerId] is already registered.
     *
     * @param appender Log appender to enable
     */
    fun add(appender: Appender) {
        add(listOf(appender))
    }

    /**
     * Enable log appenders. Skips any appender whose [Appender.loggerId] is already registered.
     *
     * @param appenders Log appenders to enable
     */
    fun add(appenders: List<Appender>) {
        val discarded = mutableListOf<Appender>()
        this.appenders.update { registered ->
            discarded.clear()
            val updated = registered.toMutableList()
            appenders.forEach { candidate ->
                if (updated.none { it.loggerId == candidate.loggerId }) {
                    updated.add(candidate)
                } else {
                    discarded.add(candidate)
                }
            }
            updated
        }
        discarded.forEach { candidate ->
            log("LOG", WARN, null) { "Appender '${candidate.loggerId}' discarded: an appender with that id is already registered." }
        }
    }

    /**
     * Remove log appenders
     *
     * @param id Log id of the loggers to be removed
     */
    fun remove(id: String) {
        remove(setOf(id))
    }

    /**
     * Remove log appenders
     *
     * @param ids Log ids of each of the loggers enabled by the order sent
     */
    fun remove(ids: Set<String>) {
        appenders.update { registered -> registered.filterNot { ids.contains(it.loggerId) } }
    }

    /**
     * Suspends until every log queued before this call has been processed.
     * Call it before the process is expected to end, so queued logs are not lost.
     */
    suspend fun flush() {
        val done = CompletableDeferred<Unit>()
        tasks.trySend { done.complete(Unit) }
        done.await()
    }

    /**
     * Log with a VERBOSE level
     *
     * @param tag  Used to identify the source of a log message.
     * @param text The message you would like logged.
     */
    fun v(tag: String, text: String) {
        log(tag, VERBOSE, null) { text }
    }

    /**
     * Log with a VERBOSE level
     *
     * @param tag  Used to identify the source of a log message.
     * @param message Lambda that returns the message to be logged.
     */
    fun v(tag: String, message: () -> String) {
        log(tag, VERBOSE, null, message)
    }

    /**
     * Log with a VERBOSE level
     *
     * @param tag  Used to identify the source of a log message.
     * @param t    Throwable
     * @param text The message you would like logged.
     */
    fun v(tag: String, t: Throwable, text: String) {
        log(tag, VERBOSE, t) { text }
    }

    /**
     * Log with a VERBOSE level
     *
     * @param tag  Used to identify the source of a log message.
     * @param t    Throwable
     * @param message Lambda that returns the message to be logged.
     */
    fun v(tag: String, t: Throwable, message: () -> String) {
        log(tag, VERBOSE, t, message)
    }

    /**
     * Log with a DEBUG level
     *
     * @param tag  Used to identify the source of a log message.
     * @param text The message you would like logged.
     */
    fun d(tag: String, text: String) {
        log(tag, DEBUG, null) { text }
    }

    /**
     * Log with a DEBUG level
     *
     * @param tag  Used to identify the source of a log message.
     * @param message Lambda that returns the message to be logged.
     */
    fun d(tag: String, message: () -> String) {
        log(tag, DEBUG, null, message)
    }

    /**
     * Log with a DEBUG level
     *
     * @param tag  Used to identify the source of a log message.
     * @param t    Throwable
     * @param text The message you would like logged.
     */
    fun d(tag: String, t: Throwable, text: String) {
        log(tag, DEBUG, t) { text }
    }

    /**
     * Log with a DEBUG level
     *
     * @param tag  Used to identify the source of a log message.
     * @param t    Throwable
     * @param message Lambda that returns the message to be logged.
     */
    fun d(tag: String, t: Throwable, message: () -> String) {
        log(tag, DEBUG, t, message)
    }

    /**
     * Log with a INFO level
     *
     * @param tag  Used to identify the source of a log message.
     * @param text The message you would like logged.
     */
    fun i(tag: String, text: String) {
        log(tag, INFO, null) { text }
    }

    /**
     * Log with a INFO level
     *
     * @param tag  Used to identify the source of a log message.
     * @param message Lambda that returns the message to be logged.
     */
    fun i(tag: String, message: () -> String) {
        log(tag, INFO, null, message)
    }

    /**
     * Log with a INFO level
     *
     * @param tag  Used to identify the source of a log message.
     * @param t    Throwable
     * @param text The message you would like logged.
     */
    fun i(tag: String, t: Throwable, text: String) {
        log(tag, INFO, t) { text }
    }

    /**
     * Log with a INFO level
     *
     * @param tag  Used to identify the source of a log message.
     * @param t    Throwable
     * @param message Lambda that returns the message to be logged.
     */
    fun i(tag: String, t: Throwable, message: () -> String) {
        log(tag, INFO, t, message)
    }

    /**
     * Log with a WARN level
     *
     * @param tag  Used to identify the source of a log message.
     * @param text The message you would like logged.
     */
    fun w(tag: String, text: String) {
        log(tag, WARN, null) { text }
    }

    /**
     * Log with a WARN level
     *
     * @param tag  Used to identify the source of a log message.
     * @param message Lambda that returns the message to be logged.
     */
    fun w(tag: String, message: () -> String) {
        log(tag, WARN, null, message)
    }

    /**
     * Log with a WARN level
     *
     * @param tag  Used to identify the source of a log message.
     * @param t    Throwable
     * @param text The message you would like logged.
     */
    fun w(tag: String, t: Throwable, text: String) {
        log(tag, WARN, t) { text }
    }

    /**
     * Log with a WARN level
     *
     * @param tag  Used to identify the source of a log message.
     * @param t    Throwable
     * @param message Lambda that returns the message to be logged.
     */
    fun w(tag: String, t: Throwable, message: () -> String) {
        log(tag, WARN, t, message)
    }

    /**
     * Log with a ERROR level
     *
     * @param tag  Used to identify the source of a log message.
     * @param text The message you would like logged.
     */
    fun e(tag: String, text: String) {
        log(tag, ERROR, null) { text }
    }

    /**
     * Log with a ERROR level
     *
     * @param tag  Used to identify the source of a log message.
     * @param message Lambda that returns the message to be logged.
     */
    fun e(tag: String, message: () -> String) {
        log(tag, ERROR, null, message)
    }

    /**
     * Log with a ERROR level
     *
     * @param tag  Used to identify the source of a log message.
     * @param t    Throwable
     * @param text The message you would like logged.
     */
    fun e(tag: String, t: Throwable, text: String) {
        log(tag, ERROR, t) { text }
    }

    /**
     * Log with a ERROR level
     *
     * @param tag  Used to identify the source of a log message.
     * @param t    Throwable
     * @param message Lambda that returns the message to be logged.
     */
    fun e(tag: String, t: Throwable, message: () -> String) {
        log(tag, ERROR, t, message)
    }

    /**
     * Log a What a Terrible Failure: Report an exception that should never happen.
     *
     * @param tag  Used to identify the source of a log message.
     * @param text The message you would like logged.
     */
    fun wtf(tag: String, text: String) {
        log(tag, FATAL, null) { text }
    }

    /**
     * Log a What a Terrible Failure: Report an exception that should never happen.
     *
     * @param tag  Used to identify the source of a log message.
     * @param message Lambda that returns the message to be logged.
     */
    fun wtf(tag: String, message: () -> String) {
        log(tag, FATAL, null, message)
    }

    /**
     * Log a What a Terrible Failure: Report an exception that should never happen.
     *
     * @param tag  Used to identify the source of a log message.
     * @param t    Throwable
     * @param text The message you would like logged.
     */
    fun wtf(tag: String, t: Throwable, text: String) {
        log(tag, FATAL, t) { text }
    }

    /**
     * Log a What a Terrible Failure: Report an exception that should never happen.
     *
     * @param tag  Used to identify the source of a log message.
     * @param t    Throwable
     * @param message Lambda that returns the message to be logged.
     */
    fun wtf(tag: String, t: Throwable, message: () -> String) {
        log(tag, FATAL, t, message)
    }

    private fun log(
        tag: String,
        severity: SEVERITY,
        t: Throwable?,
        message: () -> String,
    ) {
        val registered = appenders.value
        if (registered.none { it.minLogLevel <= severity }) return
        val originalThread = threadName
        tasks.trySend {
            val eligible = registered.filter { it.minLogLevel <= severity }
            if (eligible.isNotEmpty()) {
                val log = "[T#$originalThread] | ${message()}"
                eligible.forEach {
                    runCatching { it.log(severity, tag, t, log) }
                }
            }
        }
    }

    enum class SEVERITY {
        VERBOSE,
        DEBUG,
        INFO,
        WARN,
        ERROR,
        FATAL,
    }
}
