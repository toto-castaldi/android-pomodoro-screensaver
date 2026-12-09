package com.totocastaldi.android.pomodoro.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.Locales
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.then
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.totocastaldi.android.pomodoro.PomodoroAnimation
import com.totocastaldi.android.pomodoro.TimerSession
import com.totocastaldi.android.pomodoro.TimerUi
import com.totocastaldi.android.pomodoro.timer.Phase
import com.totocastaldi.android.pomodoro.timer.PhaseType
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The animation of the end of a break (REQ-ALERT-005): shown over a pomodoro of work whatever the chosen animation,
 * whole at every moment, from the bottom of the screen to the top, ended by a tap.
 */
@RunWith(AndroidJUnit4::class)
class BackToWorkAnimationTest {
    @get:Rule
    val compose = createComposeRule()

    private var taps = 0

    @Test
    fun portrait() = check(DpSize(411.dp, 918.dp), 1f)

    @Test
    fun landscape() = check(DpSize(918.dp, 411.dp), 1f)

    @Test
    fun portraitWithLargerText() = check(DpSize(411.dp, 918.dp), 1.3f)

    @Test
    fun landscapeWithLargerText() = check(DpSize(918.dp, 411.dp), 1.3f)

    private fun check(size: DpSize, fontScale: Float) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(size) then
                    DeviceConfigurationOverride.FontScale(fontScale) then
                    DeviceConfigurationOverride.Locales(LocaleList("it"))
            ) {
                PomodoroScreen(
                    TimerUi(Phase(PhaseType.WORK, 2), 25.minutes, TimerUi.Status.RUNNING, 1, transition = true),
                    soundEnabled = false,
                    actions = ScreenActions(onToggle = {}, onToggleSound = {}, onConfirm = { taps++ }, onSkip = {}),
                    animation = PomodoroAnimation.EYES
                )
            }
        }
        val screen = bounds(PomodoroTags.SCREEN)
        val first = bounds(PomodoroTags.BACK_TO_WORK)
        var last = first
        repeat(STEPS) {
            for (text in listOf("Si torna al lavoro")) {
                assertInside(screen, compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().bounds())
            }
            last = bounds(PomodoroTags.BACK_TO_WORK)
            assertInside(screen, last)
            compose.mainClock.advanceTimeBy(TimerSession.TRANSITION_DURATION.inWholeMilliseconds / STEPS)
        }
        assertTrue("$first is not at the bottom", first.bottom > screen.bottom - screen.height * EDGE)
        last = bounds(PomodoroTags.BACK_TO_WORK)
        assertTrue("$last is not at the top", last.top < screen.top + screen.height * EDGE)
        compose.onNodeWithText("Pomodoro completato", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("Guarda lontano", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag(PomodoroTags.TRANSITION).performClick()
        compose.mainClock.advanceTimeByFrame()
        assertEquals(1, taps)
    }

    private fun assertInside(screen: Rect, bounds: Rect) =
        assertTrue("$bounds outside $screen", screen.intersect(bounds) == bounds)

    private fun bounds(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().bounds()

    private fun SemanticsNode.bounds() = Rect(positionInRoot, size.toSize())

    private companion object {
        const val STEPS = 20
        const val EDGE = 0.1f
    }
}
