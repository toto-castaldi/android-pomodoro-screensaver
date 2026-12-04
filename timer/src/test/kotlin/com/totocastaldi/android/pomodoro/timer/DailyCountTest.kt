package com.totocastaldi.android.pomodoro.timer

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyCountTest {
    private val rome = ZoneId.of("Europe/Rome")
    private val clock = FakeClock(100.minutes)

    /** A timer whose wall clock reads [start] in Rome now. */
    private fun timer(start: String, initialCount: DailyCount = DailyCount.NONE) = PomodoroTimer(
        PhaseDurations.STANDARD,
        clock,
        calendar = FakeCalendar(clock, Instant.parse(start), rome),
        initialCount = initialCount
    )

    /** Runs the current phase to zero, ticks and confirms the next one. */
    private fun PomodoroTimer.complete() {
        clock.advance(PhaseDurations.STANDARD.of(state.phase.type))
        tick()
        confirm()
    }

    @Test
    fun onlyWorkPhasesArrivedAtZeroCount() {
        // 10:00 in Rome.
        val timer = timer("2026-12-04T09:00:00Z")
        timer.start()
        timer.complete() // work 1
        assertEquals(1, timer.completedToday)
        timer.complete() // short break
        assertEquals(1, timer.completedToday)
        repeat(6) { timer.complete() } // work 2, break, work 3, break, work 4, long break
        assertEquals(4, timer.completedToday)
        assertEquals(DailyCount(LocalDate.of(2026, 12, 4), 4), timer.dailyCount)
    }

    @Test
    fun aPausedOrUnfinishedWorkPhaseDoesNotCount() {
        val timer = timer("2026-12-04T09:00:00Z")
        timer.start()
        clock.advance(24.minutes)
        timer.pause()
        clock.advance(1.minutes)
        timer.tick()
        timer.onDreamStopped()
        assertEquals(0, timer.completedToday)
        timer.start()
        clock.advance(59.seconds)
        timer.tick()
        assertEquals(0, timer.completedToday)
        clock.advance(1.seconds)
        timer.tick()
        assertEquals(1, timer.completedToday)
    }

    @Test
    fun aFinishedPhaseCountsOnceHoweverManyTicks() {
        val timer = timer("2026-12-04T09:00:00Z")
        timer.start()
        clock.advance(26.minutes)
        repeat(5) { timer.tick() }
        timer.pause()
        timer.snapshot()
        assertEquals(1, timer.completedToday)
    }

    @Test
    fun aRestoredFinishedPhaseDoesNotCountAgain() {
        val today = LocalDate.of(2026, 12, 4)
        val restored = PomodoroTimer.restore(
            TimerState(Phase.FIRST, TimerStatus.Finished),
            PhaseDurations.STANDARD
        )
        val timer = PomodoroTimer(
            PhaseDurations.STANDARD,
            clock,
            restored,
            FakeCalendar(clock, Instant.parse("2026-12-04T09:00:00Z"), rome),
            DailyCount(today, 2)
        )
        timer.tick()
        timer.confirm()
        assertEquals(2, timer.completedToday)
    }

    @Test
    fun theCountStartsAgainFromZeroAtLocalMidnightWhileTheScreensaverIsOpen() {
        // 23:00 in Rome: three pomodoros done today.
        val timer = timer("2026-12-04T22:00:00Z", DailyCount(LocalDate.of(2026, 12, 4), 3))
        assertEquals(3, timer.completedToday)
        clock.advance(59.minutes + 59.seconds)
        assertEquals(3, timer.completedToday)
        clock.advance(1.seconds)
        assertEquals(0, timer.completedToday)
    }

    @Test
    fun aPomodoroRunningAcrossMidnightCountsOnTheDayItIsCompleted() {
        // 23:50 in Rome, three pomodoros done today: the next one ends at 00:15.
        val timer = timer("2026-12-04T22:50:00Z", DailyCount(LocalDate.of(2026, 12, 4), 3))
        timer.start()
        clock.advance(25.minutes)
        timer.tick()
        assertEquals(1, timer.completedToday)
        assertEquals(DailyCount(LocalDate.of(2026, 12, 5), 1), timer.dailyCount)
    }

    @Test
    fun aPomodoroCountsOnTheDayItsTimeRanOutEvenIfTheTickComesAfterMidnight() {
        // 23:34:59.900 in Rome: the pomodoro runs out at 23:59:59.900, the tick comes at 00:00:00.100.
        val timer = timer("2026-12-04T22:34:59.900Z", DailyCount(LocalDate.of(2026, 12, 4), 1))
        timer.start()
        clock.advance(25.minutes)
        assertEquals(1, timer.completedToday)
        clock.advance(200.milliseconds)
        timer.tick()
        assertEquals(DailyCount(LocalDate.of(2026, 12, 4), 2), timer.dailyCount)
        assertEquals(0, timer.completedToday)
    }

    @Test
    fun theDayIsTheLocalDateOfTheInjectedTimeZone() {
        // 23:05 UTC on 4 December is already 5 December in Rome.
        val timer = timer("2026-12-04T23:05:00Z")
        timer.start()
        timer.complete()
        assertEquals(DailyCount(LocalDate.of(2026, 12, 5), 1), timer.dailyCount)
    }

    @Test
    fun aCountReadForAnotherDayIsZero() {
        val count = DailyCount(LocalDate.of(2026, 12, 4), 5)
        assertEquals(5, count.on(LocalDate.of(2026, 12, 4)))
        assertEquals(0, count.on(LocalDate.of(2026, 12, 5)))
        assertEquals(DailyCount(LocalDate.of(2026, 12, 5), 1), count.plusOne(LocalDate.of(2026, 12, 5)))
    }
}
