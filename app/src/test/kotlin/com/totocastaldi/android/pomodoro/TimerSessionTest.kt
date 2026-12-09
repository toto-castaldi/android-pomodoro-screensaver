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
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaDuration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerSessionTest {
    private var now = Duration.ZERO
    private val saved = mutableListOf<TimerState>()
    private val durations = PhaseDurations.STANDARD

    private val savedCounts = mutableListOf<DailyCount>()

    /** The wall clock: 2026-12-04 23:00 in Rome when [now] is zero, moving with it. */
    private val calendar = object : java.time.Clock() {
        private val zone = ZoneId.of("Europe/Rome")

        override fun getZone(): ZoneId = zone

        override fun withZone(zone: ZoneId) = this

        override fun instant(): Instant = Instant.parse("2026-12-04T22:00:00Z").plus(now.toJavaDuration())
    }

    private fun countingSession() = TimerSession(
        durations,
        Clock { now },
        PomodoroTimer.restore(saved.lastOrNull(), durations),
        count = DailyCountSetting(calendar, savedCounts.lastOrNull() ?: DailyCount.NONE) {
            if (it != savedCounts.lastOrNull()) savedCounts += it
        }
    ) {
        if (it != saved.lastOrNull()) saved += it
    }

    private var plays = 0
    private val savedSound = mutableListOf<Boolean>()

    private fun session(
        initial: TimerState = PomodoroTimer.restore(saved.lastOrNull(), durations),
        soundEnabled: Boolean = false,
        flash: FlashDuration = FlashDuration.DEFAULT
    ) = TimerSession(
        durations,
        Clock { now },
        initial,
        AlertSetting(SoundSetting(soundEnabled, { savedSound += it }, { plays++ }), flash)
    ) {
        // As TimerStore, a state equal to the last saved one is not written again.
        if (it != saved.lastOrNull()) saved += it
    }

    @Test
    fun theFirstOpeningShowsTheFirstPomodoroStoppedAt25Minutes() {
        assertEquals(TimerUi(Phase.FIRST, 25.minutes, TimerUi.Status.PAUSED), session().ui)
    }

    @Test
    fun aPomodoroOfTheCycleIsPassedWhenItsTimeIsOverOrItIsSkipped() {
        val session = session()
        session.toggle()
        assertEquals(0, session.ui.phase.passedPomodoros)
        now += 25.minutes
        session.tick()
        assertEquals(TimerUi.Status.FINISHED, session.ui.status)
        assertEquals(1, session.ui.phase.passedPomodoros)
        // Break and transition, second pomodoro, skipped.
        session.confirm()
        session.skip()
        assertEquals(1, session.ui.phase.passedPomodoros)
        session.skip()
        assertEquals(2, session.ui.phase.passedPomodoros)
        repeat(4) { session.skip() }
        assertEquals(PhaseType.LONG_BREAK, session.ui.phase.type)
        assertEquals(4, session.ui.phase.passedPomodoros)
        session.skip()
        assertEquals(0, session.ui.phase.passedPomodoros)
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
        s.onClosed()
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
        assertEquals(TimerUi(Phase(PhaseType.SHORT_BREAK, 1), 5.minutes, TimerUi.Status.FINISHED, 1), s.ui)
        assertEquals(TimerState(Phase.FIRST, TimerStatus.Finished), saved.last())
        now += 1.minutes
        s.onClosed()
        assertEquals(TimerUi.Status.FINISHED, session().ui.status)
        s.confirm()
        assertEquals(
            TimerUi(Phase(PhaseType.SHORT_BREAK, 1), 5.minutes, TimerUi.Status.RUNNING, 1, transition = true),
            s.ui
        )
    }

    @Test
    fun aCompletedPomodoroIsShownAndSavedAndReadAgainAfterReopening() {
        val s = countingSession()
        assertEquals(0, s.ui.completedToday)
        s.toggle()
        now += 25.minutes
        s.tick()
        assertEquals(1, s.ui.completedToday)
        assertEquals(DailyCount(LocalDate.of(2026, 12, 4), 1), savedCounts.last())
        s.onClosed()
        assertEquals(1, countingSession().ui.completedToday)
    }

    @Test
    fun theShownCountStartsAgainFromZeroAtMidnightWhileOpen() {
        val s = countingSession()
        s.toggle()
        now += 25.minutes
        s.tick()
        s.confirm()
        now += 34.minutes + 59.seconds
        s.tick()
        assertEquals(1, s.ui.completedToday)
        now += 1.seconds
        s.tick()
        assertEquals(0, s.ui.completedToday)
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
                TimerUi.Status.RUNNING,
                1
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
        assertEquals(TimerUi(Phase(PhaseType.SHORT_BREAK, 1), 4.minutes + 59.seconds, TimerUi.Status.RUNNING, 1), s.ui)
    }

    @Test
    fun confirmingTheEndOfABreakPlaysTheTransitionWhileThePomodoroAlreadyRuns() {
        val s = confirmedFirstPomodoro()
        now += 5.minutes
        s.tick()
        assertEquals(TimerUi.Status.FINISHED, s.ui.status)
        s.confirm()
        assertEquals(TimerUi(Phase(PhaseType.WORK, 2), 25.minutes, TimerUi.Status.RUNNING, 1, transition = true), s.ui)
        now += TimerSession.TRANSITION_DURATION - 100.milliseconds
        s.tick()
        assertTrue(s.ui.transition)
        now += 100.milliseconds
        s.tick()
        assertEquals(
            TimerUi(Phase(PhaseType.WORK, 2), 25.minutes - TimerSession.TRANSITION_DURATION, TimerUi.Status.RUNNING, 1),
            s.ui
        )
    }

    @Test
    fun aTapDuringTheTransitionOfTheEndOfABreakShowsThePomodoroAtOnce() {
        val s = session(finishedBreak)
        s.confirm()
        assertTrue(s.ui.transition)
        now += 1.seconds
        s.confirm()
        assertEquals(TimerUi(Phase(PhaseType.WORK, 2), 24.minutes + 59.seconds, TimerUi.Status.RUNNING), s.ui)
    }

    @Test
    fun confirmingTheEndOfABreakLeavesTheChoiceOfTheAnimationsUnchanged() {
        val shown = mutableListOf<PomodoroAnimation>()
        val choice = AnimationChoice(
            PomodoroAnimation.entries.toSet(),
            PomodoroAnimation.WATER,
            kotlin.random.Random(1)
        ) { shown += it }
        for (flash in listOf(FlashDuration.UNTIL_TAP, FlashDuration.SECONDS_5)) {
            val alert = AlertSetting(flash = flash, animation = choice)
            val s = TimerSession(durations, Clock { now }, finishedBreak, alert) {}
            s.tick()
            if (flash == FlashDuration.UNTIL_TAP) s.confirm() else now += 5.seconds
            s.tick()
            assertTrue(s.ui.transition)
            assertEquals(PomodoroAnimation.WATER, s.animation)
        }
        assertEquals(emptyList<PomodoroAnimation>(), shown)
    }

    @Test
    fun closingTheScreensaverEndsTheTransition() {
        val s = confirmedFirstPomodoro()
        now += 1.seconds
        s.onClosed()
        assertEquals(TimerUi(Phase(PhaseType.SHORT_BREAK, 1), 4.minutes + 59.seconds, TimerUi.Status.PAUSED, 1), s.ui)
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
        s.onClosed()
        assertEquals(TimerUi.Status.FINISHED, s.ui.status)
        assertEquals(0, plays)
    }

    @Test
    fun skipStartsTheNextPhaseWithoutSoundAnimationOrCountAndSavesIt() {
        val s = session(soundEnabled = true)
        s.toggle()
        now += 10.minutes
        s.skip()
        assertEquals(TimerUi(Phase(PhaseType.SHORT_BREAK, 1), 5.minutes, TimerUi.Status.RUNNING), s.ui)
        assertEquals(TimerState(Phase(PhaseType.SHORT_BREAK, 1), TimerStatus.Paused(5.minutes)), saved.last())

        s.toggle()
        s.skip()
        assertEquals(TimerUi(Phase(PhaseType.WORK, 2), 25.minutes, TimerUi.Status.RUNNING), s.ui)
        assertEquals(0, plays)
    }

    @Test
    fun aSkippedPomodoroIsNotShownInTheDailyCount() {
        val s = countingSession()
        s.toggle()
        now += 24.minutes
        s.skip()
        assertEquals(0, s.ui.completedToday)
        assertFalse(s.ui.transition)
        assertEquals(DailyCount.NONE, savedCounts.lastOrNull() ?: DailyCount.NONE)
    }

    private val timed = FlashDuration.entries.filter { it.limit != null }

    private val finishedWork = TimerState(Phase.FIRST, TimerStatus.Finished)

    private val finishedBreak = TimerState(Phase(PhaseType.SHORT_BREAK, 1), TimerStatus.Finished)

    @Test
    fun withoutAChosenTimeTheFlashLastsUntilTheTap() {
        val s = session()
        s.toggle()
        assertFalse(s.ui.flashing)
        now += 25.minutes
        s.tick()
        now += 3.hours
        s.tick()
        assertTrue(s.ui.flashing)
        s.confirm()
        assertFalse(s.ui.flashing)
    }

    @Test
    fun afterTheChosenTimeAPomodoroIsConfirmedByItselfAndTheBreakIsShownStopped() {
        for (flash in timed) {
            saved.clear()
            now = Duration.ZERO
            val s = session(flash = flash)
            s.toggle()
            now += 25.minutes
            s.tick()
            assertTrue(s.ui.flashing)
            now += flash.limit!! - 1.milliseconds
            s.tick()
            assertTrue(s.ui.flashing)
            assertEquals(TimerUi.Status.FINISHED, s.ui.status)
            now += 1.milliseconds
            s.tick()
            assertEquals(
                TimerUi(Phase(PhaseType.SHORT_BREAK, 1), 5.minutes, TimerUi.Status.PAUSED, 1, transition = true),
                s.ui
            )
            assertEquals(TimerState(Phase(PhaseType.SHORT_BREAK, 1), TimerStatus.Paused(5.minutes)), saved.last())
            now += TimerSession.TRANSITION_DURATION
            s.tick()
            assertEquals(TimerUi(Phase(PhaseType.SHORT_BREAK, 1), 5.minutes, TimerUi.Status.PAUSED, 1), s.ui)
            now += 2.hours
            s.tick()
            assertEquals(TimerUi(Phase(PhaseType.SHORT_BREAK, 1), 5.minutes, TimerUi.Status.PAUSED, 1), s.ui)
            s.toggle()
            now += 1.minutes
            s.tick()
            assertEquals(TimerUi(Phase(PhaseType.SHORT_BREAK, 1), 4.minutes, TimerUi.Status.RUNNING, 1), s.ui)
        }
    }

    @Test
    fun theAutomaticConfirmationPlaysNoSoundAndPicksTheAnimationAsATap() {
        val shown = mutableListOf<PomodoroAnimation>()
        val choice = AnimationChoice(
            PomodoroAnimation.entries.toSet(),
            PomodoroAnimation.RINGS,
            kotlin.random.Random(1)
        ) { shown += it }
        val s = TimerSession(
            durations,
            Clock { now },
            TimerState(Phase.FIRST, TimerStatus.Paused(1.seconds)),
            AlertSetting(SoundSetting(true, {}, { plays++ }), FlashDuration.SECONDS_5, choice)
        ) {}
        s.toggle()
        now += 1.seconds
        s.tick()
        assertEquals(1, plays)
        now += 5.seconds
        s.tick()
        assertTrue(s.ui.transition)
        assertFalse(s.ui.flashing)
        assertEquals(1, plays)
        assertEquals(listOf(s.animation), shown)
        assertTrue(s.animation != PomodoroAnimation.RINGS)
    }

    @Test
    fun aTapDuringTheAutomaticTransitionShowsTheBreakWithoutStartingIt() {
        val s = session(TimerState(Phase(PhaseType.WORK, 4), TimerStatus.Finished), flash = FlashDuration.SECONDS_60)
        s.tick()
        now += 60.seconds
        s.tick()
        assertTrue(s.ui.transition)
        now += 1.seconds
        s.confirm()
        assertEquals(TimerUi(Phase(PhaseType.LONG_BREAK, 4), 15.minutes, TimerUi.Status.PAUSED), s.ui)
        now += 1.minutes
        s.tick()
        assertEquals(15.minutes, s.ui.remaining)
    }

    @Test
    fun theAutomaticConfirmationCountsThePomodoroOnce() {
        val s = TimerSession(
            durations,
            Clock { now },
            TimerState(Phase.FIRST, TimerStatus.Paused(1.seconds)),
            AlertSetting(flash = FlashDuration.SECONDS_5),
            DailyCountSetting(calendar) { savedCounts += it }
        ) {}
        s.toggle()
        now += 1.seconds
        s.tick()
        now += 5.seconds
        s.tick()
        now += 10.seconds
        s.confirm()
        s.tick()
        assertEquals(1, s.ui.completedToday)
        assertEquals(1, savedCounts.last().on(LocalDate.of(2026, 12, 4)))
    }

    @Test
    fun closingAfterTheAutomaticConfirmationReopensOnTheStoppedBreak() {
        val first = session(finishedWork, flash = FlashDuration.SECONDS_5)
        first.tick()
        now += 5.seconds
        first.tick()
        now += 1.seconds
        first.onClosed()
        val reopened = session(flash = FlashDuration.SECONDS_5)
        assertEquals(TimerUi(Phase(PhaseType.SHORT_BREAK, 1), 5.minutes, TimerUi.Status.PAUSED), reopened.ui)
    }

    @Test
    fun afterTheChosenTimeABreakIsConfirmedByItselfAndThePomodoroIsShownStopped() {
        for (flash in timed) {
            for (breakPhase in listOf(Phase(PhaseType.SHORT_BREAK, 1), Phase(PhaseType.LONG_BREAK, 4))) {
                val next = if (breakPhase.type == PhaseType.LONG_BREAK) Phase.FIRST else Phase(PhaseType.WORK, 2)
                saved.clear()
                val s = session(TimerState(breakPhase, TimerStatus.Finished), flash = flash)
                s.tick()
                assertTrue(s.ui.flashing)
                now += flash.limit!! - 1.milliseconds
                s.tick()
                assertTrue(s.ui.flashing)
                now += 1.milliseconds
                s.tick()
                assertEquals(TimerUi(next, 25.minutes, TimerUi.Status.PAUSED, transition = true), s.ui)
                assertEquals(TimerState(next, TimerStatus.Paused(25.minutes)), saved.last())
                now += TimerSession.TRANSITION_DURATION
                s.tick()
                assertEquals(TimerUi(next, 25.minutes, TimerUi.Status.PAUSED), s.ui)
                now += 2.hours
                s.tick()
                assertEquals(25.minutes, s.ui.remaining)
                s.toggle()
                now += 1.minutes
                s.tick()
                assertEquals(TimerUi(next, 24.minutes, TimerUi.Status.RUNNING), s.ui)
            }
        }
    }

    @Test
    fun aTapDuringTheAutomaticTransitionShowsThePomodoroWithoutStartingIt() {
        val s = session(finishedBreak, flash = FlashDuration.SECONDS_30)
        s.tick()
        now += 30.seconds
        s.tick()
        assertTrue(s.ui.transition)
        now += 1.seconds
        s.confirm()
        assertEquals(TimerUi(Phase(PhaseType.WORK, 2), 25.minutes, TimerUi.Status.PAUSED), s.ui)
    }

    @Test
    fun closingAfterTheAutomaticConfirmationOfABreakReopensOnTheStoppedPomodoroWithTheSameCount() {
        val first = TimerSession(
            durations,
            Clock { now },
            finishedBreak,
            AlertSetting(flash = FlashDuration.SECONDS_5),
            DailyCountSetting(calendar, DailyCount.NONE.plusOne(LocalDate.of(2026, 12, 4))) { savedCounts += it }
        ) { saved += it }
        first.tick()
        now += 5.seconds
        first.tick()
        now += 1.seconds
        first.onClosed()
        assertEquals(1, first.ui.completedToday)
        assertTrue(savedCounts.all { it.on(LocalDate.of(2026, 12, 4)) == 1 })
        val reopened = session(flash = FlashDuration.SECONDS_5)
        assertEquals(TimerUi(Phase(PhaseType.WORK, 2), 25.minutes, TimerUi.Status.PAUSED), reopened.ui)
    }

    @Test
    fun untilTheTapTheEndOfABreakWaitsForTheTap() {
        val s = session(finishedBreak)
        s.tick()
        now += 2.hours
        s.tick()
        assertEquals(TimerUi(Phase(PhaseType.WORK, 2), 25.minutes, TimerUi.Status.FINISHED), s.ui)
        assertEquals(finishedBreak, saved.last())
    }

    @Test
    fun aTapBeforeTheChosenTimeConfirmsAsAlways() {
        val s = session(flash = FlashDuration.SECONDS_30)
        s.toggle()
        now += 25.minutes
        s.tick()
        now += 10.seconds
        s.confirm()
        assertEquals(TimerUi.Status.RUNNING, s.ui.status)
        assertTrue(s.ui.transition)
    }

    @Test
    fun reopeningOnAFinishedPhaseFlashesForTheWholeTimeFromTheFirstTick() {
        for (initial in listOf(finishedWork, finishedBreak)) {
            saved.clear()
            val first = session(initial, flash = FlashDuration.SECONDS_5)
            first.tick()
            now += 5.seconds - 1.milliseconds
            first.tick()
            assertTrue(first.ui.flashing)
            first.onClosed()
            assertEquals(initial, saved.last())
            val reopened = session(flash = FlashDuration.SECONDS_5)
            assertTrue(reopened.ui.flashing)
            // The time before the screensaver starts does not count.
            now += 10.seconds
            reopened.tick()
            now += 5.seconds - 1.milliseconds
            reopened.tick()
            assertTrue(reopened.ui.flashing)
            now += 1.milliseconds
            reopened.tick()
            assertFalse(reopened.ui.flashing)
        }
    }
}
