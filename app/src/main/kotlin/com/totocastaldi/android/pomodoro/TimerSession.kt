package com.totocastaldi.android.pomodoro

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.totocastaldi.android.pomodoro.timer.Clock
import com.totocastaldi.android.pomodoro.timer.DailyCount
import com.totocastaldi.android.pomodoro.timer.Phase
import com.totocastaldi.android.pomodoro.timer.PhaseDurations
import com.totocastaldi.android.pomodoro.timer.PomodoroTimer
import com.totocastaldi.android.pomodoro.timer.TimerState
import com.totocastaldi.android.pomodoro.timer.TimerStatus
import com.totocastaldi.android.pomodoro.timer.of
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** What the screen shows. */
data class TimerUi(val phase: Phase, val remaining: Duration, val status: Status, val completedToday: Int = 0) {
    enum class Status { RUNNING, PAUSED, FINISHED }
}

/**
 * The end-of-phase sound (REQ-ALERT-002): the user's choice, off until turned on and passed to [save] when it
 * changes, and [play], called once when a phase finishes while the sound is on.
 */
class SoundSetting(
    enabled: Boolean = false,
    private val save: (Boolean) -> Unit = {},
    private val play: () -> Unit = {}
) {
    var enabled by mutableStateOf(enabled)
        private set

    /** The Sound on/off button. */
    fun toggle() {
        enabled = !enabled
        save(enabled)
    }

    internal fun onPhaseFinished() {
        if (enabled) play()
    }
}

/**
 * The daily count (REQ-TIMER-004): the [calendar] (wall clock and time zone) that dates the completed pomodoros,
 * the count read from disk, [initial], and [save], which gets the count whenever it may have changed.
 */
class DailyCountSetting(
    val calendar: java.time.Clock = java.time.Clock.systemDefaultZone(),
    val initial: DailyCount = DailyCount.NONE,
    val save: (DailyCount) -> Unit = {}
)

/**
 * The timer of one opening of the screensaver: it forwards the commands to [PomodoroTimer], publishes [ui] and
 * passes the state to [save] after every command and phase transition and, while a phase runs, at every second
 * shown, so a killed process loses less than a second (docs/design/dream-service.md). When a phase finishes it
 * tells [sound], which plays only if the user turned it on; a phase already finished when the session opens does
 * not play it again. [ui] shows the pomodoros completed today, zero again from the local midnight, and the daily
 * count goes to [count] to be saved (REQ-TIMER-004).
 */
class TimerSession(
    private val durations: PhaseDurations,
    clock: Clock,
    initial: TimerState,
    val sound: SoundSetting = SoundSetting(),
    private val count: DailyCountSetting = DailyCountSetting(),
    private val save: (TimerState) -> Unit
) {
    private val timer = PomodoroTimer(durations, clock, initial, count.calendar, count.initial)
    var ui by mutableStateOf(uiOf())
        private set

    /** The Start/Pause button: starts or resumes a stopped phase, pauses a running one. */
    fun toggle() {
        if (timer.state.status is TimerStatus.Running) timer.pause() else timer.start()
        update()
    }

    /** A tap on the screen while a phase is finished: starts the next phase. */
    fun confirm() {
        timer.confirm()
        update()
    }

    /** Called often while the screensaver is open. */
    fun tick() {
        timer.tick()
        update()
    }

    /** The screensaver closed: pauses the running phase and saves. */
    fun onDreamStopped() {
        timer.onDreamStopped()
        update()
    }

    private fun update() {
        val wasFinished = ui.status == TimerUi.Status.FINISHED
        ui = uiOf()
        if (!wasFinished && ui.status == TimerUi.Status.FINISHED) sound.onPhaseFinished()
        count.save(timer.dailyCount)
        val snapshot = timer.snapshot()
        // While a phase runs, the saved time is the one on screen, whole seconds rounded up: it changes once a
        // second and the store skips a state equal to the last one.
        save(
            if (timer.state.status is TimerStatus.Running) {
                snapshot.copy(status = TimerStatus.Paused(ui.remaining.roundUpToSeconds()))
            } else {
                snapshot
            }
        )
    }

    private fun uiOf(): TimerUi {
        val today = timer.completedToday
        return when (timer.state.status) {
            is TimerStatus.Running -> TimerUi(timer.state.phase, timer.remaining, TimerUi.Status.RUNNING, today)

            is TimerStatus.Paused -> TimerUi(timer.state.phase, timer.remaining, TimerUi.Status.PAUSED, today)

            TimerStatus.Finished -> timer.state.nextPhase.let {
                TimerUi(it, durations.of(it.type), TimerUi.Status.FINISHED, today)
            }
        }
    }
}

/** This duration rounded up to whole seconds, as the screen shows it. */
fun Duration.roundUpToSeconds(): Duration = (inWholeMilliseconds + MILLIS_PER_SECOND - 1).div(MILLIS_PER_SECOND).seconds

private const val MILLIS_PER_SECOND = 1000L
