package com.totocastaldi.android.pomodoro.ui

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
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

    @Test
    fun roundsSecondsUpSoZeroMeansTheTimeIsOver() {
        assertEquals("24:59", formatMinutesSeconds(24.minutes + 58.seconds + 1.milliseconds))
        assertEquals("00:01", formatMinutesSeconds(1.milliseconds))
        assertEquals("00:00", formatMinutesSeconds(Duration.ZERO))
    }
}
