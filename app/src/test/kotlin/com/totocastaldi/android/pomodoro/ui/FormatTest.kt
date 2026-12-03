package com.totocastaldi.android.pomodoro.ui

import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    @Test
    fun formatsMinutesAndSeconds() {
        assertEquals("25:00", formatMinutesSeconds(25.minutes))
        assertEquals("01:05", formatMinutesSeconds(65.seconds))
    }
}
