package com.mindera.lodge.extensions

import kotlin.test.Test
import kotlin.test.assertEquals

class LogTest {

    @Test
    fun keepsAShortLogWhole() {
        assertEquals(listOf("abc"), "abc".toChunks(maxLength = 3, split = true))
    }

    @Test
    fun splitsALongLogIntoChunks() {
        assertEquals(listOf("abc", "def", "g"), "abcdefg".toChunks(maxLength = 3, split = true))
    }

    @Test
    fun keepsALongLogWholeWhenSplittingIsOff() {
        assertEquals(listOf("abcdefg"), "abcdefg".toChunks(maxLength = 3, split = false))
    }
}
