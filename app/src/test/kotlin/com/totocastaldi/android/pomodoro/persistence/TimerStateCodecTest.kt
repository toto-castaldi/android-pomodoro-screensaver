package com.totocastaldi.android.pomodoro.persistence

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.totocastaldi.android.pomodoro.FlashDuration
import com.totocastaldi.android.pomodoro.PomodoroAnimation
import com.totocastaldi.android.pomodoro.timer.DailyCount
import com.totocastaldi.android.pomodoro.timer.Phase
import com.totocastaldi.android.pomodoro.timer.PhaseType
import com.totocastaldi.android.pomodoro.timer.TimerState
import com.totocastaldi.android.pomodoro.timer.TimerStatus
import java.time.LocalDate
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class TimerStateCodecTest {
    private fun roundTrip(state: TimerState) = mutablePreferencesOf().apply { writeTimerState(state) }.readTimerState()

    @Test
    fun pausedAndFinishedStatesAreReadAsWritten() {
        val paused = TimerState(Phase(PhaseType.SHORT_BREAK, 3), TimerStatus.Paused(123_456.milliseconds))
        val finished = TimerState(Phase(PhaseType.LONG_BREAK, 4), TimerStatus.Finished)
        assertEquals(paused, roundTrip(paused))
        assertEquals(finished, roundTrip(finished))
    }

    @Test
    fun aRunningStateIsWrittenAsPaused() {
        val running = TimerState(Phase(PhaseType.WORK, 2), TimerStatus.Running(5.minutes, 20.minutes))
        assertEquals(TimerState(Phase(PhaseType.WORK, 2), TimerStatus.Paused(20.minutes)), roundTrip(running))
    }

    @Test
    fun withoutAValidStateNothingIsRead() {
        assertNull(mutablePreferencesOf().readTimerState())
        val invalid = mutablePreferencesOf().apply {
            writeTimerState(TimerState(Phase.FIRST, TimerStatus.Paused(1.minutes)))
            this[TimerKeys.CYCLE_POSITION] = 9
        }
        assertNull(invalid.readTimerState())
        val unknownType = mutablePreferencesOf().apply {
            writeTimerState(TimerState(Phase.FIRST, TimerStatus.Paused(1.minutes)))
            this[TimerKeys.PHASE_TYPE] = "NAP"
        }
        assertNull(unknownType.readTimerState())
    }

    @Test
    fun theDailyCountIsReadAsWrittenAndNoneWithoutAValidOne() {
        val count = DailyCount(LocalDate.of(2026, 12, 4), 7)
        assertEquals(count, mutablePreferencesOf().apply { writeDailyCount(count) }.readDailyCount())
        assertEquals(DailyCount.NONE, mutablePreferencesOf().readDailyCount())
        val badDate = mutablePreferencesOf().apply {
            writeDailyCount(count)
            this[TimerKeys.COUNT_DATE] = "yesterday"
        }
        assertEquals(DailyCount.NONE, badDate.readDailyCount())
        val negative = mutablePreferencesOf().apply {
            writeDailyCount(count)
            this[TimerKeys.COUNT_VALUE] = -1
        }
        assertEquals(DailyCount.NONE, negative.readDailyCount())
    }

    @Test
    fun theSoundIsOffWithoutASavedChoiceAndReadAsWritten() {
        assertFalse(mutablePreferencesOf().readSoundEnabled())
        assertEquals(true, mutablePreferencesOf().apply { writeSoundEnabled(true) }.readSoundEnabled())
        assertEquals(false, mutablePreferencesOf().apply { writeSoundEnabled(false) }.readSoundEnabled())
    }

    @Test
    fun theAnimationIsRingsWithoutAKnownChoice() {
        assertEquals(PomodoroAnimation.RINGS, mutablePreferencesOf().readAnimation())
        val unknown = mutablePreferencesOf(TimerKeys.ANIMATION to "unknown")
        assertEquals(PomodoroAnimation.RINGS, unknown.readAnimation())
    }

    @Test
    fun everyAnimationIsReadAsWritten() {
        for (animation in PomodoroAnimation.entries) {
            val written = mutablePreferencesOf().apply { writeAnimation(animation) }
            assertEquals(animation, written.readAnimation())
        }
        assertEquals(PomodoroAnimation.entries.size, PomodoroAnimation.entries.distinctBy { it.id }.size)
    }

    @Test
    fun theFlashLastsUntilTheTapWithoutAKnownChoiceAndEveryChoiceIsReadAsWritten() {
        assertEquals(FlashDuration.UNTIL_TAP, mutablePreferencesOf().readFlashDuration())
        val unknown = mutablePreferencesOf(TimerKeys.FLASH_DURATION to "7s")
        assertEquals(FlashDuration.UNTIL_TAP, unknown.readFlashDuration())
        for (duration in FlashDuration.entries) {
            val written = mutablePreferencesOf().apply { writeFlashDuration(duration) }
            assertEquals(duration, written.readFlashDuration())
        }
    }
}
