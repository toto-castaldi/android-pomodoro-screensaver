package com.totocastaldi.android.pomodoro

import com.totocastaldi.android.pomodoro.timer.Clock
import com.totocastaldi.android.pomodoro.timer.DailyCount
import com.totocastaldi.android.pomodoro.timer.Phase
import com.totocastaldi.android.pomodoro.timer.PhaseDurations
import com.totocastaldi.android.pomodoro.timer.PhaseType
import com.totocastaldi.android.pomodoro.timer.PomodoroTimer
import com.totocastaldi.android.pomodoro.timer.TimerState
import com.totocastaldi.android.pomodoro.timer.TimerStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaDuration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A new local day starts the cycle again from its first pomodoro, at the opening and at midnight (REQ-TIMER-005). */
class NewDaySessionTest {
    private var now = Duration.ZERO
    private val durations = PhaseDurations.STANDARD
    private val saved = mutableListOf<TimerState>()
    private val savedCounts = mutableListOf<DailyCount>()
    private var plays = 0

    /** The wall clock: 2026-12-04 23:00 in Rome when [now] is zero, moving with it. */
    private val calendar = object : java.time.Clock() {
        private val zone = ZoneId.of("Europe/Rome")

        override fun getZone(): ZoneId = zone

        override fun withZone(zone: ZoneId) = this

        override fun instant(): Instant = Instant.parse("2026-12-04T22:00:00Z").plus(now.toJavaDuration())
    }

    private val savedDays = mutableListOf<LocalDate>()

    /** A session on the wall clock of [calendar], 23:00 in Rome on 4 December when [now] is zero (REQ-TIMER-005). */
    private fun dailySession(
        initial: TimerState = PomodoroTimer.restore(saved.lastOrNull(), durations),
        flash: FlashDuration = FlashDuration.DEFAULT,
        soundEnabled: Boolean = false
    ) = TimerSession(
        durations,
        Clock { now },
        initial,
        AlertSetting(SoundSetting(soundEnabled, play = { plays++ }), flash),
        DailyCountSetting(
            calendar,
            savedCounts.lastOrNull() ?: DailyCount.NONE,
            savedDays.lastOrNull(),
            { if (it != savedDays.lastOrNull()) savedDays += it }
        ) {
            if (it != savedCounts.lastOrNull()) savedCounts += it
        }
    ) {
        if (it != saved.lastOrNull()) saved += it
    }

    private val firstPomodoroUi = TimerUi(Phase.FIRST, 25.minutes, TimerUi.Status.PAUSED)

    @Test
    fun atMidnightAPausedTimerGoesBackToTheFirstPomodoroAndSavesIt() {
        val s = dailySession(TimerState(Phase(PhaseType.WORK, 3), TimerStatus.Paused(10.minutes)))
        s.tick()
        assertEquals(LocalDate.of(2026, 12, 4), savedDays.last())
        now += 1.hours - 1.seconds
        s.tick()
        assertEquals(TimerUi(Phase(PhaseType.WORK, 3), 10.minutes, TimerUi.Status.PAUSED), s.ui)
        now += 1.seconds
        s.tick()
        assertEquals(firstPomodoroUi, s.ui)
        assertEquals(TimerState(Phase.FIRST, TimerStatus.Paused(25.minutes)), saved.last())
        assertEquals(LocalDate.of(2026, 12, 5), savedDays.last())
    }

    @Test
    fun atMidnightTheFlashOfAFinishedPhaseStopsAndTheCycleStartsAgain() {
        // The second pomodoro runs out at 23:50 and flashes until the tap; the sound played once.
        val s = dailySession(TimerState(Phase(PhaseType.WORK, 2), TimerStatus.Paused(25.minutes)), soundEnabled = true)
        now += 25.minutes
        s.toggle()
        now += 25.minutes
        s.tick()
        assertTrue(s.ui.flashing)
        assertEquals(1, s.ui.completedToday)
        now += 10.minutes
        s.tick()
        assertEquals(firstPomodoroUi, s.ui)
        assertFalse(s.ui.flashing)
        assertEquals(1, plays)
        // The count is the one of the new day, the pomodoro of 4 December is still saved.
        assertEquals(DailyCount(LocalDate.of(2026, 12, 4), 1), savedCounts.last())
        // A tap after midnight starts nothing.
        s.confirm()
        assertEquals(firstPomodoroUi, s.ui)
    }

    @Test
    fun atMidnightTheTransitionAfterATimedFlashEnds() {
        // The break runs out at 23:59:55 and is confirmed by itself 5 seconds later, at midnight.
        val s =
            dailySession(
                TimerState(Phase(PhaseType.SHORT_BREAK, 2), TimerStatus.Paused(5.minutes)),
                FlashDuration.SECONDS_5
            )
        now += 54.minutes + 55.seconds
        s.toggle()
        now += 5.minutes
        s.tick()
        assertTrue(s.ui.flashing)
        now += 5.seconds
        s.tick()
        assertEquals(firstPomodoroUi, s.ui)
        assertFalse(s.ui.transition)
    }

    @Test
    fun aPhaseRunningAtMidnightGoesOnAndTheCycleContinues() {
        val s = dailySession(TimerState(Phase(PhaseType.WORK, 3), TimerStatus.Paused(25.minutes)))
        now += 50.minutes
        s.toggle()
        now += 20.minutes
        s.tick()
        assertEquals(TimerUi(Phase(PhaseType.WORK, 3), 5.minutes, TimerUi.Status.RUNNING), s.ui)
        now += 5.minutes
        s.tick()
        assertEquals(TimerUi(Phase(PhaseType.SHORT_BREAK, 3), 5.minutes, TimerUi.Status.FINISHED, 1), s.ui)
        s.confirm()
        assertEquals(Phase(PhaseType.SHORT_BREAK, 3), s.ui.phase)
        assertEquals(TimerUi.Status.RUNNING, s.ui.status)
    }

    @Test
    fun reopeningOnALaterDayShowsTheFirstPomodoroWithTheSameCount() {
        val first = dailySession(TimerState(Phase(PhaseType.WORK, 2), TimerStatus.Paused(25.minutes)))
        now += 30.minutes
        first.toggle()
        now += 25.minutes
        first.tick()
        first.confirm()
        now += 1.minutes
        first.onClosed()
        assertEquals(TimerState(Phase(PhaseType.SHORT_BREAK, 2), TimerStatus.Paused(4.minutes)), saved.last())
        // Reopened at 00:30 on 5 December.
        now += 1.hours
        val reopened = dailySession()
        assertEquals(firstPomodoroUi, reopened.ui)
        assertEquals(DailyCount(LocalDate.of(2026, 12, 4), 1), savedCounts.last())
        assertEquals(0, reopened.ui.completedToday)
    }

    @Test
    fun reopeningOnTheSameDayKeepsThePhaseAndTime() {
        val first = dailySession(TimerState(Phase(PhaseType.WORK, 2), TimerStatus.Paused(25.minutes)))
        first.toggle()
        now += 10.minutes
        first.onClosed()
        now += 30.minutes
        assertEquals(TimerUi(Phase(PhaseType.WORK, 2), 15.minutes, TimerUi.Status.PAUSED), dailySession().ui)
    }

    @Test
    fun aStateSavedWithoutTheDayReopensAsBefore() {
        now += 2.hours
        val reopened = dailySession(TimerState(Phase(PhaseType.SHORT_BREAK, 3), TimerStatus.Finished))
        assertEquals(TimerUi(Phase(PhaseType.WORK, 4), 25.minutes, TimerUi.Status.FINISHED), reopened.ui)
        reopened.tick()
        assertEquals(LocalDate.of(2026, 12, 5), savedDays.last())
    }
}
