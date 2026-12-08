package com.totocastaldi.android.pomodoro.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.Locales
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.then
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.totocastaldi.android.pomodoro.TimerUi
import com.totocastaldi.android.pomodoro.timer.Phase
import kotlin.math.abs
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The controls in both orientations and languages (REQ-DREAM-001, REQ-ALERT-002): icons without text, background or
 * border, with a description; the sound on the left, Skip phase on the right; only the sound colored.
 */
@RunWith(AndroidJUnit4::class)
class ControlRowTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var running by mutableStateOf(false)
    private var sound by mutableStateOf(false)
    private var otherActions = 0

    @Test
    fun italianPortrait() = checkIcons("it", PORTRAIT, ITALIAN)

    @Test
    fun englishPortrait() = checkIcons("en", PORTRAIT, ENGLISH)

    @Test
    fun italianLandscape() = checkIcons("it", LANDSCAPE, ITALIAN)

    @Test
    fun englishLandscape() = checkIcons("en", LANDSCAPE, ENGLISH)

    @Test
    fun portraitColors() = checkColors(PORTRAIT)

    @Test
    fun landscapeColors() = checkColors(LANDSCAPE)

    /** The time and the icon of the phase read the action of a tap on them, besides the time and the phase. */
    private fun assertStartPause(action: String) {
        compose.onNodeWithTag(PomodoroTags.REMAINING).assertTextEquals("25:00").assertHasClickLabel(action)
        compose.onNodeWithTag(PomodoroTags.PHASE).assertHasClickLabel(action)
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription))
    }

    /** [labels]: the action of the time and the controls, first paused without sound, then running with it. */
    private fun checkIcons(language: String, size: DpSize, labels: Pair<List<String>, List<String>>) {
        show(language, size)
        assertStartPause(labels.first.first())
        assertIcons(labels.first.drop(1))
        running = true
        sound = true
        assertStartPause(labels.second.first())
        assertIcons(labels.second.drop(1))
    }

    private fun assertIcons(labels: List<String>) {
        CONTROLS.zip(labels).forEach { (tag, label) ->
            compose.onNodeWithTag(tag).assertContentDescriptionEquals(label)
                .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
            val text = SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)
            compose.onNode(text and hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true).assertDoesNotExist()
        }
        val (sound, skip) = CONTROLS.map { compose.onNodeWithTag(it).fetchSemanticsNode().boundsInRoot }
        val middle = compose.onNodeWithTag(PomodoroTags.SCREEN).fetchSemanticsNode().boundsInRoot.center.x
        assertTrue("$sound, $skip", sound.right < middle && middle < skip.left)
        assertEquals(sound.center.y, skip.center.y, 1f)
    }

    private fun checkColors(size: DpSize) {
        show("en", size)
        val neutral = iconColor(PomodoroTags.SKIP)
        val pausedTime = timePixels()
        assertSimilar(neutral, iconColor(PomodoroTags.SOUND))
        compose.onNodeWithTag(PomodoroTags.SOUND).performClick()
        assertTrue(sound)
        assertSimilar(dimmed(SOUND_ON_COLOR), iconColor(PomodoroTags.SOUND))
        compose.onNodeWithTag(PomodoroTags.REMAINING).performClick()
        assertTrue(running)
        assertTrue("the digits change when the phase starts", pausedTime.contentEquals(timePixels()))
        assertSimilar(neutral, iconColor(PomodoroTags.SKIP))
        compose.onNodeWithTag(PomodoroTags.SOUND).performClick()
        assertSimilar(neutral, iconColor(PomodoroTags.SOUND))
    }

    private fun timePixels(): IntArray = compose.onNodeWithTag(PomodoroTags.REMAINING).captureToImage().let { image ->
        IntArray(image.width * image.height).also { image.readPixels(it) }
    }

    @Test
    fun portraitTapsOutsideTheControls() = checkTapsOutsideTheControls(PORTRAIT)

    @Test
    fun landscapeTapsOutsideTheControls() = checkTapsOutsideTheControls(LANDSCAPE)

    /** Taps on a grid of points: only those on the time, the phase icon and the two controls do something. */
    private fun checkTapsOutsideTheControls(size: DpSize) {
        show("en", size)
        val screen = compose.onNodeWithTag(PomodoroTags.SCREEN)
        val bounds = screen.fetchSemanticsNode().boundsInRoot
        val areas = (CONTROLS + PomodoroTags.REMAINING + PomodoroTags.PHASE)
            .map { compose.onNodeWithTag(it).fetchSemanticsNode().touchBoundsInRoot.translate(-bounds.topLeft) }
        val outside = (1 until GRID).flatMap { x ->
            (1 until GRID).map { y -> Offset(bounds.width * x / GRID, bounds.height * y / GRID) }
        }.filterNot { point -> areas.any { it.inflate(2f).contains(point) } }
        assertTrue("${outside.size} points", outside.size > GRID)
        listOf(false, true).forEach { state ->
            running = state
            compose.waitForIdle()
            outside.forEach { screen.performTouchInput { click(it) } }
            compose.waitForIdle()
            assertEquals(state, running)
            assertFalse(sound)
            assertEquals(0, otherActions)
        }
    }

    /** The color of the icon: the brightest of its control, whose edges are checked to be black. */
    private fun iconColor(tag: String): Color {
        compose.waitForIdle()
        // The press highlight is drawn by the system in real time, out of the clock of the test.
        Thread.sleep(RIPPLE_MILLIS)
        val pixels = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
        val middle = pixels.height / 2
        listOf(1, pixels.width - 2).forEach { assertSimilar(Color.Black, pixels[it, middle]) }
        return (0 until pixels.width).flatMap { x -> (0 until pixels.height).map { y -> pixels[x, y] } }
            .maxBy { it.red + it.green + it.blue }
    }

    private fun dimmed(color: Color) =
        Color(color.red * DIMMED_CONTENT_ALPHA, color.green * DIMMED_CONTENT_ALPHA, color.blue * DIMMED_CONTENT_ALPHA)

    private fun assertSimilar(expected: Color, actual: Color) {
        val distance = maxOf(
            abs(expected.red - actual.red),
            abs(expected.green - actual.green),
            abs(expected.blue - actual.blue)
        )
        assertTrue("$actual instead of $expected", distance < COLOR_TOLERANCE)
    }

    private fun show(language: String, size: DpSize) {
        // With 3-button navigation the window draws a translucent background behind the bar, which in landscape is on
        // a side, over a control. The screensaver has no navigation bar.
        compose.runOnUiThread { compose.activity.window.isNavigationBarContrastEnforced = false }
        compose.setContent {
            DeviceConfigurationOverride(
                // Without the camera cutout of the phone, whose side depends on how the phone is turned.
                DeviceConfigurationOverride.WindowInsets(WindowInsetsCompat.Builder().build()) then
                    DeviceConfigurationOverride.ForcedSize(size) then
                    DeviceConfigurationOverride.Locales(LocaleList(language))
            ) {
                val status = if (running) TimerUi.Status.RUNNING else TimerUi.Status.PAUSED
                PomodoroScreen(
                    TimerUi(Phase.FIRST, 25.minutes, status, completedToday = 3),
                    soundEnabled = sound,
                    actions = ScreenActions(
                        onToggle = { running = !running },
                        onToggleSound = { sound = !sound },
                        onConfirm = { otherActions++ },
                        onSkip = { otherActions++ }
                    )
                )
            }
        }
    }

    private companion object {
        /** The screen of the Pixel 11 Pro: 1080 x 2410 px at 420 dpi. */
        val PORTRAIT = DpSize(411.dp, 918.dp)
        val LANDSCAPE = DpSize(918.dp, 411.dp)

        val CONTROLS = listOf(PomodoroTags.SOUND, PomodoroTags.SKIP)
        val ITALIAN = listOf("Avvia", "Suono off", "Salta fase") to listOf("Pausa", "Suono on", "Salta fase")
        val ENGLISH = listOf("Start", "Sound off", "Skip phase") to listOf("Pause", "Sound on", "Skip phase")

        /** More than the time the press highlight of a control takes to fade. */
        const val RIPPLE_MILLIS = 1000L
        const val GRID = 12
        const val COLOR_TOLERANCE = 0.06f
    }
}
