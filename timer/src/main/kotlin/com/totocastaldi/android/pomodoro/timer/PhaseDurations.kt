package com.totocastaldi.android.pomodoro.timer

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * Durations of the three phases of the cycle. The timer receives them as a parameter: the release app always
 * uses [STANDARD], the debug app may pass shorter ones for manual checks (docs/design/test-strategy.md).
 */
data class PhaseDurations(val work: Duration, val shortBreak: Duration, val longBreak: Duration) {
    init {
        require(work.isPositive() && shortBreak.isPositive() && longBreak.isPositive()) {
            "Phase durations must be positive: $this"
        }
    }

    companion object {
        /** 25' of work, 5' of short break, 15' of long break (REQ-TIMER-001). */
        val STANDARD = PhaseDurations(work = 25.minutes, shortBreak = 5.minutes, longBreak = 15.minutes)
    }
}
