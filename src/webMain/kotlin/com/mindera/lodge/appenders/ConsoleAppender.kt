package com.mindera.lodge.appenders

import com.mindera.lodge.Appender
import com.mindera.lodge.LOG.SEVERITY
import com.mindera.lodge.LOG.SEVERITY.DEBUG
import com.mindera.lodge.LOG.SEVERITY.ERROR
import com.mindera.lodge.LOG.SEVERITY.FATAL
import com.mindera.lodge.LOG.SEVERITY.INFO
import com.mindera.lodge.LOG.SEVERITY.VERBOSE
import com.mindera.lodge.LOG.SEVERITY.WARN
import com.mindera.lodge.extensions.initial
import com.mindera.lodge.extensions.withStackTrace

/**
 * Log appender for the JavaScript console, in browsers and Node.js.
 *
 * Each severity goes to the matching console method, so the browser's level filter applies to it.
 */
class ConsoleAppender internal constructor(
    id: String,
    level: SEVERITY,
    private val write: (ConsoleLevel, String) -> Unit,
) : Appender {

    constructor(id: String, level: SEVERITY) : this(id, level, ::writeToConsole)
    constructor(id: String) : this(id = id, level = VERBOSE)
    constructor(level: SEVERITY) : this(id = "ConsoleAppender", level = level)
    constructor() : this(id = "ConsoleAppender")

    /**
     * Appender ID
     */
    override val loggerId: String = id

    /**
     * Minimum log severity for this appender.
     */
    override val minLogLevel: SEVERITY = level

    override fun log(severity: SEVERITY, tag: String, t: Throwable?, log: String) {
        write(severity.toConsoleLevel(), "${severity.initial} | $tag: ${log.withStackTrace(t)}")
    }

    private fun SEVERITY.toConsoleLevel(): ConsoleLevel = when (this) {
        VERBOSE, DEBUG -> ConsoleLevel.DEBUG
        INFO -> ConsoleLevel.INFO
        WARN -> ConsoleLevel.WARN
        ERROR, FATAL -> ConsoleLevel.ERROR
    }
}

/**
 * A console level, named by the console method that writes it.
 */
internal enum class ConsoleLevel(val method: String) {
    DEBUG("debug"),
    INFO("info"),
    WARN("warn"),
    ERROR("error"),
}

internal expect fun writeToConsole(level: ConsoleLevel, message: String)
