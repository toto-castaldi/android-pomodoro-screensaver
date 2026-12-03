package com.totocastaldi.android.pomodoro

import com.totocastaldi.android.pomodoro.timer.PhaseDurations
import kotlin.time.Duration.Companion.seconds

/** Short phases of the debug app for the manual checks: 60" of work, 20" of short break, 40" of long break. */
val DEBUG_SHORT_PHASES = PhaseDurations(work = 60.seconds, shortBreak = 20.seconds, longBreak = 40.seconds)

/**
 * The durations passed to the timer: [PhaseDurations.STANDARD] unless [shortPhases], which only the debug build
 * sets through BuildConfig.SHORT_PHASES (docs/design/test-strategy.md).
 */
fun phaseDurations(shortPhases: Boolean = BuildConfig.SHORT_PHASES): PhaseDurations =
    if (shortPhases) DEBUG_SHORT_PHASES else PhaseDurations.STANDARD
