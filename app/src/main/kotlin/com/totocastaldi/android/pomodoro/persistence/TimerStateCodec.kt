package com.totocastaldi.android.pomodoro.persistence

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import com.totocastaldi.android.pomodoro.FlashDuration
import com.totocastaldi.android.pomodoro.timer.DailyCount
import com.totocastaldi.android.pomodoro.timer.Phase
import com.totocastaldi.android.pomodoro.timer.PhaseType
import com.totocastaldi.android.pomodoro.timer.TimerState
import com.totocastaldi.android.pomodoro.timer.TimerStatus
import java.time.LocalDate
import java.time.format.DateTimeParseException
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

/** The saved local date of the last activity of the timer (REQ-TIMER-005), or null without a valid one. */
fun Preferences.readLastActiveDay(): LocalDate? =
    this[TimerKeys.LAST_ACTIVE_DATE]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

/** Writes the local date of the last activity of the timer as ISO-8601 (yyyy-MM-dd). */
fun MutablePreferences.writeLastActiveDay(day: LocalDate) {
    this[TimerKeys.LAST_ACTIVE_DATE] = day.toString()
}

/** The saved daily count (REQ-TIMER-004), or none without a valid one. */
fun Preferences.readDailyCount(): DailyCount {
    val date = this[TimerKeys.COUNT_DATE]?.let {
        try {
            LocalDate.parse(it)
        } catch (_: DateTimeParseException) {
            null
        }
    }
    val count = this[TimerKeys.COUNT_VALUE]
    return if (date != null && count != null && count >= 0) DailyCount(date, count) else DailyCount.NONE
}

/** Writes the daily count: the local date as ISO-8601 (yyyy-MM-dd) and the pomodoros completed on it. */
fun MutablePreferences.writeDailyCount(count: DailyCount) {
    this[TimerKeys.COUNT_DATE] = count.date.toString()
    this[TimerKeys.COUNT_VALUE] = count.count
}

/** The saved choice of the end-of-phase sound: off until the user turns it on (REQ-ALERT-002). */
fun Preferences.readSoundEnabled(): Boolean = this[TimerKeys.SOUND_ENABLED] ?: false

/** Writes the choice of the end-of-phase sound. */
fun MutablePreferences.writeSoundEnabled(enabled: Boolean) {
    this[TimerKeys.SOUND_ENABLED] = enabled
}

/** The saved choice of how long the alert flashes: until the tap without a known one (REQ-ALERT-001). */
fun Preferences.readFlashDuration(): FlashDuration = FlashDuration.ofId(this[TimerKeys.FLASH_DURATION])

/** Writes the choice of how long the alert flashes. */
fun MutablePreferences.writeFlashDuration(duration: FlashDuration) {
    this[TimerKeys.FLASH_DURATION] = duration.id
}
