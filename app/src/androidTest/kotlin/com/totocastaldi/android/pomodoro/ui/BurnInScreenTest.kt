package com.totocastaldi.android.pomodoro.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.totocastaldi.android.pomodoro.TimerUi
import com.totocastaldi.android.pomodoro.timer.Phase
import kotlin.math.abs
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The anti burn-in movement of the content block on the screen (REQ-DREAM-002). */
@RunWith(AndroidJUnit4::class)
class BurnInScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theContentMovesEveryMinuteByAFewPixelsAndStaysVisible() {
        compose.setContent {
            PomodoroScreen(
                TimerUi(Phase.FIRST, 25.minutes, TimerUi.Status.RUNNING, completedToday = 3),
                soundEnabled = false,
                onToggle = {},
                onToggleSound = {},
                onConfirm = {}
            )
        }
        compose.mainClock.autoAdvance = false
        val density = compose.density
        val margin = with(density) { MAX_BURN_IN_SHIFT_DP.dp.toPx() } + 1f
        val screen = compose.onNodeWithTag(PomodoroTags.SCREEN).getBoundsInRoot().let { with(density) { it.toRect() } }
        val center = content(density)
        var previous = center
        repeat(MOVES) {
            compose.mainClock.advanceTimeBy((BURN_IN_INTERVAL + BURN_IN_MOVE_DURATION).inWholeMilliseconds)
            val current = content(density)
            assertNotEquals(previous.topLeft, current.topLeft)
            assertTrue(abs(current.left - center.left) <= margin && abs(current.top - center.top) <= margin)
            assertTrue(current.left >= screen.left && current.top >= screen.top)
            assertTrue(current.right <= screen.right && current.bottom <= screen.bottom)
            previous = current
        }
    }

    private fun content(density: Density): Rect =
        compose.onNodeWithTag(PomodoroTags.CONTENT).getBoundsInRoot().let { with(density) { it.toRect() } }

    private companion object {
        const val MOVES = 5
    }
}
