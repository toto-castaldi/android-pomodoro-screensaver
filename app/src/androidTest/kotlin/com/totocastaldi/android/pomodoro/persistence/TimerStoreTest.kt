package com.totocastaldi.android.pomodoro.persistence

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.totocastaldi.android.pomodoro.DailyCountSetting
import com.totocastaldi.android.pomodoro.FlashDuration
import com.totocastaldi.android.pomodoro.PomodoroAnimation
import com.totocastaldi.android.pomodoro.TimerSession
import com.totocastaldi.android.pomodoro.TimerUi
import com.totocastaldi.android.pomodoro.timer.Clock
import com.totocastaldi.android.pomodoro.timer.DailyCount
import com.totocastaldi.android.pomodoro.timer.Phase
import com.totocastaldi.android.pomodoro.timer.PhaseDurations
import com.totocastaldi.android.pomodoro.timer.PhaseType
import com.totocastaldi.android.pomodoro.timer.PomodoroTimer
import com.totocastaldi.android.pomodoro.timer.TimerState
import com.totocastaldi.android.pomodoro.timer.TimerStatus
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The timer state, the daily count and the choice of the sound on disk (REQ-TIMER-002, REQ-TIMER-004,
 * REQ-ALERT-002), in a test file of its own,
 * not in the app's one.
 */
@RunWith(AndroidJUnit4::class)
class TimerStoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "timer-store-test-${UUID.randomUUID()}"
    private val file: File = context.preferencesDataStoreFile(name)

    /** A store on [file] with its own scopes, as a new process would open it. */
    private inner class OpenStore {
        val dataStoreJob = SupervisorJob()
        val writeJob = SupervisorJob()
        val store = TimerStore(
            PreferenceDataStoreFactory.create(scope = CoroutineScope(dataStoreJob + Dispatchers.IO)) { file },
            CoroutineScope(writeJob + Dispatchers.IO)
        )

        /** Waits for the writes, then closes the DataStore, so the file can be opened again. */
        fun close() = runBlocking {
            writeJob.children.toList().forEach { it.join() }
            dataStoreJob.cancelAndJoin()
        }
    }

    @After
    fun deleteFile() {
        file.delete()
    }

    @Test
    fun withoutASavedStateNothingIsRead() {
        val open = OpenStore()
        assertNull(runBlocking { open.store.load() })
        open.close()
    }

    @Test
    fun theSavedStateIsReadAgainByANewStore() {
        val states = listOf(
            TimerState(Phase(PhaseType.WORK, 3), TimerStatus.Paused(12.minutes + 34.seconds)),
            TimerState(Phase(PhaseType.LONG_BREAK, 4), TimerStatus.Finished)
        )
        for (state in states) {
            val first = OpenStore()
            first.store.save(TimerState(Phase.FIRST, TimerStatus.Paused(1.minutes)))
            first.store.save(state)
            first.close()
            val second = OpenStore()
            assertEquals(state, runBlocking { second.store.load() })
            second.close()
        }
    }

    @Test
    fun aPhaseRunningWhenTheScreensaverClosesIsPausedWithTheSameTimeAfterReopening() {
        var now = 10.minutes
        val durations = PhaseDurations.STANDARD
        val first = OpenStore()
        val initial = PomodoroTimer.restore(null, durations)
        val session = TimerSession(durations, Clock { now }, initial, save = first.store::save)
        session.toggle()
        now += 3.minutes
        session.tick()
        session.onClosed()
        first.close()

        now += 5.minutes
        val second = OpenStore()
        val restored = PomodoroTimer.restore(runBlocking { second.store.load() }, durations)
        second.close()
        assertEquals(TimerState(Phase.FIRST, TimerStatus.Paused(22.minutes)), restored)
    }

    @Test
    fun theDailyCountIsNoneAtFirstAndReadAgainByANewStore() {
        val first = OpenStore()
        assertEquals(DailyCount.NONE, runBlocking { first.store.loadDailyCount() })
        val count = DailyCount(LocalDate.now(), 3)
        first.store.saveDailyCount(count)
        first.store.save(TimerState(Phase.FIRST, TimerStatus.Finished))
        first.close()
        val second = OpenStore()
        assertEquals(count, runBlocking { second.store.loadDailyCount() })
        assertEquals(TimerState(Phase.FIRST, TimerStatus.Finished), runBlocking { second.store.load() })
        second.close()
    }

    @Test
    fun theSoundIsOffAtFirstAndItsChoiceIsReadAgainByANewStore() {
        val first = OpenStore()
        assertFalse(runBlocking { first.store.loadSoundEnabled() })
        first.store.save(TimerState(Phase.FIRST, TimerStatus.Paused(1.minutes)))
        first.store.saveSoundEnabled(true)
        first.close()
        val second = OpenStore()
        assertEquals(true, runBlocking { second.store.loadSoundEnabled() })
        assertEquals(TimerState(Phase.FIRST, TimerStatus.Paused(1.minutes)), runBlocking { second.store.load() })
        second.close()
    }

    @Test
    fun onlyRingsIsSelectedAtFirstAndTheSelectionAndTheLastShownAreReadAgainByANewStore() {
        val first = OpenStore()
        assertEquals(setOf(PomodoroAnimation.RINGS), runBlocking { first.store.animations.first() })
        assertNull(runBlocking { first.store.lastAnimation.first() })
        first.store.toggleAnimation(PomodoroAnimation.RINGS)
        first.store.toggleAnimation(PomodoroAnimation.WATER)
        first.store.saveLastAnimation(PomodoroAnimation.WATER)
        first.close()
        val second = OpenStore()
        val both = setOf(PomodoroAnimation.RINGS, PomodoroAnimation.WATER)
        assertEquals(both, runBlocking { second.store.animations.first() })
        assertEquals(PomodoroAnimation.WATER, runBlocking { second.store.lastAnimation.first() })
        second.close()
    }

    @Test
    fun theFlashLastsUntilTheTapAtFirstAndItsChoiceIsReadAgainByANewStore() {
        val first = OpenStore()
        assertEquals(FlashDuration.UNTIL_TAP, runBlocking { first.store.loadFlashDuration() })
        first.store.saveFlashDuration(FlashDuration.SECONDS_30)
        first.close()
        val second = OpenStore()
        assertEquals(FlashDuration.SECONDS_30, runBlocking { second.store.loadFlashDuration() })
        second.close()
    }

    @Test
    fun onALaterDayTheReopenedTimerStartsFromTheFirstPomodoro() {
        // REQ-TIMER-005: 23:00 in Rome on 4 December, then 08:00 on 5 December after the process was killed.
        val durations = PhaseDurations.STANDARD
        val zone = ZoneId.of("Europe/Rome")
        val first = OpenStore()
        assertNull(runBlocking { first.store.loadLastActiveDay() })
        val day4 = java.time.Clock.fixed(Instant.parse("2026-12-04T22:00:00Z"), zone)
        val count =
            DailyCountSetting(day4, DailyCount(LocalDate.of(2026, 12, 4), 2), null, first.store::saveLastActiveDay)
        val session = TimerSession(
            durations,
            Clock { 0.minutes },
            TimerState(Phase(PhaseType.WORK, 3), TimerStatus.Paused(12.minutes)),
            count = count,
            save = first.store::save
        )
        session.onClosed()
        first.close()

        val second = OpenStore()
        assertEquals(LocalDate.of(2026, 12, 4), runBlocking { second.store.loadLastActiveDay() })
        val saved = runBlocking { second.store.load() }
        assertEquals(TimerState(Phase(PhaseType.WORK, 3), TimerStatus.Paused(12.minutes)), saved)
        val day5 = java.time.Clock.fixed(Instant.parse("2026-12-05T07:00:00Z"), zone)
        val sameDay = TimerSession(
            durations,
            Clock { 0.minutes },
            PomodoroTimer.restore(saved, durations),
            count = DailyCountSetting(day4, lastActiveDay = LocalDate.of(2026, 12, 4))
        ) {}
        assertEquals(Phase(PhaseType.WORK, 3), sameDay.ui.phase)
        val reopened = TimerSession(
            durations,
            Clock { 0.minutes },
            PomodoroTimer.restore(saved, durations),
            count = DailyCountSetting(day5, lastActiveDay = runBlocking { second.store.loadLastActiveDay() }),
            save = second.store::save
        )
        assertEquals(Phase.FIRST, reopened.ui.phase)
        assertEquals(25.minutes, reopened.ui.remaining)
        assertEquals(TimerUi.Status.PAUSED, reopened.ui.status)
        reopened.tick()
        second.close()
        val third = OpenStore()
        assertEquals(TimerState(Phase.FIRST, TimerStatus.Paused(25.minutes)), runBlocking { third.store.load() })
        third.close()
    }

    @Test
    fun aStateSavedWithoutTheDayOfTheLastActivityOpensAsBefore() {
        // A state saved by v0.3.0, without the day: on any later day the phase and the time are kept.
        val first = OpenStore()
        first.store.save(TimerState(Phase(PhaseType.SHORT_BREAK, 2), TimerStatus.Paused(3.minutes)))
        first.close()
        val second = OpenStore()
        val saved = runBlocking { second.store.load() }
        val day = runBlocking { second.store.loadLastActiveDay() }
        second.close()
        assertNull(day)
        val durations = PhaseDurations.STANDARD
        val reopened = TimerSession(
            durations,
            Clock { 0.minutes },
            PomodoroTimer.restore(saved, durations),
            count = DailyCountSetting(lastActiveDay = day)
        ) {}
        assertEquals(TimerUi(Phase(PhaseType.SHORT_BREAK, 2), 3.minutes, TimerUi.Status.PAUSED), reopened.ui)
    }
}
