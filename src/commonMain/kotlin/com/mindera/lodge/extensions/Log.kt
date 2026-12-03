package com.mindera.lodge.extensions

/**
 * The log followed by [t]'s stack trace on the next line, for appenders that write both as one entry.
 */
internal fun String.withStackTrace(t: Throwable?): String = t?.let { "$this\n${it.stackTraceToString()}" } ?: this

/**
 * The log split into pieces of at most [maxLength], for destinations such as Logcat that truncate long entries.
 * Kept whole when [split] is false.
 */
internal fun String.toChunks(maxLength: Int, split: Boolean): List<String> =
    if (length <= maxLength || !split) listOf(this) else chunked(maxLength)
