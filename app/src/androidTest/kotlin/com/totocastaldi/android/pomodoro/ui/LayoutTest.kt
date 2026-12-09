package com.totocastaldi.android.pomodoro.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.Locales
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.then
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.totocastaldi.android.pomodoro.AlertSetting
import com.totocastaldi.android.pomodoro.FlashDuration
import com.totocastaldi.android.pomodoro.TimerSession
import com.totocastaldi.android.pomodoro.TimerUi
import com.totocastaldi.android.pomodoro.timer.Clock
import com.totocastaldi.android.pomodoro.timer.Phase
import com.totocastaldi.android.pomodoro.timer.PhaseDurations
import com.totocastaldi.android.pomodoro.timer.PhaseType
import com.totocastaldi.android.pomodoro.timer.PomodoroTimer
import kotlin.math.max
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The screen in portrait and in landscape (REQ-DREAM-003): every element is whole and none overlaps another. */
@RunWith(AndroidJUnit4::class)
class LayoutTest {
    @get:Rule
    val compose = createComposeRule()

    private var size by mutableStateOf(PORTRAIT)

    @Test
    fun italianPortrait() = checkEveryState("it", PORTRAIT)

    @Test
    fun englishPortrait() = checkEveryState("en", PORTRAIT)

    @Test
    fun italianLandscape() = checkEveryState("it", LANDSCAPE)

    @Test
    fun englishLandscape() = checkEveryState("en", LANDSCAPE)

    @Test
    fun italianLandscapeBesideTheCutout() = checkEveryState("it", LANDSCAPE_BESIDE_CUTOUT)

    @Test
    fun italianLandscapeWithLargerText() = checkEveryState("it", LANDSCAPE_BESIDE_CUTOUT, fontScale = 1.3f)

    @Test
    fun italianLandscapeWithTheCutoutOnTheLeft() = checkEveryState("it", LANDSCAPE, cutout = Insets.of(CUTOUT, 0, 0, 0))

    @Test
    fun italianLandscapeWithTheCutoutOnTheRight() =
        checkEveryState("it", LANDSCAPE, cutout = Insets.of(0, 0, CUTOUT, 0))

    @Test
    fun italianLandscapeWithTheCutoutAndLargerText() =
        checkEveryState("it", LANDSCAPE, fontScale = 1.3f, cutout = Insets.of(0, 0, CUTOUT, 0))

    @Test
    fun appPortraitWithTheSettingsButton() = checkEveryState("it", PORTRAIT, settings = true)

    @Test
    fun appLandscapeWithTheSettingsButton() = checkEveryState("en", LANDSCAPE, settings = true)

    @Test
    fun appLandscapeWithTheSettingsButtonBesideTheCutoutAndLargerText() =
        checkEveryState("it", LANDSCAPE, fontScale = 1.3f, cutout = Insets.of(0, 0, CUTOUT, 0), settings = true)

    @Test
    fun nothingMovesInPortraitWithTheState() = checkNothingMoves(PORTRAIT)

    @Test
    fun nothingMovesInLandscapeWithTheState() = checkNothingMoves(LANDSCAPE)

    @Test
    fun nothingMovesInTheAppInPortraitWithTheState() = checkNothingMoves(PORTRAIT, settings = true)

    @Test
    fun nothingMovesInTheAppInLandscapeWithTheState() = checkNothingMoves(LANDSCAPE, settings = true)

    /** The icon of the paused state, and in the app the settings button, come and go without moving anything. */
    private fun checkNothingMoves(size: DpSize, settings: Boolean = false) {
        var status by mutableStateOf(TimerUi.Status.PAUSED)
        compose.setContent {
            Device("it", size) { Screen(TimerUi(Phase.FIRST, 25.minutes, status, completedToday = 3), settings) }
        }
        val paused = ELEMENTS.associateWith { bounds(it) }
        status = TimerUi.Status.RUNNING
        compose.waitForIdle()
        assertEquals(paused, ELEMENTS.associateWith { bounds(it) })
        status = TimerUi.Status.FINISHED
        compose.waitForIdle()
        // The alert centres its content on its own: the rounding may differ by a pixel.
        INFO.forEach { assertTrue(it, (paused.getValue(it).topLeft - bounds(it).topLeft).getDistance() < 2f) }
    }

    /** The whole life of a phase while the screen rotates: the time and the state come from the session only. */
    @Test
    fun rotatingChangesNeitherTheTimeNorTheStateAndTheAlertAndTheTransitionCoverTheScreen() {
        var now = Duration.ZERO
        val durations = PhaseDurations.STANDARD
        val alert = AlertSetting(flash = FlashDuration.SECONDS_5)
        val session = TimerSession(durations, Clock { now }, PomodoroTimer.restore(null, durations), alert) {}
        val actions = ScreenActions(session::toggle, session.sound::toggle, session::confirm, session::skip)
        compose.setContent {
            Device("it", size) { PomodoroScreen(session.ui, session.sound.enabled, actions) }
        }
        compose.onNodeWithTag(PomodoroTags.REMAINING).performClick()
        now += 90.seconds
        session.tick()
        inBothOrientations {
            assertEquals(TimerUi.Status.RUNNING, session.ui.status)
            compose.onNodeWithTag(PomodoroTags.REMAINING).assertTextEquals("23:30")
        }
        now += 25.minutes
        session.tick()
        inBothOrientations {
            assertEquals(TimerUi.Status.FINISHED, session.ui.status)
            assertCoversTheScreen(PomodoroTags.ALERT)
        }
        // At the end of the flash of a pomodoro the animation plays by itself over the stopped break.
        now += 5.seconds
        session.tick()
        inBothOrientations {
            assertEquals(TimerUi.Status.PAUSED, session.ui.status)
            assertTrue(session.ui.transition)
            assertCoversTheScreen(PomodoroTags.TRANSITION)
        }
        compose.onNodeWithTag(PomodoroTags.TRANSITION).performClick()
        compose.onNodeWithTag(PomodoroTags.REMAINING).performClick()
        now += 5.minutes + 5.seconds
        session.tick()
        session.tick()
        now += 5.seconds
        session.tick()
        // At the end of the flash of a break the animation plays by itself over the stopped pomodoro.
        inBothOrientations {
            assertEquals(TimerUi.Status.PAUSED, session.ui.status)
            assertTrue(session.ui.transition)
            assertCoversTheScreen(PomodoroTags.TRANSITION)
        }
    }

    private fun inBothOrientations(check: () -> Unit) = listOf(PORTRAIT, LANDSCAPE, PORTRAIT).forEach {
        size = it
        compose.waitForIdle()
        check()
    }

    private fun assertCoversTheScreen(tag: String) = assertEquals(bounds(PomodoroTags.SCREEN), bounds(tag))

    /**
     * Every state of the screen: of the screensaver, or of the app with the [settings] button, shown and whole in
     * portrait and landscape, but not while a phase is finished (REQ-APP-001).
     */
    private fun checkEveryState(
        language: String,
        size: DpSize,
        fontScale: Float = 1f,
        cutout: Insets = Insets.NONE,
        settings: Boolean = false
    ) {
        var ui by mutableStateOf(TimerUi(Phase.FIRST, 25.minutes, TimerUi.Status.PAUSED, completedToday = 0))
        compose.setContent { Device(language, size, fontScale, cutout) { Screen(ui, settings) } }
        val phases = listOf(Phase.FIRST, Phase(PhaseType.SHORT_BREAK, 1), Phase(PhaseType.LONG_BREAK, 4))
        for (phase in phases) {
            // A finished phase is checked also after the flash, when it waits for the tap.
            for ((status, flashing) in TimerUi.Status.entries.map { it to false } + (TimerUi.Status.FINISHED to true)) {
                for (count in listOf(0, 6, 12)) {
                    ui = TimerUi(phase, 25.minutes, status, completedToday = count, flashing = flashing)
                    compose.waitForIdle()
                    checkLayout("$ui", size.width > size.height, cutout, settings)
                    val shown = settings && status != TimerUi.Status.FINISHED
                    assertEquals("$ui: settings button", shown, node(PomodoroTags.SETTINGS) != null)
                }
            }
        }
    }

    private fun checkLayout(case: String, landscape: Boolean, cutout: Insets, settings: Boolean) {
        val screen = bounds(PomodoroTags.SCREEN)
        val elements = (ELEMENTS + PomodoroTags.SETTINGS).mapNotNull { tag -> node(tag)?.let { tag to it } }
            .filterNot { (_, node) -> node.size.width == 0 }.toMap()
        elements.forEach { (tag, node) ->
            val bounds = node.bounds()
            assertTrue("$case: $tag $bounds outside $screen", screen.contains(bounds))
            node.textLayout()?.let { assertFalse("$case: $tag ${node.size} is cut: ${it.describe()}", it.isCut()) }
        }
        val list = elements.mapValues { it.value.bounds() }.toList()
        list.forEachIndexed { i, (tag, bounds) ->
            list.drop(i + 1).forEach { (other, otherBounds) ->
                assertFalse("$case: $tag $bounds overlaps $other $otherBounds", bounds.overlaps(otherBounds))
            }
        }
        if (landscape) {
            // With the settings button, the same space is left on both sides of the time.
            val besideTheTime = if (settings) with(compose.density) { 2 * CONTROL_SIZE.toPx() } else 0f
            checkLandscape(
                case,
                elements.mapValues { it.value.bounds() },
                screen,
                cutout.left + cutout.right + besideTheTime
            )
        }
    }

    /** [unavailable]: the width, in px, where the time cannot be (camera cutout, space beside it). */
    private fun checkLandscape(case: String, elements: Map<String, Rect>, screen: Rect, unavailable: Float) {
        val info = INFO.mapNotNull { elements[it] }
        val infoCentre = (info.minOf { it.left } + info.maxOf { it.right }) / 2
        assertEquals("$case: the information is not at the centre", screen.center.x, infoCentre, 2f)
        val time = elements.getValue(PomodoroTags.REMAINING)
        // The settings button is beside the time, at the top end.
        val row = elements - PomodoroTags.REMAINING - PomodoroTags.SETTINGS
        val rowTop = row.values.minOf { it.top }
        val rowCentre = row.getValue(PomodoroTags.PHASE).center.y
        row.forEach { (tag, bounds) ->
            assertTrue("$case: $tag beside the time", bounds.top >= time.bottom)
            assertEquals("$case: $tag out of the row", rowCentre, bounds.center.y, 2f)
        }
        val widthFill = time.width / (screen.width - unavailable)
        val heightFill = time.height / (rowTop - screen.top)
        assertTrue(
            "$case: the time $time fills $widthFill x $heightFill of $screen",
            max(widthFill, heightFill) >= MIN_TIME_FILL && widthFill >= MIN_TIME_WIDTH
        )
    }

    private fun node(tag: String): SemanticsNode? =
        compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().singleOrNull()

    private fun bounds(tag: String) = checkNotNull(node(tag)) { "no $tag" }.bounds()

    /** Not clipped at the edges of the screen, so that what is outside it is detected. */
    private fun SemanticsNode.bounds(): Rect {
        // The size does not include the scale of a content that is shrunk to fit.
        val inner = layoutInfo.coordinates
        val scale = inner.findRootCoordinates().localBoundingBoxOf(inner, clipBounds = false).width / inner.size.width
        return Rect(positionInRoot, size.toSize() * if (scale < 1f) scale else 1f)
    }

    private fun SemanticsNode.textLayout(): TextLayoutResult? {
        val results = mutableListOf<TextLayoutResult>()
        config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.singleOrNull()
    }

    /** [TextLayoutResult.hasVisualOverflow] of the semantics is also true for a fraction of a pixel. */
    private fun TextLayoutResult.isCut() = multiParagraph.didExceedMaxLines ||
        multiParagraph.height > size.height + 1 ||
        (0 until lineCount).any { getLineRight(it) - getLineLeft(it) > size.width + 1 }

    private fun TextLayoutResult.describe() = "$size, $lineCount lines, height ${multiParagraph.height}, " +
        "last from ${getLineLeft(lineCount - 1)} to ${getLineRight(lineCount - 1)}"

    private fun Rect.contains(other: Rect) =
        other.left >= left && other.top >= top && other.right <= right && other.bottom <= bottom

    @Composable
    private fun Device(
        language: String,
        size: DpSize,
        fontScale: Float = 1f,
        cutout: Insets = Insets.NONE,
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

    @Composable
    private fun Screen(ui: TimerUi, settings: Boolean = false) = PomodoroScreen(
        ui,
        soundEnabled = false,
        ScreenActions(
            onToggle = {},
            onToggleSound = {},
            onConfirm = {},
            onSkip = {},
            onSettings = if (settings) ({}) else null
        )
    )

    private companion object {
        /** The screen of the Pixel 11 Pro: 1080 x 2410 px at 420 dpi. */
        val PORTRAIT = DpSize(411.dp, 918.dp)
        val LANDSCAPE = DpSize(918.dp, 411.dp)

        /** What is left of the landscape screen beside the 172 px of the camera cutout. */
        val LANDSCAPE_BESIDE_CUTOUT = DpSize(852.dp, 411.dp)

        /** The time reaches the margins of the space above the row in at least one direction. */
        const val MIN_TIME_FILL = 0.8f
        const val MIN_TIME_WIDTH = 0.75f

        /** The camera cutout of the Pixel, in px. */
        const val CUTOUT = 172

        val INFO = listOf(PomodoroTags.PHASE, PomodoroTags.CYCLE, PomodoroTags.DAILY_COUNT)

        val ELEMENTS = listOf(
            PomodoroTags.REMAINING,
            PomodoroTags.PHASE,
            PomodoroTags.CYCLE,
            PomodoroTags.DAILY_COUNT,
            PomodoroTags.SOUND,
            PomodoroTags.SKIP
        )
    }
}
