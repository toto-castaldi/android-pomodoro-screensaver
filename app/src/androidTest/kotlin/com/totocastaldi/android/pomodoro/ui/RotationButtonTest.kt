package com.totocastaldi.android.pomodoro.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.Locales
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.then
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.totocastaldi.android.pomodoro.TimerUi
import com.totocastaldi.android.pomodoro.timer.Phase
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The rotation icon of the app (REQ-APP-001): it covers neither the time, nor the phase, nor the controls, three dots
 * included, in any orientation and at any anti burn-in offset, and its tap turns the screen.
 */
@RunWith(AndroidJUnit4::class)
class RotationButtonTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun portrait() = checkNothingIsCovered(PORTRAIT)

    @Test
    fun landscape() = checkNothingIsCovered(LANDSCAPE)

    @Test
    fun landscapeWithLargerText() = checkNothingIsCovered(LANDSCAPE, fontScale = 1.3f)

    @Test
    fun landscapeWithTheCutoutOnTheLeft() = checkNothingIsCovered(LANDSCAPE, Insets.of(CUTOUT, 0, 0, 0))

    @Test
    fun landscapeWithTheCutoutOnTheRight() = checkNothingIsCovered(LANDSCAPE, Insets.of(0, 0, CUTOUT, 0))

    @Test
    fun theTapTurnsTheScreenAndTheIconHasALocalizedDescription() {
        var taps = 0
        compose.setContent {
            Device("it", PORTRAIT) { RotationButton(visible = true, onRotate = { taps++ }) }
        }
        compose.onNodeWithTag(PomodoroTags.ROTATE).assertContentDescriptionEquals("Ruota lo schermo")
        compose.onNodeWithTag(PomodoroTags.ROTATE).performClick()
        assertEquals(1, taps)
    }

    @Test
    fun theIconIsNotShownWithoutASuggestion() {
        compose.setContent {
            Device("en", PORTRAIT) { RotationButton(visible = false, onRotate = {}) }
        }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithTag(PomodoroTags.ROTATE).fetchSemanticsNodes().isEmpty())
    }

    private fun checkNothingIsCovered(size: DpSize, cutout: Insets = Insets.NONE, fontScale: Float = 1f) {
        var shift = 0f
        compose.setContent {
            Device("it", size, cutout, fontScale) {
                shift = with(LocalDensity.current) { MAX_BURN_IN_SHIFT_DP.dp.toPx() }
                Box {
                    PomodoroScreen(
                        TimerUi(Phase.FIRST, 25.minutes, TimerUi.Status.PAUSED, completedToday = 12),
                        soundEnabled = false,
                        ScreenActions(onToggle = {}, onToggleSound = {}, onConfirm = {}, onSkip = {}, onSettings = {})
                    )
                    RotationButton(visible = true, onRotate = {})
                }
            }
        }
        compose.waitForIdle()
        val screen = bounds(PomodoroTags.SCREEN)
        val button = bounds(PomodoroTags.ROTATE)
        assertTrue("$button outside $screen", button.left >= screen.left && button.right <= screen.right)
        assertTrue("$button not in the bottom-right corner", button.center.x > screen.center.x)
        assertTrue("$button not in the bottom-right corner", button.center.y > screen.center.y)
        ELEMENTS.forEach { tag ->
            // The content moves up to the anti burn-in shift on each side.
            val element = bounds(tag).inflate(shift)
            assertFalse("$tag $element is covered by $button", element.overlaps(button))
        }
    }

    private fun bounds(tag: String): Rect {
        val node: SemanticsNode = compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().single()
        return Rect(node.positionInRoot, node.size.toSize())
    }

    @Composable
    private fun Device(
        language: String,
        size: DpSize,
        cutout: Insets = Insets.NONE,
        fontScale: Float = 1f,
        content: @Composable () -> Unit
    ) {
        val insets = WindowInsetsCompat.Builder().setInsets(WindowInsetsCompat.Type.displayCutout(), cutout).build()
        DeviceConfigurationOverride(
            DeviceConfigurationOverride.WindowInsets(insets) then
                DeviceConfigurationOverride.ForcedSize(size) then
                DeviceConfigurationOverride.FontScale(fontScale) then
                DeviceConfigurationOverride.Locales(LocaleList(language)),
            content
        )
    }

    private companion object {
        /** The screen of the Pixel 11 Pro. */
        val PORTRAIT = DpSize(411.dp, 918.dp)
        val LANDSCAPE = DpSize(918.dp, 411.dp)

        /** The camera cutout of the Pixel, in px. */
        const val CUTOUT = 172

        val ELEMENTS = listOf(
            PomodoroTags.REMAINING,
            PomodoroTags.PHASE,
            PomodoroTags.CYCLE,
            PomodoroTags.DAILY_COUNT,
            PomodoroTags.SOUND,
            PomodoroTags.SKIP,
            PomodoroTags.SETTINGS
        )
    }
}
