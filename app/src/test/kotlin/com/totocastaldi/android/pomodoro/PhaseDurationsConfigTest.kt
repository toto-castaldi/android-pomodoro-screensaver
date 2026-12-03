package com.totocastaldi.android.pomodoro

import com.totocastaldi.android.pomodoro.timer.PhaseDurations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhaseDurationsConfigTest {
    @Test
    fun withoutShortPhasesTheTimerGetsTheStandardDurations() {
        assertEquals(PhaseDurations.STANDARD, phaseDurations(shortPhases = false))
    }

    @Test
    fun withShortPhasesTheTimerGetsTheDebugDurations() {
        assertEquals(DEBUG_SHORT_PHASES, phaseDurations(shortPhases = true))
    }

    @Test
    fun onlyTheDebugBuildShortensThePhases() {
        // The unit tests of the gate run on the debug variant.
        assertTrue(BuildConfig.SHORT_PHASES)
    }
}
