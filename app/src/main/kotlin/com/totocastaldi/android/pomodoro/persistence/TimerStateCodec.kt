package com.totocastaldi.android.pomodoro.persistence

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import com.totocastaldi.android.pomodoro.timer.Phase
import com.totocastaldi.android.pomodoro.timer.PhaseType
import com.totocastaldi.android.pomodoro.timer.TimerState
import com.totocastaldi.android.pomodoro.timer.TimerStatus
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private const val PAUSED = "PAUSED"
private const val FINISHED = "FINISHED"

/**
 * Writes [state] as saved on disk: a running phase is written as paused with the time it had left at its
 * reference instant, so callers save [com.totocastaldi.android.pomodoro.timer.PomodoroTimer.snapshot].
 */
fun MutablePreferences.writeTimerState(state: TimerState) {
    val (status, remaining) = when (val s = state.status) {
        is TimerStatus.Running -> PAUSED to s.remainingAtSince
        is TimerStatus.Paused -> PAUSED to s.remaining
        TimerStatus.Finished -> FINISHED to Duration.ZERO
    }
    this[TimerKeys.PHASE_TYPE] = state.phase.type.name
    this[TimerKeys.CYCLE_POSITION] = state.phase.cyclePosition
    this[TimerKeys.STATUS] = status
    this[TimerKeys.REMAINING_MS] = remaining.inWholeMilliseconds
}

/** The timer state saved on disk, or null if there is none or it is not a valid one. */
fun Preferences.readTimerState(): TimerState? {
    val type = this[TimerKeys.PHASE_TYPE]?.let { name -> PhaseType.entries.find { it.name == name } }
    val position = this[TimerKeys.CYCLE_POSITION]
    val remaining = this[TimerKeys.REMAINING_MS]?.milliseconds
    val status = when (this[TimerKeys.STATUS]) {
        PAUSED -> remaining?.let { TimerStatus.Paused(it) }
        FINISHED -> TimerStatus.Finished
        else -> null
    }
    val phase = if (type != null && position != null && Phase.isValid(type, position)) Phase(type, position) else null
    return if (phase != null && status != null) TimerState(phase, status) else null
}

/** The saved choice of the end-of-phase sound: off until the user turns it on (REQ-ALERT-002). */
fun Preferences.readSoundEnabled(): Boolean = this[TimerKeys.SOUND_ENABLED] ?: false

/** Writes the choice of the end-of-phase sound. */
fun MutablePreferences.writeSoundEnabled(enabled: Boolean) {
    this[TimerKeys.SOUND_ENABLED] = enabled
}
