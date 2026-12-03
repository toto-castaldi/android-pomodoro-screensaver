package com.totocastaldi.android.pomodoro.timer

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PhaseDurationsTest {
    @Test
    fun standardDurationsAre25And5And15Minutes() {
        assertEquals(PhaseDurations(25.minutes, 5.minutes, 15.minutes), PhaseDurations.STANDARD)
    }

    @Test
    fun rejectsDurationsThatAreNotPositive() {
        assertThrows(IllegalArgumentException::class.java) { PhaseDurations(Duration.ZERO, 5.minutes, 15.minutes) }
        assertThrows(IllegalArgumentException::class.java) { PhaseDurations(25.minutes, (-1).seconds, 15.minutes) }
    }
}
