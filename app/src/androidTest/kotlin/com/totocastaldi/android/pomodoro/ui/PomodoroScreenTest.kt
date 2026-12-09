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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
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
import com.totocastaldi.android.pomodoro.timer.Phase
import com.totocastaldi.android.pomodoro.timer.PhaseDurations
import com.totocastaldi.android.pomodoro.timer.PhaseType
import com.totocastaldi.android.pomodoro.timer.PomodoroTimer
import com.totocastaldi.android.pomodoro.timer.TimerState
import com.totocastaldi.android.pomodoro.timer.TimerStatus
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

    private fun assertPhase(phase: Int, state: Int) = assertPhase(text(phase), state)

    /** The icon of the phase is described by the phase and its state. */
    private fun assertPhase(phase: String, state: Int) {
        compose.onNodeWithTag(PomodoroTags.PHASE, useUnmergedTree = true).assertIsDisplayed()
            .assertContentDescriptionEquals(text(R.string.phase_and_state, phase, text(state)))
    }

    @Test
    fun theFirstOpeningShowsTheFirstPomodoroStoppedAt25Minutes() {
        show()
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("25:00")
        assertPhase(R.string.phase_work, R.string.paused)
        compose.onNodeWithTag(PomodoroTags.CYCLE)
            .assertIsDisplayed().assertContentDescriptionEquals(text(R.string.cycle_position, 1, 4))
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
        assertPhase(R.string.phase_work, R.string.paused)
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
        assertPhase(next, R.string.tap_to_start)
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("05:00")
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).performClick()
        compose.onNodeWithTag(PomodoroTags.ALERT).assertDoesNotExist()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.pomodoro_completed), useUnmergedTree = true).assertExists()
        now += TimerSession.TRANSITION_DURATION
        session.tick()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertDoesNotExist()
        assertPhase(R.string.phase_short_break, R.string.running)
        assertTimeAction(R.string.action_pause)
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("04:56")
    }

    /** A session on the end of the first short break, its flash lasting five seconds. */
    private fun finishedBreak() = TimerSession(
        durations,
        Clock { now },
        TimerState(Phase(PhaseType.SHORT_BREAK, 1), TimerStatus.Finished),
        AlertSetting(flash = FlashDuration.SECONDS_5)
    ) {}

    @Test
    fun afterTheChosenTimeTheFlashOfABreakPlaysTheAnimationAndShowsTheWorkStopped() {
        val session = finishedBreak()
        show(session)
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).assertIsDisplayed()
        now += 5.seconds
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).assertDoesNotExist()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertIsDisplayed()
        compose.onNodeWithTag(PomodoroTags.BACK_TO_WORK, useUnmergedTree = true).assertExists()
        compose.onNodeWithText(text(R.string.back_to_work), useUnmergedTree = true).assertExists()
        now += TimerSession.TRANSITION_DURATION
        session.tick()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertDoesNotExist()
        assertPhase(R.string.phase_work, R.string.paused)
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("25:00")
        assertTimeAction(R.string.action_start)
    }

    @Test
    fun afterTheChosenTimeTheFlashOfAPomodoroPlaysTheAnimationAndShowsTheBreakStopped() {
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
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.pomodoro_completed)).assertExists()
        compose.onNodeWithText(text(R.string.break_started)).assertDoesNotExist()
        now += TimerSession.TRANSITION_DURATION
        session.tick()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertDoesNotExist()
        assertPhase(R.string.phase_short_break, R.string.paused)
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("05:00")
        assertTimeAction(R.string.action_start)
    }

    @Test
    fun aTapDuringTheAutomaticAnimationShowsTheBreakWithoutStartingIt() {
        val alert = AlertSetting(flash = FlashDuration.SECONDS_5)
        val session = TimerSession(durations, Clock { now }, PomodoroTimer.restore(null, durations), alert) {}
        show(session)
        session.toggle()
        now += 25.minutes
        session.tick()
        now += 5.seconds
        session.tick()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).performClick()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertDoesNotExist()
        assertPhase(R.string.phase_short_break, R.string.paused)
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("05:00")
    }

    @Test
    fun inPortraitATapDuringTheAutomaticAnimationOfABreakShowsTheWorkWithoutStartingIt() =
        checkTapDuringTheAutomaticAnimationOfABreak(PORTRAIT)

    @Test
    fun inLandscapeATapDuringTheAutomaticAnimationOfABreakShowsTheWorkWithoutStartingIt() =
        checkTapDuringTheAutomaticAnimationOfABreak(LANDSCAPE)

    private fun checkTapDuringTheAutomaticAnimationOfABreak(size: DpSize) {
        val session = finishedBreak()
        showScreen(size) { SessionScreen(session) }
        session.tick()
        now += 5.seconds
        session.tick()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).performClick()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertDoesNotExist()
        compose.runOnIdle { assertEquals(TimerUi.Status.PAUSED, session.ui.status) }
        assertPhase(R.string.phase_work, R.string.paused)
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("25:00")
    }

    @Test
    fun aTapDuringTheTransitionShowsTheBreakAtOnce() {
        show()
        tapTime()
        now += 25.minutes
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).performClick()
        compose.onNodeWithText(text(R.string.break_started)).assertExists()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).performClick()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertDoesNotExist()
        assertPhase(R.string.phase_short_break, R.string.running)
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("05:00")
    }

    @Test
    fun inPortraitATapOnTheDigitsConfirmsAndEndsTheTransition() = checkTapsOnTheDigits(PORTRAIT)

    @Test
    fun inLandscapeATapOnTheDigitsConfirmsAndEndsTheTransition() = checkTapsOnTheDigits(LANDSCAPE)

    private fun checkTapsOnTheDigits(size: DpSize) {
        showScreen(size) { SessionScreen() }
        checkTapsOn(compose.onNodeWithTag(PomodoroTags.REMAINING).fetchSemanticsNode().boundsInRoot.center)
    }

    @Test
    fun inPortraitATapOnThePhaseIconStartsPausesAndConfirms() = checkTapsOnThePhase(PORTRAIT, ICON)

    @Test
    fun inLandscapeATapOnThePhaseIconStartsPausesAndConfirms() = checkTapsOnThePhase(LANDSCAPE, ICON)

    @Test
    fun inPortraitATapOnTheSpaceOfTheBarsStartsPausesAndConfirms() = checkTapsOnThePhase(PORTRAIT, BARS)

    @Test
    fun inLandscapeATapOnTheSpaceOfTheBarsStartsPausesAndConfirms() = checkTapsOnThePhase(LANDSCAPE, BARS)

    /** Taps at the [fraction] of the width of the phase icon, whose bars are visible only while paused. */
    private fun checkTapsOnThePhase(size: DpSize, fraction: Float) {
        showScreen(size) { SessionScreen() }
        val bounds = compose.onNodeWithTag(PomodoroTags.PHASE).fetchSemanticsNode().boundsInRoot
        val point = Offset(bounds.left + bounds.width * fraction, bounds.center.y)
        listOf(TimerUi.Status.RUNNING, TimerUi.Status.PAUSED).forEach {
            tapScreen(point)
            assertEquals(it, session.ui.status)
            assertEquals(bounds, compose.onNodeWithTag(PomodoroTags.PHASE).fetchSemanticsNode().boundsInRoot)
        }
        checkTapsOn(point)
    }

    /** Taps on the same point, from a paused phase: they never pause the phase that a confirmation has started. */
    private fun checkTapsOn(point: Offset) {
        tapScreen(point)
        assertRunning(transition = false)
        now += 25.minutes
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).assertIsDisplayed()
        tapScreen(point)
        assertRunning(transition = true)
        tapScreen(point)
        assertRunning(transition = false)
        now += 5.minutes
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).assertIsDisplayed()
        tapScreen(point)
        assertRunning(transition = true)
        tapScreen(point)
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
    fun confirmingTheEndOfABreakPlaysTheAnimationOfTheEndOfABreakWhileTheWorkRuns() {
        show()
        tapTime()
        now += 25.minutes
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).performClick()
        compose.onNodeWithText(text(R.string.break_started)).assertExists()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).performClick()
        assertEquals(TimerUi.Status.RUNNING, session.ui.status)
        now += 5.minutes
        session.tick()
        compose.onNodeWithTag(PomodoroTags.ALERT).performClick()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.back_to_work), useUnmergedTree = true).assertExists()
        compose.onNodeWithText(text(R.string.pomodoro_completed), useUnmergedTree = true).assertDoesNotExist()
        assertEquals(TimerUi.Status.RUNNING, session.ui.status)
        now += TimerSession.TRANSITION_DURATION
        session.tick()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).assertDoesNotExist()
        assertPhase(R.string.phase_work, R.string.running)
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("24:56")
    }

    @Test
    fun theDailyCountIsANumberAbsentAtZero() {
        var count by mutableIntStateOf(0)
        showScreen {
            PomodoroScreen(
                session.ui.copy(completedToday = count),
                soundEnabled = false,
                actions = ScreenActions(onToggle = {}, onToggleSound = {}, onConfirm = {}, onSkip = {})
            )
        }
        dailyCount().assertDoesNotExist()
        listOf(1, 6, 12).forEach {
            count = it
            dailyCount().assertIsDisplayed().assertContentDescriptionEquals(plural(it))
        }
    }

    @Test
    fun aCompletedPomodoroAddsOneToTheDailyCount() {
        show()
        dailyCount().assertDoesNotExist()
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
        assertPhase(R.string.phase_short_break, R.string.running)
        assertTimeAction(R.string.action_pause)
        compose.onNodeWithTag(PomodoroTags.REMAINING, useUnmergedTree = true).assertTextEquals("05:00")
        dailyCount().assertDoesNotExist()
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
        /** Where the icon (40 dp) and the bars (28 dp) are in the width of the phase icon. */
        const val ICON = 0.3f
        const val BARS = 0.8f

        val PORTRAIT = DpSize(411.dp, 918.dp)
        val LANDSCAPE = DpSize(918.dp, 411.dp)
    }
}

/** The action that accessibility services read for a tap on the node. */
internal fun SemanticsNodeInteraction.assertHasClickLabel(label: String) = assert(
    SemanticsMatcher("the click label is $label") { it.config.getOrNull(SemanticsActions.OnClick)?.label == label }
)
