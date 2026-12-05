package com.mindera.lodge.extensions

/**
 * The log followed by [t]'s stack trace on the next line, for appenders that write both as one entry.
 */
internal fun String.withStackTrace(t: Throwable?): String = t?.let { "$this\n${it.stackTraceToString()}" } ?: this

/**
 * The log split into pieces of at most [maxLength] characters, for destinations such as Logcat that truncate long
 * entries. A split never falls inside a surrogate pair, so emoji survive. Kept whole when [split] is false.
 */
internal fun String.toChunks(maxLength: Int, split: Boolean): List<String> {
    if (length <= maxLength || !split) return listOf(this)
    val chunks = mutableListOf<String>()
    var start = 0
    while (start < length) {
        var end = minOf(start + maxLength, length)
        if (end < length && this[end - 1].isHighSurrogate() && end - 1 > start) end--
        chunks += substring(start, end)
        start = end
    }
    return chunks
}
