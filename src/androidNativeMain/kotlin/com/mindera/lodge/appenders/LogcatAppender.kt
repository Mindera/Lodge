@file:OptIn(ExperimentalForeignApi::class)

package com.mindera.lodge.appenders

import com.mindera.lodge.Appender
import com.mindera.lodge.LOG.SEVERITY
import com.mindera.lodge.LOG.SEVERITY.DEBUG
import com.mindera.lodge.LOG.SEVERITY.ERROR
import com.mindera.lodge.LOG.SEVERITY.FATAL
import com.mindera.lodge.LOG.SEVERITY.INFO
import com.mindera.lodge.LOG.SEVERITY.VERBOSE
import com.mindera.lodge.LOG.SEVERITY.WARN
import com.mindera.lodge.extensions.toChunks
import com.mindera.lodge.extensions.withStackTrace
import kotlinx.cinterop.ExperimentalForeignApi
import platform.android.ANDROID_LOG_DEBUG
import platform.android.ANDROID_LOG_ERROR
import platform.android.ANDROID_LOG_FATAL
import platform.android.ANDROID_LOG_INFO
import platform.android.ANDROID_LOG_VERBOSE
import platform.android.ANDROID_LOG_WARN
import platform.android.__android_log_write

/**
 * Log appender for Logcat, through the NDK. It takes the same parameters as the Android `LogcatAppender`,
 * but splits lines at a lower length by default: the NDK documents that entries may be truncated at 1023 bytes.
 * The length counts characters, so text with many multi-byte characters can still go past that limit.
 */
class LogcatAppender(
    id: String = "LogcatAppender",
    level: SEVERITY = VERBOSE,
    private val maxLineLength: Int = 1000,
    private val isSplitLinesAboveMaxLength: Boolean = true,
) : Appender {

    /**
     * Appender ID
     */
    override val loggerId: String = id

    /**
     * Minimum log severity for this appender.
     */
    override val minLogLevel: SEVERITY = level

    override fun log(severity: SEVERITY, tag: String, t: Throwable?, log: String) {
        val priority = severity.toPriority()
        log.withStackTrace(t).toChunks(maxLineLength, isSplitLinesAboveMaxLength).forEach {
            __android_log_write(priority, tag, it)
        }
    }

    // At FATAL, __android_log_write only logs: unlike __android_log_assert, it doesn't abort.
    private fun SEVERITY.toPriority(): Int = when (this) {
        VERBOSE -> ANDROID_LOG_VERBOSE
        DEBUG -> ANDROID_LOG_DEBUG
        INFO -> ANDROID_LOG_INFO
        WARN -> ANDROID_LOG_WARN
        ERROR -> ANDROID_LOG_ERROR
        FATAL -> ANDROID_LOG_FATAL
    }.toInt()
}
