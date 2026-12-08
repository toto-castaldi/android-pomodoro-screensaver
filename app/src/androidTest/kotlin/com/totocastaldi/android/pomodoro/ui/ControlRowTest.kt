package com.totocastaldi.android.pomodoro.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.Locales
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.then
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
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
 * The labels of the control buttons at the size of the reference Pixel (BUG-001): at most two lines, broken only
 * between words, in both orientations and languages, with the three buttons of the same size on one row.
 */
@RunWith(AndroidJUnit4::class)
class ControlRowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun italianPortrait() = check("it", PORTRAIT, ITALIAN)

    @Test
    fun italianLandscape() = check("it", LANDSCAPE, ITALIAN)

    @Test
    fun englishPortrait() = check("en", PORTRAIT, ENGLISH)

    @Test
    fun englishLandscape() = check("en", LANDSCAPE, ENGLISH)

    /** [labels]: those of a paused phase with the sound off, then those of a running phase with the sound on. */
    private fun check(language: String, size: DpSize, labels: Pair<List<String>, List<String>>) {
        var running by mutableStateOf(false)
        compose.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(size) then
                    DeviceConfigurationOverride.Locales(LocaleList(language))
            ) {
                val status = if (running) TimerUi.Status.RUNNING else TimerUi.Status.PAUSED
                PomodoroScreen(
                    TimerUi(Phase.FIRST, 25.minutes, status, completedToday = 3),
                    soundEnabled = running,
                    actions = ScreenActions(onToggle = {}, onToggleSound = {}, onConfirm = {}, onSkip = {})
                )
            }
        }
        labels.first.forEach(::assertReadable)
        assertSameSizeOnOneRow()
        running = true
        labels.second.forEach(::assertReadable)
        assertSameSizeOnOneRow()
    }

    private fun assertReadable(label: String) {
        val results = mutableListOf<TextLayoutResult>()
        val node = compose.onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode()
        checkNotNull(node.config[SemanticsActions.GetTextLayoutResult].action).invoke(results)
        val layout = results.single()
        assertTrue("$label on ${layout.lineCount} lines", layout.lineCount <= 2)
        assertFalse("$label is cut", layout.multiParagraph.didExceedMaxLines)
        for (line in 1 until layout.lineCount) {
            assertTrue("$label broken inside a word", label[layout.getLineStart(line) - 1].isWhitespace())
        }
    }

    private fun assertSameSizeOnOneRow() {
        val buttons = listOf(PomodoroTags.TOGGLE, PomodoroTags.SOUND, PomodoroTags.SKIP)
            .map { compose.onNodeWithTag(it).fetchSemanticsNode() }
        val first = buttons.first()
        buttons.forEach {
            assertEquals(first.positionInRoot.y, it.positionInRoot.y, 1f)
            assertEquals(first.size.width.toFloat(), it.size.width.toFloat(), 1f)
            assertEquals(first.size.height, it.size.height)
        }
    }

    private companion object {
        /** The screen of the Pixel 11 Pro: 1080 x 2410 px at 420 dpi. */
        val PORTRAIT = DpSize(411.dp, 918.dp)
        val LANDSCAPE = DpSize(918.dp, 411.dp)

        val ITALIAN = listOf("Avvia", "Suono off", "Salta fase") to listOf("Pausa", "Suono on", "Salta fase")
        val ENGLISH = listOf("Start", "Sound off", "Skip phase") to listOf("Pause", "Sound on", "Skip phase")
    }
}
