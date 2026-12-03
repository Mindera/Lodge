package com.mindera.lodge.extensions

/**
 * The log followed by [t]'s stack trace on the next line, for appenders that write both as one entry.
 */
internal fun String.withStackTrace(t: Throwable?): String = t?.let { "$this\n${it.stackTraceToString()}" } ?: this
