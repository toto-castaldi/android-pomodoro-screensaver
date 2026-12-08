package com.totocastaldi.android.pomodoro.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.totocastaldi.android.pomodoro.AlertSetting
import com.totocastaldi.android.pomodoro.FlashDuration
import com.totocastaldi.android.pomodoro.R
import com.totocastaldi.android.pomodoro.TimerSession
import com.totocastaldi.android.pomodoro.TimerUi
import com.totocastaldi.android.pomodoro.timer.Clock
import com.totocastaldi.android.pomodoro.timer.PhaseDurations
import com.totocastaldi.android.pomodoro.timer.PomodoroTimer
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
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

    private fun show(session: TimerSession = this.session) = showScreen { SessionScreen(session) }

    @Composable
    private fun SessionScreen(session: TimerSession = this.session) = PomodoroScreen(
        session.ui,
        soundEnabled = session.sound.enabled,
        actions = ScreenActions(session::toggle, session.sound::toggle, session::confirm, session::skip)
    )

    private fun showScreen(size: DpSize = PORTRAIT, screen: @Composable () -> Unit) = compose.setContent {
        DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(size), screen)
    }

    private fun tapTime() = compose.onNodeWithTag(PomodoroTags.REMAINING).performClick()

    /** The time is read together with the action of a tap on it. */
    private fun assertTimeAction(action: Int) {
        compose.onNodeWithTag(PomodoroTags.REMAINING).assertIsDisplayed().assertHasClickLabel(text(action))
    }

    @Test
    fun theFirstOpeningShowsTheFirstPomodoroStoppedAt25Minutes() {
        show()
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("25:00")
        compose.onNodeWithText(text(R.string.phase_work), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.cycle_position, 1, 4), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.paused), useUnmergedTree = true).assertIsDisplayed()
        assertTimeAction(R.string.action_start)
    }

    @Test
    fun aTapOnTheTimeStartsPausesAndResumes() {
        show()
        tapTime()
        assertTimeAction(R.string.action_pause)
        now += 90.seconds
        session.tick()
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("23:30")
        tapTime()
        assertTimeAction(R.string.action_start)
        compose.onNodeWithText(text(R.string.paused), useUnmergedTree = true).assertIsDisplayed()
        now += 5.minutes
        tapTime()
        now += 30.seconds
        session.tick()
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("23:00")
    }

    @Test
    fun aFinishedPhaseShowsTheNextOneAndATapStartsIt() {
        show()
        tapTime()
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
        assertTimeAction(R.string.action_pause)
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("04:56")
    }

    @Test
    fun afterTheChosenTimeTheFlashStopsAndATapAnywhereStartsTheNextPhase() {
        val alert = AlertSetting(flash = FlashDuration.SECONDS_5)
        val session = TimerSession(durations, Clock { now }, PomodoroTimer.restore(null, durations), alert) {}
        show(session)
        session.toggle()
        now += 25.minutes
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).assertIsDisplayed()
        now += 5.seconds
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).assertDoesNotExist()
        // The block of the content that is dimmed and moves against the burn-in.
        compose.onNodeWithTag(PomodoroTags.CONTENT, useUnmergedTree = true).assertIsDisplayed()
        val next = text(R.string.next_phase, text(R.string.phase_short_break))
        compose.onNodeWithText(next, useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.tap_to_start), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("05:00")
        compose.onNodeWithTag(PomodoroTags.SKIP).assertDoesNotExist()
        compose.onNodeWithTag(PomodoroTags.WAITING).performTouchInput { click(topLeft + percentOffset(0.02f, 0.02f)) }
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertIsDisplayed()
        compose.runOnIdle { assertEquals(TimerUi.Status.RUNNING, session.ui.status) }
    }

    @Test
    fun afterTheFlashATapOnTheTimeConfirmsInPortrait() = checkTapOnTheTimeAfterTheFlash(PORTRAIT)

    @Test
    fun afterTheFlashATapOnTheTimeConfirmsInLandscape() = checkTapOnTheTimeAfterTheFlash(LANDSCAPE)

    private fun checkTapOnTheTimeAfterTheFlash(size: DpSize) {
        val alert = AlertSetting(flash = FlashDuration.SECONDS_5)
        val session = TimerSession(durations, Clock { now }, PomodoroTimer.restore(null, durations), alert) {}
        showScreen(size) { SessionScreen(session) }
        session.toggle()
        now += 25.minutes
        session.tick()
        now += 5.seconds
        session.tick()
        compose.onNodeWithTag(PomodoroTags.WAITING).assertIsDisplayed()
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).performClick()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertIsDisplayed()
        compose.runOnIdle { assertEquals(TimerUi.Status.RUNNING, session.ui.status) }
    }

    /** A touch that begins on the flash and ends after it stopped is still a tap. */
    @Test
    fun aTouchHeldWhileTheFlashStopsConfirms() {
        val alert = AlertSetting(flash = FlashDuration.SECONDS_5)
        val session = TimerSession(durations, Clock { now }, PomodoroTimer.restore(null, durations), alert) {}
        show(session)
        session.toggle()
        now += 25.minutes
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).performTouchInput { down(center) }
        now += 5.seconds
        session.tick()
        compose.onNodeWithTag(PomodoroTags.WAITING).performTouchInput { up() }
        compose.runOnIdle { assertEquals(TimerUi.Status.RUNNING, session.ui.status) }
    }

    @Test
    fun aTapDuringTheTransitionShowsTheBreakAtOnce() {
        show()
        tapTime()
        now += 25.minutes
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).performClick()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).performClick()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.phase_short_break), useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("05:00")
    }

    @Test
    fun inPortraitATapOnTheDigitsConfirmsAndEndsTheTransition() = checkTapsOnTheDigits(PORTRAIT)

    @Test
    fun inLandscapeATapOnTheDigitsConfirmsAndEndsTheTransition() = checkTapsOnTheDigits(LANDSCAPE)

    /** Taps on the same point of the screen, on the digits: they never pause the phase that they have started. */
    private fun checkTapsOnTheDigits(size: DpSize) {
        showScreen(size) { SessionScreen() }
        val digits = compose.onNodeWithTag(PomodoroTags.REMAINING).fetchSemanticsNode().boundsInRoot.center
        tapScreen(digits)
        now += 25.minutes
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).assertIsDisplayed()
        tapScreen(digits)
        assertRunning(transition = true)
        tapScreen(digits)
        assertRunning(transition = false)
        now += 5.minutes
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).assertIsDisplayed()
        tapScreen(digits)
        assertRunning(transition = false)
    }

    private fun assertRunning(transition: Boolean) {
        assertEquals(TimerUi.Status.RUNNING, session.ui.status)
        assertEquals(transition, session.ui.transition)
    }

    private fun tapScreen(point: Offset) {
        val screen = compose.onNodeWithTag(PomodoroTags.SCREEN)
        val origin = screen.fetchSemanticsNode().boundsInRoot.topLeft
        screen.performTouchInput { click(point - origin) }
        compose.waitForIdle()
    }

    @Test
    fun theEndOfABreakPlaysNoTransition() {
        show()
        tapTime()
        now += 25.minutes
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).performClick()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).performClick()
        assertEquals(TimerUi.Status.RUNNING, session.ui.status)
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
        tapTime()
        now += 25.minutes
        session.tick()
        dailyCount().assertContentDescriptionEquals(plural(1))
    }

    private fun dailyCount() = compose.onNodeWithTag(PomodoroTags.DAILY_COUNT, useUnmergedTree = true)

    private fun plural(count: Int) = resources.getQuantityString(R.plurals.daily_count_description, count, count)

    @Test
    fun theSoundButtonIsOffAtFirstAndShowsItsState() {
        show()
        compose.onNodeWithContentDescription(text(R.string.sound_off)).assertIsDisplayed()
        compose.onNodeWithTag(PomodoroTags.SOUND).performClick()
        compose.onNodeWithContentDescription(text(R.string.sound_on)).assertIsDisplayed()
        compose.onNodeWithTag(PomodoroTags.SOUND).performClick()
        compose.onNodeWithContentDescription(text(R.string.sound_off)).assertIsDisplayed()
    }

    @Test
    fun skipStartsTheNextPhaseAtOnceWithoutAlertOrAnimation() {
        show()
        compose.onNodeWithContentDescription(text(R.string.action_skip)).assertIsDisplayed()
        compose.onNodeWithTag(PomodoroTags.SKIP).performClick()
        compose.onNodeWithTag(PomodoroTags.ALERT).assertDoesNotExist()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.phase_short_break), useUnmergedTree = true).assertIsDisplayed()
        assertTimeAction(R.string.action_pause)
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("05:00")
        dailyCount().assertContentDescriptionEquals(plural(0))
    }

    @Test
    fun theSkipButtonIsHiddenWhileAPhaseIsFinished() {
        show()
        tapTime()
        now += 25.minutes
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).assertIsDisplayed()
        compose.onNodeWithTag(PomodoroTags.SKIP).assertDoesNotExist()
    }

    private companion object {
        val PORTRAIT = DpSize(411.dp, 918.dp)
        val LANDSCAPE = DpSize(918.dp, 411.dp)
    }
}

/** The action that accessibility services read for a tap on the node. */
internal fun SemanticsNodeInteraction.assertHasClickLabel(label: String) = assert(
    SemanticsMatcher("the click label is $label") { it.config.getOrNull(SemanticsActions.OnClick)?.label == label }
)
