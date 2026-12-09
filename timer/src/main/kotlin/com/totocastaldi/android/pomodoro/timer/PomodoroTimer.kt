package com.totocastaldi.android.pomodoro.timer

import java.time.LocalDate
import kotlin.time.Duration
import kotlin.time.toJavaDuration

/**
 * The state machine of the Pomodoro cycle (docs/design/invariants.md). The time of a running phase comes only from
 * the injected [clock], never from the number of [tick] calls. The [calendar] (wall clock and time zone) gives the
 * local date of the daily count: a pomodoro counts on the date its time ran out (REQ-TIMER-004).
 */
class PomodoroTimer(
    private val durations: PhaseDurations,
    private val clock: Clock,
    initial: TimerState = TimerState.initial(durations),
    private val calendar: java.time.Clock = java.time.Clock.systemDefaultZone(),
    initialCount: DailyCount = DailyCount.NONE
) {
    var state: TimerState = initial
        private set

    /** The pomodoros completed, as saved on disk. */
    var dailyCount: DailyCount = initialCount
        private set

    /** The pomodoros completed today: zero again from the local midnight. */
    val completedToday: Int
        get() = dailyCount.on(LocalDate.now(calendar))

    /** The time left in the current phase, between zero and its duration; zero when the phase is finished. */
    val remaining: Duration
        get() = remainingAt(clock.now())

    /** Starts or resumes a paused phase; anything else is unchanged (a finished phase needs [confirm]). */
    fun start() {
        val status = state.status
        if (status is TimerStatus.Paused) {
            state = state.copy(status = TimerStatus.Running(clock.now(), status.remaining))
            tick()
        }
    }

    /** Pauses a running phase with the time it has left, or finishes it if that time is over. */
    fun pause() {
        tick()
        if (state.status is TimerStatus.Running) {
            state = state.copy(status = TimerStatus.Paused(remaining))
        }
    }

    /** Starts the next phase of a finished one, at once and with its full time; anything else is unchanged. */
    fun confirm() {
        if (state.status == TimerStatus.Finished) {
            val next = state.nextPhase
            state = TimerState(next, TimerStatus.Running(clock.now(), durations.of(next.type)))
        }
    }

    /**
     * The end of a finished pomodoro of work confirmed by itself, at the end of a timed flash (REQ-ALERT-001): the
     * break that follows is shown stopped with its full time and starts only with [start]. Anything else, a finished
     * break included, is unchanged: a break never moves on by itself.
     */
    fun confirmPaused() {
        if (state.status == TimerStatus.Finished && state.phase.type == PhaseType.WORK) {
            val next = state.nextPhase
            state = TimerState(next, TimerStatus.Paused(durations.of(next.type)))
        }
    }

    /**
     * Skip phase (REQ-TIMER-003): ends a running or paused phase at once, without the end-of-phase alert, and starts
     * the next phase of the cycle with its full time. A skipped pomodoro keeps its place in the cycle but is not
     * completed, so it is not counted. A running phase whose time is already over finishes first, as with [tick], and
     * is then left waiting for [confirm] like any finished phase.
     */
    fun skip() {
        tick()
        if (state.status != TimerStatus.Finished) {
            val next = state.nextPhase
            state = TimerState(next, TimerStatus.Running(clock.now(), durations.of(next.type)))
        }
    }

    /**
     * Finishes a running phase whose time is over; a work phase adds one to the count of the day it ran out on.
     * A finished phase never moves on by itself.
     */
    fun tick() {
        val status = state.status
        if (status is TimerStatus.Running && remaining == Duration.ZERO) {
            state = state.copy(status = TimerStatus.Finished)
            if (state.phase.type == PhaseType.WORK) {
                val overrun = clock.now() - status.since - status.remainingAtSince
                val ranOut = calendar.instant().minus(overrun.toJavaDuration())
                dailyCount = dailyCount.plusOne(LocalDate.ofInstant(ranOut, calendar.zone))
            }
        }
    }

    /** The screensaver closed: no phase runs while it is closed (REQ-TIMER-002). */
    fun onDreamStopped() = pause()

    /** The state to save on disk: a running phase is saved as paused with the time it has left now. */
    fun snapshot(): TimerState {
        tick()
        return if (state.status is TimerStatus.Running) state.copy(status = TimerStatus.Paused(remaining)) else state
    }

    private fun remainingAt(now: Duration): Duration {
        val full = durations.of(state.phase.type)
        return when (val status = state.status) {
            is TimerStatus.Running -> status.remainingAtSince - (now - status.since)
            is TimerStatus.Paused -> status.remaining
            TimerStatus.Finished -> Duration.ZERO
        }.coerceIn(Duration.ZERO, full)
    }

    companion object {
        /**
         * The state read from disk, or [TimerState.initial] if there is none. A running phase read from disk is
         * paused, since no screensaver was open to run it; a paused time over the duration of the phase (the
         * durations may differ between builds) is cut to it, and a paused time of zero is a finished phase.
         */
        fun restore(saved: TimerState?, durations: PhaseDurations): TimerState {
            val remaining = when (val status = saved?.status) {
                null -> return TimerState.initial(durations)
                is TimerStatus.Running -> status.remainingAtSince
                is TimerStatus.Paused -> status.remaining
                TimerStatus.Finished -> Duration.ZERO
            }.coerceIn(Duration.ZERO, durations.of(saved.phase.type))
            val status = if (remaining == Duration.ZERO) TimerStatus.Finished else TimerStatus.Paused(remaining)
            return saved.copy(status = status)
        }
    }
}
