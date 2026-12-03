package com.mindera.lodge.extensions

import com.mindera.lodge.LOG.SEVERITY
import com.mindera.lodge.LOG.SEVERITY.DEBUG
import com.mindera.lodge.LOG.SEVERITY.ERROR
import com.mindera.lodge.LOG.SEVERITY.FATAL
import com.mindera.lodge.LOG.SEVERITY.INFO
import com.mindera.lodge.LOG.SEVERITY.VERBOSE
import com.mindera.lodge.LOG.SEVERITY.WARN
import kotlin.test.Test
import kotlin.test.assertEquals

class SeverityTest {

    @Test
    fun severitiesAreOrderedFromLeastToMostSevere() {
        // LOG only delivers a log to appenders whose `minLogLevel <= severity`, which compares declaration order.
        assertEquals(listOf(VERBOSE, DEBUG, INFO, WARN, ERROR, FATAL), SEVERITY.entries)
    }

    @Test
    fun initialIsTheFirstLetterOfTheName() {
        SEVERITY.entries.forEach { assertEquals(it.name.take(1), it.initial) }
    }

    @Test
    fun everySeverityHasADistinctEmoji() {
        assertEquals(SEVERITY.entries.size, SEVERITY.entries.map { it.emoji }.distinct().size)
    }
}
