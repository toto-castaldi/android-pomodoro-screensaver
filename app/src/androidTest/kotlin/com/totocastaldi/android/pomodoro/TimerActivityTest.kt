package com.totocastaldi.android.pomodoro

import android.content.Intent
import android.view.WindowManager
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.totocastaldi.android.pomodoro.persistence.TimerStore
import com.totocastaldi.android.pomodoro.timer.Phase
import com.totocastaldi.android.pomodoro.timer.PhaseType
import com.totocastaldi.android.pomodoro.timer.TimerState
import com.totocastaldi.android.pomodoro.timer.TimerStatus
import com.totocastaldi.android.pomodoro.timer.of
import com.totocastaldi.android.pomodoro.ui.PomodoroTags
import java.time.LocalDate
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The timer opened from the launcher (REQ-APP-001) on the app's own state file, the one the screensaver reads: it
 * shows the saved state and, when it is no longer visible, pauses the running phase and saves it (REQ-TIMER-002). The
 * state found there is put back at the end.
 */
@RunWith(AndroidJUnit4::class)
class TimerActivityTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val durations = phaseDurations()
    private var original: TimerState? = null
    private var originalDay: LocalDate? = null

    @Before
    fun readTheState() {
        original = runBlocking { TimerStore.of(context).load() }
        originalDay = runBlocking { TimerStore.of(context).loadLastActiveDay() }
    }

    @After
    fun restoreTheState() {
        save(original ?: TimerState.initial(durations), originalDay ?: LocalDate.now())
    }

    /**
     * Saves [state], with [day] as the day of the last activity, as the screensaver does, with a store of its own,
     * and waits for the writes.
     */
    private fun save(state: TimerState, day: LocalDate = LocalDate.now()) {
        TimerStore.of(context).saveLastActiveDay(day)
        TimerStore.of(context).save(state)
        waitForSaved { it == state }
        runBlocking {
            withTimeout(TIMEOUT_MS) {
                while (TimerStore.of(context).loadLastActiveDay() != day) delay(POLL_MS)
            }
        }
    }

    /** Waits until the saved state satisfies [condition] and returns it. */
    private fun waitForSaved(condition: (TimerState?) -> Boolean): TimerState? = runBlocking {
        withTimeout(TIMEOUT_MS) {
            var saved = TimerStore.of(context).load()
            while (!condition(saved)) {
                delay(POLL_MS)
                saved = TimerStore.of(context).load()
            }
            saved
        }
    }

    private fun remaining() = compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true)

    private fun waitForRemaining(text: String) = compose.waitUntil(TIMEOUT_MS) {
        runCatching { remaining().assertTextEquals(text) }.isSuccess
    }

    @Test
    fun theLauncherOpensTheTimer() {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        assertEquals(TimerActivity::class.java.name, launch?.component?.className)
        assertTrue(launch?.hasCategory(Intent.CATEGORY_LAUNCHER) == true)
    }

    @Test
    fun theAppShowsThePhaseSavedByTheScreensaverAndKeepsTheScreenOn() {
        save(TimerState(Phase(PhaseType.SHORT_BREAK, 2), TimerStatus.Paused(12.seconds)))
        ActivityScenario.launch(TimerActivity::class.java).use { scenario ->
            waitForRemaining("00:12")
            scenario.onActivity {
                val flags = it.window.attributes.flags
                assertNotEquals(0, flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    @Test
    fun onALaterDayTheAppOpensOnTheFirstPomodoro() {
        // REQ-TIMER-005: the third pomodoro was paused yesterday, as the process found it after being killed.
        save(TimerState(Phase(PhaseType.WORK, 3), TimerStatus.Paused(12.seconds)), LocalDate.now().minusDays(1))
        ActivityScenario.launch(TimerActivity::class.java).use {
            // The full time of a pomodoro, short in a debug build with short phases.
            val full = durations.of(PhaseType.WORK)
            waitForRemaining("%02d:%02d".format(full.inWholeMinutes, full.inWholeSeconds % SECONDS_PER_MINUTE))
            val saved = waitForSaved { it?.phase == Phase.FIRST }
            assertEquals(TimerState(Phase.FIRST, TimerStatus.Paused(durations.of(PhaseType.WORK))), saved)
        }
    }

    @Test
    fun leavingTheAppPausesTheRunningPhaseAndSavesIt() {
        val start = TimerState(Phase(PhaseType.WORK, 3), TimerStatus.Paused(30.seconds))
        save(start)
        ActivityScenario.launch(TimerActivity::class.java).use { scenario ->
            waitForRemaining("00:30")
            remaining().performClick()
            waitForRemaining("00:28")
            scenario.moveToState(Lifecycle.State.CREATED)

            // Hidden, the phase is paused and saved: the saved time does not go down.
            Thread.sleep(HIDDEN_MS)
            val saved = waitForSaved { true }
            assertEquals(start.phase, saved?.phase)
            val left = (saved?.status as TimerStatus.Paused).remaining
            assertTrue("$left", left <= 28.seconds && left > 25.seconds)
            // Saved by the pause on leaving, to the millisecond: while the phase runs only whole seconds are saved.
            assertNotEquals("$left", 0L, left.inWholeMilliseconds % MILLIS_PER_SECOND)
            Thread.sleep(HIDDEN_MS)
            assertEquals(saved, waitForSaved { true })

            // Back in the foreground, the phase is still paused at the same time: no time passed while hidden.
            val shown = "00:%02d".format(left.roundUpToSeconds().inWholeSeconds)
            scenario.moveToState(Lifecycle.State.RESUMED)
            waitForRemaining(shown)
            Thread.sleep(HIDDEN_MS)
            remaining().assertTextEquals(shown)
        }
    }

    @Test
    fun theThreeDotsOpenTheSettingsAndPauseTheRunningPhase() {
        val start = TimerState(Phase(PhaseType.WORK, 2), TimerStatus.Paused(40.seconds))
        save(start)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        ActivityScenario.launch(TimerActivity::class.java).use {
            waitForRemaining("00:40")
            remaining().performClick()
            waitForRemaining("00:38")
            val monitor = instrumentation.addMonitor(SettingsActivity::class.java.name, null, false)
            try {
                compose.onNodeWithTag(PomodoroTags.SETTINGS)
                    .assertContentDescriptionEquals(context.getString(R.string.action_settings))
                    .performClick()

                val settings = instrumentation.waitForMonitorWithTimeout(monitor, TIMEOUT_MS)
                assertNotNull("the settings did not open", settings)
                // Hidden by the settings, the phase is paused and saved.
                val saved = waitForSaved { it?.status is TimerStatus.Paused && it != start }
                assertEquals(start.phase, saved?.phase)
                settings.finish()
            } finally {
                instrumentation.removeMonitor(monitor)
            }
        }
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
        const val POLL_MS = 50L
        const val HIDDEN_MS = 2_000L
        const val MILLIS_PER_SECOND = 1_000L
        const val SECONDS_PER_MINUTE = 60L
    }
}
