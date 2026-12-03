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
        // Appenders filter with `minLogLevel <= severity`, so this order is part of the contract.
        assertEquals(listOf(VERBOSE, DEBUG, INFO, WARN, ERROR, FATAL), SEVERITY.values().sorted())
    }

    @Test
    fun initialIsTheFirstLetterOfTheName() {
        SEVERITY.values().forEach { assertEquals(it.name.take(1), it.initial) }
    }

    @Test
    fun everySeverityHasADistinctEmoji() {
        assertEquals(SEVERITY.values().size, SEVERITY.values().map { it.emoji }.toSet().size)
    }
}
