package com.totocastaldi.android.pomodoro.timer

import kotlin.time.Duration

/** The state of the timer: the current [phase] (or the one just finished) and its [status]. */
data class TimerState(val phase: Phase, val status: TimerStatus) {
    /** The phase that a confirmation starts when [status] is [TimerStatus.Finished]. */
    val nextPhase: Phase get() = phase.next()

    companion object {
        /** The state without a saved one: the first pomodoro, stopped, with its full time (REQ-TIMER-001). */
        fun initial(durations: PhaseDurations) =
            TimerState(Phase.FIRST, TimerStatus.Paused(durations.of(Phase.FIRST.type)))
    }
}

/** Whether the phase is running, paused, or finished and waiting for the confirmation. */
sealed interface TimerStatus {
    /** Running since the clock time [since], when [remainingAtSince] was left. */
    data class Running(val since: Duration, val remainingAtSince: Duration) : TimerStatus

    /** Stopped with [remaining] left. */
    data class Paused(val remaining: Duration) : TimerStatus

    /** Arrived at zero: it waits for the confirmation that starts the next phase. */
    data object Finished : TimerStatus
}
