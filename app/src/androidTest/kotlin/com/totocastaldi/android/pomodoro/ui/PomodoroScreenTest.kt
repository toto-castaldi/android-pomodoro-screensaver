package com.totocastaldi.android.pomodoro.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.totocastaldi.android.pomodoro.R
import com.totocastaldi.android.pomodoro.TimerSession
import com.totocastaldi.android.pomodoro.timer.Clock
import com.totocastaldi.android.pomodoro.timer.PhaseDurations
import com.totocastaldi.android.pomodoro.timer.PomodoroTimer
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The screen of the screensaver (REQ-DREAM-001, REQ-ALERT-001, REQ-ALERT-002, REQ-TIMER-003), driven by a session
 * with a fake clock, in portrait whatever the orientation of the phone.
 */
@RunWith(AndroidJUnit4::class)
class PomodoroScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources
    private var now = Duration.ZERO
    private val durations = PhaseDurations.STANDARD
    private val session = TimerSession(durations, Clock { now }, PomodoroTimer.restore(null, durations)) {}

    private fun text(id: Int, vararg args: Any) = resources.getString(id, *args)

    private fun show() = showScreen {
        PomodoroScreen(
            session.ui,
            soundEnabled = session.sound.enabled,
            actions = ScreenActions(session::toggle, session.sound::toggle, session::confirm, session::skip)
        )
    }

    private fun showScreen(screen: @Composable () -> Unit) = compose.setContent {
        DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(411.dp, 918.dp)), screen)
    }

    @Test
    fun theFirstOpeningShowsTheFirstPomodoroStoppedAt25Minutes() {
        show()
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("25:00")
        compose.onNodeWithText(text(R.string.phase_work), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.cycle_position, 1, 4), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.paused), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.action_start), useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun theButtonStartsPausesAndResumesAndShowsItsAction() {
        show()
        compose.onNodeWithTag(PomodoroTags.TOGGLE).performClick()
        compose.onNodeWithText(text(R.string.action_pause), useUnmergedTree = true).assertIsDisplayed()
        now += 90.seconds
        session.tick()
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("23:30")
        compose.onNodeWithTag(PomodoroTags.TOGGLE).performClick()
        compose.onNodeWithText(text(R.string.action_start), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.paused), useUnmergedTree = true).assertIsDisplayed()
        now += 5.minutes
        compose.onNodeWithTag(PomodoroTags.TOGGLE).performClick()
        now += 30.seconds
        session.tick()
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("23:00")
    }

    @Test
    fun aFinishedPhaseShowsTheNextOneAndATapStartsIt() {
        show()
        compose.onNodeWithTag(PomodoroTags.TOGGLE).performClick()
        now += 25.minutes
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).assertIsDisplayed()
        val next = text(R.string.next_phase, text(R.string.phase_short_break))
        compose.onNodeWithText(next, useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.tap_to_start), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("05:00")
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).performClick()
        compose.onNodeWithTag(PomodoroTags.ALERT).assertDoesNotExist()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.pomodoro_completed), useUnmergedTree = true).assertExists()
        now += TimerSession.TRANSITION_DURATION
        session.tick()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.phase_short_break), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.action_pause), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("04:56")
    }

    @Test
    fun aTapDuringTheTransitionShowsTheBreakAtOnce() {
        show()
        compose.onNodeWithTag(PomodoroTags.TOGGLE).performClick()
        now += 25.minutes
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).performClick()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).performClick()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.phase_short_break), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("05:00")
    }

    @Test
    fun theEndOfABreakPlaysNoTransition() {
        show()
        compose.onNodeWithTag(PomodoroTags.TOGGLE).performClick()
        now += 25.minutes
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).performClick()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).performClick()
        now += 5.minutes
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).performClick()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.phase_work), useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun theDailyCountShowsOneIconPerPomodoroAndANumberWhenTheyAreMany() {
        var count by mutableIntStateOf(0)
        showScreen {
            PomodoroScreen(
                session.ui.copy(completedToday = count),
                soundEnabled = false,
                actions = ScreenActions(onToggle = {}, onToggleSound = {}, onConfirm = {}, onSkip = {})
            )
        }
        val countNode = dailyCount()
        countNode.assertContentDescriptionEquals(plural(0))
        count = 2
        countNode.assertContentDescriptionEquals(plural(2))
        compose.onAllNodesWithTag(PomodoroTags.DAILY_COUNT_ICON, useUnmergedTree = true).assertCountEquals(2)
        count = MAX_DAILY_COUNT_ICONS + 4
        countNode.assertContentDescriptionEquals(plural(MAX_DAILY_COUNT_ICONS + 4))
        compose.onAllNodesWithTag(PomodoroTags.DAILY_COUNT_ICON, useUnmergedTree = true).assertCountEquals(1)
        compose.onNodeWithText(text(R.string.daily_count_number, MAX_DAILY_COUNT_ICONS + 4), useUnmergedTree = true)
            .assertExists()
    }

    @Test
    fun aCompletedPomodoroAddsOneToTheDailyCount() {
        show()
        dailyCount().assertContentDescriptionEquals(plural(0))
        compose.onNodeWithTag(PomodoroTags.TOGGLE).performClick()
        now += 25.minutes
        session.tick()
        dailyCount().assertContentDescriptionEquals(plural(1))
    }

    private fun dailyCount() = compose.onNodeWithTag(PomodoroTags.DAILY_COUNT, useUnmergedTree = true)

    private fun plural(count: Int) = resources.getQuantityString(R.plurals.daily_count_description, count, count)

    @Test
    fun theSoundButtonIsOffAtFirstAndShowsItsState() {
        show()
        compose.onNodeWithText(text(R.string.sound_off), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag(PomodoroTags.SOUND).performClick()
        compose.onNodeWithText(text(R.string.sound_on), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag(PomodoroTags.SOUND).performClick()
        compose.onNodeWithText(text(R.string.sound_off), useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun skipStartsTheNextPhaseAtOnceWithoutAlertOrAnimation() {
        show()
        compose.onNodeWithText(text(R.string.action_skip), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag(PomodoroTags.SKIP).performClick()
        compose.onNodeWithTag(PomodoroTags.ALERT).assertDoesNotExist()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.phase_short_break), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.action_pause), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("05:00")
        dailyCount().assertContentDescriptionEquals(plural(0))
    }

    @Test
    fun theSkipButtonIsHiddenWhileAPhaseIsFinished() {
        show()
        compose.onNodeWithTag(PomodoroTags.TOGGLE).performClick()
        now += 25.minutes
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).assertIsDisplayed()
        compose.onNodeWithTag(PomodoroTags.SKIP).assertDoesNotExist()
    }
}
