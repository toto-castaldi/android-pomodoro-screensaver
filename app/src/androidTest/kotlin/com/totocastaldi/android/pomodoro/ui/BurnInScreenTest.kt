package com.totocastaldi.android.pomodoro.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.totocastaldi.android.pomodoro.TimerUi
import com.totocastaldi.android.pomodoro.timer.Phase
import kotlin.math.abs
import kotlin.random.Random
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The anti burn-in movement of the content block on the screen (REQ-DREAM-002), with the controls of a paused
 * phase. Positions are read without the clipping at the edges of the screen, so content outside it is detected.
 */
@RunWith(AndroidJUnit4::class)
class BurnInScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theContentMovesEveryMinuteAndStaysOnTheDeviceScreen() = check(width = null, height = null)

    @Test
    fun theContentStaysOnANarrowPortraitScreen() = check(width = 320.dp, height = 640.dp)

    @Test
    fun theContentStaysOnALandscapeScreen() = check(width = 915.dp, height = 412.dp)

    private fun check(width: Dp?, height: Dp?) {
        compose.setContent {
            val size = if (width != null && height != null) Modifier.requiredSize(width, height) else Modifier
            Box(size) {
                PomodoroScreen(
                    TimerUi(Phase.FIRST, 25.minutes, TimerUi.Status.PAUSED, completedToday = 3),
                    soundEnabled = false,
                    actions = ScreenActions(onToggle = {}, onToggleSound = {}, onConfirm = {}, onSkip = {}),
                    burnInRandom = Random(SEED)
                )
            }
        }
        compose.mainClock.autoAdvance = false
        val expected = BurnInShift(Random(SEED))
        val screen = bounds(PomodoroTags.SCREEN)
        val center = bounds(PomodoroTags.CONTENT)
        assertOnScreen(center, screen)
        repeat(MOVES) {
            compose.mainClock.advanceTimeBy((BURN_IN_INTERVAL + BURN_IN_MOVE_DURATION).inWholeMilliseconds)
            val shift = expected.next()
            val current = bounds(PomodoroTags.CONTENT)
            val px = compose.density.density
            assertTrue(abs(current.left - center.left - shift.x * px) <= 1f)
            assertTrue(abs(current.top - center.top - shift.y * px) <= 1f)
            assertOnScreen(current, screen)
        }
    }

    @Test
    fun theTouchAreaOfTheTimeFollowsTheDigitsInPortrait() = checkTouchArea(DpSize(411.dp, 918.dp))

    @Test
    fun theTouchAreaOfTheTimeFollowsTheDigitsInLandscape() = checkTouchArea(DpSize(918.dp, 411.dp))

    /** After each move, a tap on the corner that the digits reached responds, one on the corner they left does not. */
    private fun checkTouchArea(size: DpSize) {
        var toggles = 0
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(size)) {
                PomodoroScreen(
                    TimerUi(Phase.FIRST, 25.minutes, TimerUi.Status.PAUSED, completedToday = 3),
                    soundEnabled = false,
                    actions = ScreenActions(onToggle = { toggles++ }, {}, {}, {}),
                    burnInRandom = Random(SEED)
                )
            }
        }
        compose.mainClock.autoAdvance = false
        var old = bounds(PomodoroTags.REMAINING)
        repeat(MOVES) { move ->
            compose.mainClock.advanceTimeBy((BURN_IN_INTERVAL + BURN_IN_MOVE_DURATION).inWholeMilliseconds)
            val new = bounds(PomodoroTags.REMAINING)
            val right = new.left >= old.left
            val down = new.top >= old.top
            val left = old.corner(!right, !down)
            val reached = new.corner(right, down)
            assertTrue("$old, $new", !new.contains(left) && !old.contains(reached))
            tapScreen(left)
            assertEquals(move, toggles)
            tapScreen(reached)
            assertEquals(move + 1, toggles)
            old = new
        }
    }

    /** A point just inside a corner. */
    private fun Rect.corner(atRight: Boolean, atBottom: Boolean) =
        Offset(if (atRight) right - 2 else left + 2, if (atBottom) bottom - 2 else top + 2)

    private fun tapScreen(point: Offset) {
        val origin = bounds(PomodoroTags.SCREEN).topLeft
        compose.onNodeWithTag(PomodoroTags.SCREEN).performTouchInput { click(point - origin) }
    }

    private fun assertOnScreen(content: Rect, screen: Rect) {
        assertTrue("$content outside $screen", content.left >= screen.left && content.top >= screen.top)
        assertTrue("$content outside $screen", content.right <= screen.right && content.bottom <= screen.bottom)
    }

    /** The bounds of a node in the root, not clipped at the edges. */
    private fun bounds(tag: String): Rect = compose.onNodeWithTag(tag).fetchSemanticsNode().let { node ->
        Rect(node.positionInRoot, node.size.toSize())
    }

    private companion object {
        const val SEED = 6
        const val MOVES = 8
    }
}
