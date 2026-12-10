package com.totocastaldi.android.pomodoro

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.totocastaldi.android.pomodoro.timer.Clock
import com.totocastaldi.android.pomodoro.timer.DailyCount
import com.totocastaldi.android.pomodoro.timer.Phase
import com.totocastaldi.android.pomodoro.timer.PhaseDurations
import com.totocastaldi.android.pomodoro.timer.PhaseType
import com.totocastaldi.android.pomodoro.timer.PomodoroTimer
import com.totocastaldi.android.pomodoro.timer.TimerState
import com.totocastaldi.android.pomodoro.timer.TimerStatus
import com.totocastaldi.android.pomodoro.timer.of
import java.time.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * What the screen shows. [completedToday] is the number of pomodoros completed today (REQ-TIMER-004); [transition]
 * is true while the transition animation after a confirmed phase plays over the next one, which already runs after
 * a tap and stays stopped after a timed flash: the animation of a confirmed pomodoro over the break (REQ-ALERT-003),
 * the one of a confirmed break over the pomodoro of work (REQ-ALERT-005); [flashing] is true while the alert of a
 * finished phase flashes, false for a finished phase shown without the flash (REQ-ALERT-001).
 */
data class TimerUi(
    val phase: Phase,
    val remaining: Duration,
    val status: Status,
    val completedToday: Int = 0,
    val transition: Boolean = false,
    val flashing: Boolean = status == Status.FINISHED
) {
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
 * The end-of-phase alert: its [sound] (REQ-ALERT-002), how long it flashes, [flash] (REQ-ALERT-001), and the
 * [animation] that follows a confirmed pomodoro (REQ-ALERT-004).
 */
class AlertSetting(
    val sound: SoundSetting = SoundSetting(),
    val flash: FlashDuration = FlashDuration.DEFAULT,
    val animation: AnimationChoice = AnimationChoice()
)

/**
 * The daily count (REQ-TIMER-004): the [calendar] (wall clock and time zone) that dates the completed pomodoros and
 * the last activity, the count read from disk, [initial], and [save], which gets the count whenever it may have
 * changed; the day of the last activity read from disk, [lastActiveDay] (null without one), and [saveLastActiveDay],
 * which gets it whenever it may have changed: on a later day the cycle starts again (REQ-TIMER-005).
 */
class DailyCountSetting(
    val calendar: java.time.Clock = java.time.Clock.systemDefaultZone(),
    val initial: DailyCount = DailyCount.NONE,
    val lastActiveDay: LocalDate? = null,
    val saveLastActiveDay: (LocalDate) -> Unit = {},
    val save: (DailyCount) -> Unit = {}
)

/**
 * The timer of one opening of the screensaver: it forwards the commands to [PomodoroTimer], publishes [ui] and passes
 * the state to [save] after every command and phase transition and, while a phase runs, at every second shown, so a
 * killed process loses less than a second (docs/design/dream-service.md). When a phase finishes it tells the sound of
 * [alert], which plays only if the user turned it on; a phase already finished when the session opens does not play it
 * again. A finished phase flashes for the time of [alert], measured on [clock] from the first update that finds it
 * finished in this session; then the finished phase, work or break, is confirmed by itself: the transition animation
 * plays and the next phase is shown stopped with its full time, to be started with Start (REQ-ALERT-001). [ui] shows
 * the pomodoros completed today, zero again from the local midnight, and the daily count goes to [count] to be saved
 * (REQ-TIMER-004). On a new local day, at the opening or at the local midnight while the timer is paused or a finished
 * phase waits, the cycle starts again from the first pomodoro, stopped: the flash and the animation stop
 * (REQ-TIMER-005).
 * Confirming a finished pomodoro of work starts the break at once and opens the transition animation for
 * [TRANSITION_DURATION] of [clock] time, or until the next tap (REQ-ALERT-003), with the [animation] that the choice of
 * [alert] gives for that pomodoro (REQ-ALERT-004); confirming a finished break starts the pomodoro at once and opens
 * the transition animation of the end of a break for as long, which is always the same and leaves the choice
 * unchanged (REQ-ALERT-005). Skipping a phase starts the next one
 * with neither sound nor animation (REQ-TIMER-003).
 */
class TimerSession(
    private val durations: PhaseDurations,
    private val clock: Clock,
    initial: TimerState,
    private val alert: AlertSetting = AlertSetting(),
    private val count: DailyCountSetting = DailyCountSetting(),
    private val save: (TimerState) -> Unit
) {
    /** The end-of-phase sound. */
    val sound: SoundSetting get() = alert.sound

    /**
     * The animation to show while [TimerUi.transition] is true after a confirmed pomodoro; after a confirmed break,
     * when the phase shown is work, the screen shows the animation of the end of a break instead (REQ-ALERT-005).
     */
    val animation: PomodoroAnimation get() = alert.animation.current

    private val timer =
        PomodoroTimer(durations, clock, initial, count.calendar, count.initial, count.lastActiveDay)

    /** The clock time when the transition animation ends; null when none plays. */
    private var transitionEnd: Duration? = null

    /** The clock time when the flash of the finished phase started; null until it does. */
    private var flashStart: Duration? = null
    var ui by mutableStateOf(uiOf())
        private set

    /** The Start/Pause button: starts or resumes a stopped phase, pauses a running one. */
    fun toggle() {
        startNewDay()
        if (timer.state.status is TimerStatus.Running) timer.pause() else timer.start()
        update()
    }

    /**
     * A tap on the screen: while a phase is finished it starts the next phase and opens the transition animation,
     * during the animation it ends it and shows the next phase at once, without starting it if it is stopped.
     */
    fun confirm() {
        startNewDay()
        if (transitionEnd != null) {
            transitionEnd = null
        } else if (timer.state.status == TimerStatus.Finished) {
            val finished = timer.state.phase.type
            timer.confirm()
            startTransition(finished)
        }
        update()
    }

    /**
     * The Skip phase button (REQ-TIMER-003): a running or paused phase ends at once, without flash, sound or
     * transition animation, and the next phase starts with its full time.
     */
    fun skip() {
        startNewDay()
        timer.skip()
        update()
    }

    /** Called often while the screensaver or the app is shown. */
    fun tick() {
        startNewDay()
        timer.tick()
        update()
    }

    /** The screensaver closed or the app is no longer visible (REQ-TIMER-002): pauses the running phase and saves. */
    fun onClosed() {
        transitionEnd = null
        timer.onDreamStopped()
        update()
    }

    /** A new day starts a new cycle (REQ-TIMER-005): the transition animation of the day before ends with it. */
    private fun startNewDay() {
        if (timer.startNewDay()) transitionEnd = null
    }

    private fun update() {
        val wasFinished = ui.status == TimerUi.Status.FINISHED
        if (transitionEnd?.let { clock.now() >= it } == true) transitionEnd = null
        if (timer.state.status == TimerStatus.Finished && !isFlashing()) {
            val finished = timer.state.phase.type
            timer.confirmPaused()
            startTransition(finished)
        }
        flashStart = if (timer.state.status == TimerStatus.Finished) flashStart ?: clock.now() else null
        ui = uiOf()
        if (!wasFinished && ui.status == TimerUi.Status.FINISHED) sound.onPhaseFinished()
        count.save(timer.dailyCount)
        count.saveLastActiveDay(timer.lastActiveDay)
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

    /**
     * Opens the transition animation after a confirmed phase of type [finished]: after a pomodoro of work, with the
     * animation the choice gives for it; after a break, the one of the end of a break, which needs no choice.
     */
    private fun startTransition(finished: PhaseType) {
        if (finished == PhaseType.WORK) alert.animation.next()
        transitionEnd = clock.now() + TRANSITION_DURATION
    }

    private fun uiOf(): TimerUi {
        val today = timer.completedToday
        return when (timer.state.status) {
            is TimerStatus.Running -> TimerUi(
                timer.state.phase,
                timer.remaining,
                TimerUi.Status.RUNNING,
                today,
                transition = transitionEnd != null
            )

            is TimerStatus.Paused -> TimerUi(
                timer.state.phase,
                timer.remaining,
                TimerUi.Status.PAUSED,
                today,
                transition = transitionEnd != null
            )

            TimerStatus.Finished -> timer.state.nextPhase.let {
                TimerUi(it, durations.of(it.type), TimerUi.Status.FINISHED, today, flashing = isFlashing())
            }
        }
    }

    /** Whether the flash of the finished phase has not yet lasted the time the user chose. */
    private fun isFlashing(): Boolean {
        val start = flashStart
        val limit = alert.flash.limit
        return start == null || limit == null || clock.now() - start < limit
    }

    companion object {
        /**
         * How long the transition animation after a confirmed phase lasts, at most five seconds (REQ-ALERT-003,
         * REQ-ALERT-005).
         */
        val TRANSITION_DURATION = 4.seconds
    }
}

/** This duration rounded up to whole seconds, as the screen shows it. */
fun Duration.roundUpToSeconds(): Duration = (inWholeMilliseconds + MILLIS_PER_SECOND - 1).div(MILLIS_PER_SECOND).seconds

private const val MILLIS_PER_SECOND = 1000L
