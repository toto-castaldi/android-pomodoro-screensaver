package com.totocastaldi.android.pomodoro.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.Locales
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.then
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.totocastaldi.android.pomodoro.TimerUi
import com.totocastaldi.android.pomodoro.timer.Phase
import com.totocastaldi.android.pomodoro.timer.PhaseType
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The icons that replace the texts of the screensaver (REQ-DREAM-001, REQ-TIMER-004) in both orientations, checked on
 * the pixels of the screen, and their descriptions in both languages.
 */
@RunWith(AndroidJUnit4::class)
class PhaseInfoTest {
    @get:Rule
    val compose = createComposeRule()

    private var ui by mutableStateOf(TimerUi(Phase.FIRST, 25.minutes, TimerUi.Status.PAUSED, completedToday = 6))

    @Test
    fun portraitPhaseIcon() = checkPhaseIcon(PORTRAIT)

    @Test
    fun landscapePhaseIcon() = checkPhaseIcon(LANDSCAPE)

    /** Full color while running; gray and beside the two bars while paused; the same icon for the two breaks. */
    private fun checkPhaseIcon(size: DpSize) {
        show("en", size)
        val paused = pixels(PomodoroTags.PHASE)
        assertSimilar(dimmed(PAUSED_COLOR), paused.brightest())
        assertTrue("no icon of the paused state", paused.litColumns().last() > paused.width * PAUSED_ICON_START)
        show(Phase.FIRST, TimerUi.Status.RUNNING)
        val work = pixels(PomodoroTags.PHASE)
        assertTrue("running is not brighter", work.brightest().green > paused.brightest().green + MIN_DIFFERENCE)
        assertTrue("icon of the paused state", work.litColumns().last() < work.width * PAUSED_ICON_START)
        show(Phase(PhaseType.SHORT_BREAK, 1), TimerUi.Status.RUNNING)
        val shortBreak = pixels(PomodoroTags.PHASE)
        show(Phase(PhaseType.LONG_BREAK, 4), TimerUi.Status.RUNNING)
        assertTrue(shortBreak.buffer.contentEquals(pixels(PomodoroTags.PHASE).buffer))
        assertTrue(!shortBreak.buffer.contentEquals(work.buffer))
    }

    @Test
    fun portraitPomodorosOfTheCycle() = checkCycle(PORTRAIT)

    @Test
    fun landscapePomodorosOfTheCycle() = checkCycle(LANDSCAPE)

    private fun checkCycle(size: DpSize) {
        show("en", size)
        generateSequence(Phase.FIRST) { it.next() }.take(PHASES).forEach { phase ->
            listOf(TimerUi.Status.PAUSED, TimerUi.Status.RUNNING, TimerUi.Status.FINISHED).forEach { status ->
                show(phase, status)
                val expected = List(Phase.POMODOROS_PER_CYCLE) { it < phase.passedPomodoros }
                assertEquals("$phase $status", expected, coloredPomodoros())
            }
        }
    }

    @Test
    fun theIconsAreVisibleOnBothBackgroundsOfTheFlash() {
        show("en", PORTRAIT)
        show(Phase(PhaseType.SHORT_BREAK, 2), TimerUi.Status.FINISHED)
        compose.mainClock.autoAdvance = false
        val backgrounds = List(2) {
            val phase = pixels(PomodoroTags.PHASE)
            val cycle = pixels(PomodoroTags.CYCLE)
            listOf(phase, cycle).forEach { image ->
                val difference = image.colors().maxOf { abs(it.green - image[0, 0].green) }
                assertTrue("$difference", difference > MIN_DIFFERENCE)
            }
            assertEquals(listOf(true, true, false, false), coloredPomodoros())
            // Past the next change of background, whatever the rounding to frames.
            compose.mainClock.advanceTimeBy((FLASH_HALF_PERIOD + 32.milliseconds).inWholeMilliseconds)
            phase[0, 0]
        }
        assertEquals(setOf(Color.White, Color.Black), backgrounds.toSet())
    }

    /** The wait after the flash: the icon of the next phase, dimmed and without the one of the paused state. */
    @Test
    fun theIconsAreDimmedAfterTheFlash() {
        show("en", PORTRAIT)
        val phase = Phase(PhaseType.SHORT_BREAK, 2)
        show(phase, TimerUi.Status.RUNNING)
        val running = pixels(PomodoroTags.PHASE)
        show(phase, TimerUi.Status.FINISHED, flashing = false)
        assertSimilar(running.brightest(), pixels(PomodoroTags.PHASE).brightest())
        assertTrue(running.litColumns() == pixels(PomodoroTags.PHASE).litColumns())
        assertEquals(listOf(true, true, false, false), coloredPomodoros())
    }

    @Test
    fun englishDescriptions() = checkDescriptions(
        "en",
        listOf("Work, paused", "Short break, running", "Next: Long break, tap to start"),
        "Pomodoro %d of 4",
        "6 pomodoros completed today"
    )

    @Test
    fun italianDescriptions() = checkDescriptions(
        "it",
        listOf("Lavoro, in pausa", "Pausa breve, in corso", "Prossima: Pausa lunga, tocca per iniziare"),
        "Pomodoro %d di 4",
        "6 pomodori completati oggi"
    )

    private fun checkDescriptions(language: String, phases: List<String>, position: String, count: String) {
        show(language, PORTRAIT)
        val states = listOf(
            Phase(PhaseType.WORK, 2) to TimerUi.Status.PAUSED,
            Phase(PhaseType.SHORT_BREAK, 2) to TimerUi.Status.RUNNING,
            Phase(PhaseType.LONG_BREAK, 4) to TimerUi.Status.FINISHED
        )
        states.zip(phases).forEach { (state, description) ->
            show(state.first, state.second)
            describes(PomodoroTags.PHASE, description)
            describes(PomodoroTags.CYCLE, position.format(state.first.cyclePosition))
            describes(PomodoroTags.DAILY_COUNT, count)
        }
    }

    private fun describes(tag: String, description: String) {
        compose.onNodeWithTag(tag, useUnmergedTree = true).assertContentDescriptionEquals(description)
    }

    @Test
    fun theOnlyTextIsTheTime() {
        show("en", PORTRAIT)
        // A finished phase is checked also after the flash, when it waits for the tap.
        val states = TimerUi.Status.entries.map { it to false } + (TimerUi.Status.FINISHED to true)
        states.forEach { (status, flashing) ->
            show(Phase.FIRST, status, flashing)
            val text = SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)
            compose.onNode(text, useUnmergedTree = true).assertTextEquals("25:00")
        }
    }

    /** Whether each of the four pomodoros is red. */
    private fun coloredPomodoros(): List<Boolean> {
        val image = pixels(PomodoroTags.CYCLE)
        val width = image.width / Phase.POMODOROS_PER_CYCLE
        return List(Phase.POMODOROS_PER_CYCLE) { index ->
            val columns = index * width until (index + 1) * width
            columns.any { x -> (0 until image.height).any { y -> image[x, y].isRed() } }
        }
    }

    private fun Color.isRed() = red > green + MIN_DIFFERENCE && red > blue + MIN_DIFFERENCE

    private fun pixels(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).captureToImage().toPixelMap()

    private fun PixelMap.colors() = (0 until width).flatMap { x -> (0 until height).map { y -> this[x, y] } }

    private fun PixelMap.brightest() = colors().maxBy { it.red + it.green + it.blue }

    private fun PixelMap.litColumns() =
        (0 until width).filter { x -> (0 until height).any { y -> this[x, y].green > MIN_DIFFERENCE } }

    private fun dimmed(color: Color) =
        Color(color.red * DIMMED_CONTENT_ALPHA, color.green * DIMMED_CONTENT_ALPHA, color.blue * DIMMED_CONTENT_ALPHA)

    private fun assertSimilar(expected: Color, actual: Color) =
        assertTrue("$actual instead of $expected", abs(expected.green - actual.green) < COLOR_TOLERANCE)

    private fun show(phase: Phase, status: TimerUi.Status, flashing: Boolean = status == TimerUi.Status.FINISHED) {
        ui = ui.copy(phase = phase, status = status, flashing = flashing)
        compose.waitForIdle()
    }

    private fun show(language: String, size: DpSize) = compose.setContent {
        DeviceConfigurationOverride(
            DeviceConfigurationOverride.WindowInsets(WindowInsetsCompat.Builder().build()) then
                DeviceConfigurationOverride.ForcedSize(size) then
                DeviceConfigurationOverride.Locales(LocaleList(language))
        ) {
            PomodoroScreen(ui, false, ScreenActions(onToggle = {}, onToggleSound = {}, onConfirm = {}, onSkip = {}))
        }
    }

    private companion object {
        /** The screen of the Pixel 11 Pro: 1080 x 2410 px at 420 dpi. */
        val PORTRAIT = DpSize(411.dp, 918.dp)
        val LANDSCAPE = DpSize(918.dp, 411.dp)

        /** A whole cycle and the first pomodoro of the next one. */
        const val PHASES = 9

        /** Where the icon of the paused state starts in the width of the phase icon. */
        const val PAUSED_ICON_START = 40f / 68
        const val MIN_DIFFERENCE = 0.15f
        const val COLOR_TOLERANCE = 0.06f
    }
}
