package com.totocastaldi.android.pomodoro

import com.totocastaldi.android.pomodoro.timer.Clock
import com.totocastaldi.android.pomodoro.timer.Phase
import com.totocastaldi.android.pomodoro.timer.PhaseDurations
import com.totocastaldi.android.pomodoro.timer.PhaseType
import com.totocastaldi.android.pomodoro.timer.PomodoroTimer
import com.totocastaldi.android.pomodoro.timer.TimerState
import com.totocastaldi.android.pomodoro.timer.TimerStatus
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerSessionTest {
    private var now = Duration.ZERO
    private val saved = mutableListOf<TimerState>()
    private val durations = PhaseDurations.STANDARD

    private var plays = 0
    private val savedSound = mutableListOf<Boolean>()

    private fun session(
        initial: TimerState = PomodoroTimer.restore(saved.lastOrNull(), durations),
        soundEnabled: Boolean = false
    ) = TimerSession(durations, Clock { now }, initial, SoundSetting(soundEnabled, { savedSound += it }, { plays++ })) {
        // As TimerStore, a state equal to the last saved one is not written again.
        if (it != saved.lastOrNull()) saved += it
    }

    @Test
    fun theFirstOpeningShowsTheFirstPomodoroStoppedAt25Minutes() {
        assertEquals(TimerUi(Phase.FIRST, 25.minutes, TimerUi.Status.PAUSED), session().ui)
    }

    @Test
    fun toggleStartsPausesAndResumes() {
        val s = session()
        s.toggle()
        assertEquals(TimerUi.Status.RUNNING, s.ui.status)
        now += 1.minutes
        s.toggle()
        assertEquals(TimerUi(Phase.FIRST, 24.minutes, TimerUi.Status.PAUSED), s.ui)
        s.toggle()
        now += 1.minutes
        s.tick()
        assertEquals(TimerUi(Phase.FIRST, 23.minutes, TimerUi.Status.RUNNING), s.ui)
    }

    @Test
    fun closingAndReopeningKeepsThePhasePausedWithTheSameTimeLeft() {
        val s = session()
        s.toggle()
        now += 3.minutes + 250.milliseconds
        s.tick()
        s.onDreamStopped()
        now += 10.minutes
        val reopened = session()
        assertEquals(TimerUi(Phase.FIRST, 22.minutes - 250.milliseconds, TimerUi.Status.PAUSED), reopened.ui)
    }

    @Test
    fun whileRunningTheStateIsSavedOnceASecondWithTheTimeOnScreen() {
        val s = session()
        s.toggle()
        val afterStart = saved.size
        repeat(10) {
            now += 100.milliseconds
            s.tick()
        }
        // 10 ticks in one second: one more save, at 24:59.
        assertEquals(afterStart + 1, saved.size)
        assertEquals(TimerStatus.Paused(24.minutes + 59.seconds), saved.last().status)
        // A killed process restarts from the last saved state, paused.
        assertEquals(TimerUi(Phase.FIRST, 24.minutes + 59.seconds, TimerUi.Status.PAUSED), session().ui)
    }

    @Test
    fun aFinishedPhaseShowsTheNextOneAndATapStartsIt() {
        val s = session()
        s.toggle()
        now += 25.minutes
        s.tick()
        assertEquals(TimerUi(Phase(PhaseType.SHORT_BREAK, 1), 5.minutes, TimerUi.Status.FINISHED), s.ui)
        assertEquals(TimerState(Phase.FIRST, TimerStatus.Finished), saved.last())
        now += 1.minutes
        s.onDreamStopped()
        assertEquals(TimerUi.Status.FINISHED, session().ui.status)
        s.confirm()
        assertEquals(TimerUi(Phase(PhaseType.SHORT_BREAK, 1), 5.minutes, TimerUi.Status.RUNNING, true), s.ui)
    }

    private fun confirmedFirstPomodoro(): TimerSession {
        val s = session()
        s.toggle()
        now += 25.minutes
        s.tick()
        now += 10.seconds
        s.confirm()
        return s
    }

    @Test
    fun confirmingAPomodoroPlaysTheTransitionWhileTheBreakAlreadyRuns() {
        val s = confirmedFirstPomodoro()
        assertTrue(s.ui.transition)
        now += TimerSession.TRANSITION_DURATION - 100.milliseconds
        s.tick()
        assertTrue(s.ui.transition)
        now += 100.milliseconds
        s.tick()
        assertEquals(
            TimerUi(
                Phase(PhaseType.SHORT_BREAK, 1),
                5.minutes - TimerSession.TRANSITION_DURATION,
                TimerUi.Status.RUNNING
            ),
            s.ui
        )
    }

    @Test
    fun theTransitionLastsAtMostFiveSeconds() {
        assertTrue(TimerSession.TRANSITION_DURATION <= 5.seconds)
    }

    @Test
    fun aTapDuringTheTransitionShowsTheBreakAtOnce() {
        val s = confirmedFirstPomodoro()
        now += 1.seconds
        s.confirm()
        assertEquals(TimerUi(Phase(PhaseType.SHORT_BREAK, 1), 4.minutes + 59.seconds, TimerUi.Status.RUNNING), s.ui)
    }

    @Test
    fun confirmingTheEndOfABreakPlaysNoTransition() {
        val s = confirmedFirstPomodoro()
        now += 5.minutes
        s.tick()
        assertEquals(TimerUi.Status.FINISHED, s.ui.status)
        s.confirm()
        assertEquals(TimerUi(Phase(PhaseType.WORK, 2), 25.minutes, TimerUi.Status.RUNNING), s.ui)
    }

    @Test
    fun closingTheScreensaverEndsTheTransition() {
        val s = confirmedFirstPomodoro()
        now += 1.seconds
        s.onDreamStopped()
        assertEquals(TimerUi(Phase(PhaseType.SHORT_BREAK, 1), 4.minutes + 59.seconds, TimerUi.Status.PAUSED), s.ui)
        s.toggle()
        assertFalse(s.ui.transition)
    }

    @Test
    fun roundsUpToWholeSeconds() {
        assertEquals(60.seconds, 59_001.milliseconds.roundUpToSeconds())
        assertEquals(59.seconds, 59.seconds.roundUpToSeconds())
        assertEquals(Duration.ZERO, Duration.ZERO.roundUpToSeconds())
    }

    @Test
    fun theSoundIsOffAtFirstAndTheButtonSwitchesAndSavesIt() {
        val s = session()
        assertFalse(s.sound.enabled)
        s.sound.toggle()
        assertTrue(s.sound.enabled)
        s.sound.toggle()
        assertFalse(s.sound.enabled)
        assertEquals(listOf(true, false), savedSound)
    }

    @Test
    fun withTheSoundOnAFinishedPhasePlaysItOnce() {
        val s = session(soundEnabled = true)
        s.toggle()
        now += 25.minutes
        s.tick()
        now += 1.seconds
        s.tick()
        assertEquals(1, plays)
        s.confirm()
        now += 5.minutes
        s.tick()
        assertEquals(2, plays)
    }

    @Test
    fun withTheSoundOffAFinishedPhaseNeverPlaysIt() {
        val s = session(soundEnabled = false)
        s.toggle()
        now += 25.minutes
        s.tick()
        assertEquals(0, plays)
    }

    @Test
    fun reopeningOnAFinishedPhaseDoesNotPlayTheSoundAgain() {
        val s = session(TimerState(Phase.FIRST, TimerStatus.Finished), soundEnabled = true)
        s.tick()
        s.onDreamStopped()
        assertEquals(TimerUi.Status.FINISHED, s.ui.status)
        assertEquals(0, plays)
    }
}
