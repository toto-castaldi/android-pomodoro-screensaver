package com.totocastaldi.android.pomodoro.timer

import com.totocastaldi.android.pomodoro.timer.PhaseType.LONG_BREAK
import com.totocastaldi.android.pomodoro.timer.PhaseType.SHORT_BREAK
import com.totocastaldi.android.pomodoro.timer.PhaseType.WORK
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Test

class PomodoroTimerTest {
    private val clock = FakeClock(100.minutes)
    private val timer = PomodoroTimer(PhaseDurations.STANDARD, clock)

    /** Runs the current phase to zero and confirms the next one. */
    private fun completePhase() {
        clock.advance(PhaseDurations.STANDARD.of(timer.state.phase.type))
        timer.tick()
        assertEquals(TimerStatus.Finished, timer.state.status)
        timer.confirm()
    }

    @Test
    fun startsStoppedOnTheFirstPomodoroWithItsFullTime() {
        assertEquals(TimerState(Phase(WORK, 1), TimerStatus.Paused(25.minutes)), timer.state)
        clock.advance(10.minutes)
        timer.tick()
        assertEquals(25.minutes, timer.remaining)
    }

    @Test
    fun theCycleRuns25And5MinutesThenA15MinuteLongBreakAfterTheFourthPomodoro() {
        timer.start()
        val seen = mutableListOf(timer.state.phase to timer.remaining)
        repeat(8) {
            completePhase()
            seen += timer.state.phase to timer.remaining
        }
        val expected = listOf(
            Phase(WORK, 1) to 25.minutes,
            Phase(SHORT_BREAK, 1) to 5.minutes,
            Phase(WORK, 2) to 25.minutes,
            Phase(SHORT_BREAK, 2) to 5.minutes,
            Phase(WORK, 3) to 25.minutes,
            Phase(SHORT_BREAK, 3) to 5.minutes,
            Phase(WORK, 4) to 25.minutes,
            Phase(LONG_BREAK, 4) to 15.minutes,
            Phase(WORK, 1) to 25.minutes
        )
        assertEquals(expected, seen)
    }

    @Test
    fun startPauseAndResumeCountOnlyTheRunningTime() {
        timer.start()
        clock.advance(5.minutes)
        timer.pause()
        assertEquals(TimerStatus.Paused(20.minutes), timer.state.status)
        clock.advance(30.minutes)
        assertEquals(20.minutes, timer.remaining)
        timer.start()
        clock.advance(2.minutes)
        assertEquals(18.minutes, timer.remaining)
        assertEquals(Phase(WORK, 1), timer.state.phase)
    }

    @Test
    fun theRemainingTimeDependsOnTheClockNotOnTheNumberOfTicks() {
        val other = PomodoroTimer(PhaseDurations.STANDARD, clock)
        timer.start()
        other.start()
        repeat(600) {
            clock.advance(1.seconds)
            timer.tick()
        }
        other.tick()
        assertEquals(15.minutes, timer.remaining)
        assertEquals(timer.remaining, other.remaining)
        clock.advance(333.milliseconds)
        assertEquals(15.minutes - 333.milliseconds, timer.remaining)
    }

    @Test
    fun aPhaseAtZeroWaitsForTheConfirmationThatStartsTheNextOneAtOnce() {
        timer.start()
        clock.advance(25.minutes + 3.seconds)
        timer.tick()
        assertEquals(TimerState(Phase(WORK, 1), TimerStatus.Finished), timer.state)
        assertEquals(Duration.ZERO, timer.remaining)
        assertEquals(Phase(SHORT_BREAK, 1), timer.state.nextPhase)

        clock.advance(2.minutes)
        timer.tick()
        timer.start()
        timer.pause()
        assertEquals(TimerState(Phase(WORK, 1), TimerStatus.Finished), timer.state)

        timer.confirm()
        assertEquals(TimerState(Phase(SHORT_BREAK, 1), TimerStatus.Running(clock.time, 5.minutes)), timer.state)
        clock.advance(1.minutes)
        assertEquals(4.minutes, timer.remaining)
    }

    @Test
    fun pausingAfterTheTimeIsOverFinishesThePhase() {
        timer.start()
        clock.advance(26.minutes)
        timer.pause()
        assertEquals(TimerStatus.Finished, timer.state.status)
    }

    @Test
    fun confirmDoesNothingUnlessThePhaseIsFinished() {
        timer.confirm()
        assertEquals(TimerState.initial(PhaseDurations.STANDARD), timer.state)
        timer.start()
        timer.confirm()
        assertEquals(Phase(WORK, 1), timer.state.phase)
    }

    @Test
    fun confirmPausedShowsTheBreakAfterAFinishedPomodoroStoppedWithItsFullTime() {
        timer.start()
        clock.advance(25.minutes)
        timer.tick()
        clock.advance(15.seconds)
        timer.confirmPaused()
        assertEquals(TimerState(Phase(SHORT_BREAK, 1), TimerStatus.Paused(5.minutes)), timer.state)
        clock.advance(10.minutes)
        timer.tick()
        assertEquals(5.minutes, timer.remaining)
        assertEquals(1, timer.completedToday)
        timer.start()
        clock.advance(1.minutes)
        assertEquals(4.minutes, timer.remaining)
    }

    @Test
    fun confirmPausedAfterTheFourthPomodoroShowsTheLongBreak() {
        timer.start()
        repeat(6) { completePhase() }
        assertEquals(Phase(WORK, 4), timer.state.phase)
        clock.advance(25.minutes)
        timer.tick()
        timer.confirmPaused()
        assertEquals(TimerState(Phase(LONG_BREAK, 4), TimerStatus.Paused(15.minutes)), timer.state)
    }

    @Test
    fun confirmPausedLeavesAnUnfinishedPhaseUnchanged() {
        timer.confirmPaused()
        assertEquals(TimerState.initial(PhaseDurations.STANDARD), timer.state)
        timer.start()
        timer.confirmPaused()
        assertEquals(Phase(WORK, 1), timer.state.phase)
        assertEquals(true, timer.state.status is TimerStatus.Running)
    }

    @Test
    fun confirmPausedShowsThePomodoroAfterAFinishedBreakStoppedWithItsFullTime() {
        timer.start()
        clock.advance(25.minutes)
        timer.tick()
        timer.confirm()
        clock.advance(5.minutes)
        timer.tick()
        timer.confirmPaused()
        assertEquals(TimerState(Phase(WORK, 2), TimerStatus.Paused(25.minutes)), timer.state)
        clock.advance(10.minutes)
        timer.tick()
        assertEquals(25.minutes, timer.remaining)
        assertEquals(1, timer.completedToday)
    }

    @Test
    fun confirmPausedAfterTheLongBreakShowsTheFirstPomodoroOfTheCycle() {
        timer.start()
        repeat(7) { completePhase() }
        assertEquals(Phase(LONG_BREAK, 4), timer.state.phase)
        clock.advance(15.minutes)
        timer.tick()
        timer.confirmPaused()
        assertEquals(TimerState(Phase(WORK, 1), TimerStatus.Paused(25.minutes)), timer.state)
        assertEquals(4, timer.completedToday)
    }

    @Test
    fun closingTheScreensaverPausesARunningPhase() {
        timer.start()
        clock.advance(7.minutes)
        timer.onDreamStopped()
        assertEquals(TimerStatus.Paused(18.minutes), timer.state.status)
    }

    @Test
    fun theSnapshotOfARunningPhaseIsPausedWithTheTimeItHasLeft() {
        timer.start()
        clock.advance(4.minutes)
        assertEquals(TimerState(Phase(WORK, 1), TimerStatus.Paused(21.minutes)), timer.snapshot())
        assertEquals(TimerStatus.Running(100.minutes, 25.minutes), timer.state.status)
    }

    @Test
    fun skipFromARunningPhaseStartsTheNextOneAtOnceWithItsFullTime() {
        timer.start()
        clock.advance(10.minutes)
        timer.skip()
        assertEquals(TimerState(Phase(SHORT_BREAK, 1), TimerStatus.Running(clock.time, 5.minutes)), timer.state)
        clock.advance(1.minutes)
        assertEquals(4.minutes, timer.remaining)
    }

    @Test
    fun skipFromAPausedPhaseStartsTheNextOneAtOnceWithItsFullTime() {
        timer.start()
        clock.advance(3.minutes)
        timer.pause()
        clock.advance(20.minutes)
        timer.skip()
        assertEquals(TimerState(Phase(SHORT_BREAK, 1), TimerStatus.Running(clock.time, 5.minutes)), timer.state)

        timer.pause()
        timer.skip()
        assertEquals(TimerState(Phase(WORK, 2), TimerStatus.Running(clock.time, 25.minutes)), timer.state)
    }

    @Test
    fun skippedPhasesFollowTheCycleAndTheLongBreakComesAfterTheFourthPomodoroSkippedOrNot() {
        timer.start()
        val seen = mutableListOf(timer.state.phase)
        repeat(8) {
            timer.skip()
            seen += timer.state.phase
        }
        val expected = listOf(
            Phase(WORK, 1),
            Phase(SHORT_BREAK, 1),
            Phase(WORK, 2),
            Phase(SHORT_BREAK, 2),
            Phase(WORK, 3),
            Phase(SHORT_BREAK, 3),
            Phase(WORK, 4),
            Phase(LONG_BREAK, 4),
            Phase(WORK, 1)
        )
        assertEquals(expected, seen)

        // A fourth pomodoro completed after three skipped ones is still followed by the long break.
        repeat(6) { timer.skip() }
        assertEquals(Phase(WORK, 4), timer.state.phase)
        completePhase()
        assertEquals(TimerState(Phase(LONG_BREAK, 4), TimerStatus.Running(clock.time, 15.minutes)), timer.state)
    }

    @Test
    fun aSkippedPomodoroIsNotCountedAsCompleted() {
        timer.start()
        clock.advance(24.minutes + 59.seconds)
        timer.skip()
        assertEquals(DailyCount.NONE, timer.dailyCount)
        assertEquals(0, timer.completedToday)

        timer.skip()
        timer.pause()
        timer.skip()
        assertEquals(Phase(SHORT_BREAK, 2), timer.state.phase)
        assertEquals(0, timer.completedToday)

        timer.skip()
        completePhase()
        assertEquals(1, timer.completedToday)
    }

    @Test
    fun skipLeavesAFinishedPhaseWaitingForTheConfirmation() {
        timer.start()
        clock.advance(26.minutes)
        timer.skip()
        assertEquals(TimerState(Phase(WORK, 1), TimerStatus.Finished), timer.state)
        assertEquals(1, timer.completedToday)
        timer.skip()
        assertEquals(TimerState(Phase(WORK, 1), TimerStatus.Finished), timer.state)
    }

    @Test
    fun restoreStartsFromTheInitialStateWithoutASavedOne() {
        assertEquals(
            TimerState.initial(PhaseDurations.STANDARD),
            PomodoroTimer.restore(null, PhaseDurations.STANDARD)
        )
    }

    @Test
    fun restorePausesARunningPhaseAndKeepsPausedAndFinishedOnes() {
        val d = PhaseDurations.STANDARD
        val paused = TimerState(Phase(WORK, 3), TimerStatus.Paused(12.minutes))
        val finished = TimerState(Phase(LONG_BREAK, 4), TimerStatus.Finished)
        assertEquals(paused, PomodoroTimer.restore(paused, d))
        assertEquals(finished, PomodoroTimer.restore(finished, d))
        assertEquals(
            paused,
            PomodoroTimer.restore(TimerState(Phase(WORK, 3), TimerStatus.Running(1.minutes, 12.minutes)), d)
        )
    }

    @Test
    fun restoreCutsATimeLongerThanThePhaseAndFinishesAPhaseWithNoTimeLeft() {
        val d = PhaseDurations.STANDARD
        assertEquals(
            TimerStatus.Paused(5.minutes),
            PomodoroTimer.restore(TimerState(Phase(SHORT_BREAK, 2), TimerStatus.Paused(9.minutes)), d).status
        )
        assertEquals(
            TimerStatus.Finished,
            PomodoroTimer.restore(TimerState(Phase(SHORT_BREAK, 2), TimerStatus.Paused(Duration.ZERO)), d).status
        )
    }

    @Test
    fun aRestoredStateContinuesTheCycle() {
        val saved = TimerState(Phase(WORK, 4), TimerStatus.Paused(1.minutes))
        val restored = PomodoroTimer.restore(saved, PhaseDurations.STANDARD)
        val resumed = PomodoroTimer(PhaseDurations.STANDARD, clock, restored)
        resumed.start()
        clock.advance(1.minutes)
        resumed.tick()
        resumed.confirm()
        assertEquals(Phase(LONG_BREAK, 4), resumed.state.phase)
        assertEquals(15.minutes, resumed.remaining)
    }
}
