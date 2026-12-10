package com.totocastaldi.android.pomodoro.timer

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A new local day starts the cycle again from its first pomodoro (REQ-TIMER-005). */
class NewDayTest {
    private val rome = ZoneId.of("Europe/Rome")
    private val clock = FakeClock(100.minutes)
    private val durations = PhaseDurations.STANDARD
    private val december4 = LocalDate.of(2026, 12, 4)
    private val firstPomodoro = TimerState(Phase.FIRST, TimerStatus.Paused(25.minutes))

    /** A timer whose wall clock reads [start] in Rome now. */
    private fun timer(
        start: String,
        initial: TimerState = TimerState.initial(durations),
        lastActiveDay: LocalDate? = null,
        count: DailyCount = DailyCount.NONE
    ) = PomodoroTimer(
        durations,
        clock,
        PomodoroTimer.restore(initial, durations),
        FakeCalendar(clock, Instant.parse(start), rome),
        count,
        lastActiveDay
    )

    @Test
    fun aPausedPhaseOfAnEarlierDayOpensOnTheFirstPomodoro() {
        // 08:00 in Rome on 5 December; the third pomodoro was paused on 4 December.
        val saved = TimerState(Phase(PhaseType.WORK, 3), TimerStatus.Paused(12.minutes))
        val timer = timer("2026-12-05T07:00:00Z", saved, december4)
        assertEquals(firstPomodoro, timer.state)
        assertEquals(25.minutes, timer.remaining)
        assertEquals(LocalDate.of(2026, 12, 5), timer.lastActiveDay)
    }

    @Test
    fun aFinishedPhaseOfAnEarlierDayOpensOnTheFirstPomodoro() {
        val saved = TimerState(Phase(PhaseType.SHORT_BREAK, 2), TimerStatus.Finished)
        val timer = timer("2026-12-05T07:00:00Z", saved, december4)
        assertEquals(firstPomodoro, timer.state)
    }

    @Test
    fun onTheSameDayThePhaseAndTimeAreKept() {
        val saved = TimerState(Phase(PhaseType.WORK, 3), TimerStatus.Paused(12.minutes))
        // 23:30 in Rome on 4 December.
        val timer = timer("2026-12-04T22:30:00Z", saved, december4)
        assertEquals(saved, timer.state)
        val finished = TimerState(Phase(PhaseType.LONG_BREAK, 4), TimerStatus.Finished)
        assertEquals(finished, timer("2026-12-04T22:30:00Z", finished, december4).state)
    }

    @Test
    fun aStateSavedWithoutTheDayKeepsItsPhaseAndTime() {
        val saved = TimerState(Phase(PhaseType.WORK, 3), TimerStatus.Paused(12.minutes))
        val timer = timer("2026-12-05T07:00:00Z", saved, lastActiveDay = null)
        assertEquals(saved, timer.state)
        assertEquals(LocalDate.of(2026, 12, 5), timer.lastActiveDay)
    }

    @Test
    fun aPausedPhaseGoesBackToTheFirstPomodoroAtLocalMidnight() {
        // 23:50 in Rome: the second pomodoro paused with 10 minutes left.
        val timer = timer("2026-12-04T22:50:00Z", TimerState(Phase(PhaseType.WORK, 2), TimerStatus.Paused(10.minutes)))
        assertEquals(december4, timer.lastActiveDay)
        clock.advance(9.minutes)
        timer.tick()
        assertEquals(Phase(PhaseType.WORK, 2), timer.state.phase)
        clock.advance(1.minutes)
        assertTrue(timer.startNewDay())
        assertEquals(firstPomodoro, timer.state)
        assertFalse(timer.startNewDay())
    }

    @Test
    fun aFinishedPhaseWaitingAtMidnightGoesBackToTheFirstPomodoro() {
        // 23:30 in Rome: the third pomodoro runs out at 23:55 and waits for the confirmation.
        val timer = timer("2026-12-04T22:30:00Z", TimerState(Phase(PhaseType.WORK, 3), TimerStatus.Paused(25.minutes)))
        timer.start()
        clock.advance(25.minutes)
        timer.tick()
        assertEquals(TimerStatus.Finished, timer.state.status)
        clock.advance(5.minutes)
        timer.tick()
        assertEquals(firstPomodoro, timer.state)
    }

    @Test
    fun aPhaseRunningAcrossMidnightEndsNormallyAndTheCycleGoesOn() {
        // 23:50 in Rome: the third pomodoro ends at 00:15.
        val timer = timer(
            "2026-12-04T22:50:00Z",
            TimerState(Phase(PhaseType.WORK, 3), TimerStatus.Paused(25.minutes)),
            count = DailyCount(december4, 2)
        )
        timer.start()
        clock.advance(20.minutes)
        timer.tick()
        assertEquals(Phase(PhaseType.WORK, 3), timer.state.phase)
        assertEquals(5.minutes, timer.remaining)
        clock.advance(5.minutes)
        timer.tick()
        assertEquals(TimerState(Phase(PhaseType.WORK, 3), TimerStatus.Finished), timer.state)
        assertEquals(DailyCount(LocalDate.of(2026, 12, 5), 1), timer.dailyCount)
        clock.advance(1.minutes)
        timer.tick()
        timer.confirm()
        assertEquals(Phase(PhaseType.SHORT_BREAK, 3), timer.state.phase)
        assertTrue(timer.state.status is TimerStatus.Running)
    }

    @Test
    fun aPhaseRunningAcrossMidnightAndPausedAfterItIsKept() {
        val timer = timer("2026-12-04T22:50:00Z", TimerState(Phase(PhaseType.WORK, 2), TimerStatus.Paused(25.minutes)))
        timer.start()
        clock.advance(15.minutes)
        timer.pause()
        assertEquals(TimerState(Phase(PhaseType.WORK, 2), TimerStatus.Paused(10.minutes)), timer.state)
        assertEquals(LocalDate.of(2026, 12, 5), timer.lastActiveDay)
    }

    @Test
    fun theCommandsUpdateTheDayOfTheLastActivity() {
        // The saved day of the last activity is 6 December (the phone's date was moved back): on 5 December each
        // command makes 5 December the day of the last activity.
        val day5 = LocalDate.of(2026, 12, 5)
        val day6 = LocalDate.of(2026, 12, 6)
        val work = TimerState(Phase(PhaseType.WORK, 2), TimerStatus.Paused(25.minutes))
        val finished = TimerState(Phase(PhaseType.WORK, 2), TimerStatus.Finished)
        val commands: List<Pair<TimerState, PomodoroTimer.() -> Unit>> = listOf(
            work to { start() },
            work to { pause() },
            work to { skip() },
            finished to { confirm() }
        )
        commands.forEach { (initial, command) ->
            // 22:00 in Rome on 5 December.
            val timer = timer("2026-12-05T21:00:00Z", initial, day6)
            assertEquals(day6, timer.lastActiveDay)
            timer.command()
            assertEquals(day5, timer.lastActiveDay)
        }
        // A pause on 5 December: the local midnight starts a new cycle.
        val paused = timer("2026-12-05T21:00:00Z", work, day6)
        paused.pause()
        clock.advance(2.hours)
        paused.tick()
        assertEquals(firstPomodoro, paused.state)
    }

    @Test
    fun theFirstPomodoroOfANewDayKeepsTheDailyCount() {
        val saved = TimerState(Phase(PhaseType.SHORT_BREAK, 3), TimerStatus.Paused(2.minutes))
        val count = DailyCount(december4, 3)
        val timer = timer("2026-12-05T07:00:00Z", saved, december4, count)
        assertEquals(firstPomodoro, timer.state)
        assertEquals(count, timer.dailyCount)
        assertEquals(0, timer.completedToday)
        // On the same day as the count, going back to the first pomodoro leaves it unchanged too.
        val sameDay = timer("2026-12-04T09:00:00Z", saved, LocalDate.of(2026, 12, 3), count)
        assertEquals(firstPomodoro, sameDay.state)
        assertEquals(3, sameDay.completedToday)
    }
}
