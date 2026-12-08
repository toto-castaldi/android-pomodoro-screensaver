package com.totocastaldi.android.pomodoro.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import com.totocastaldi.android.pomodoro.R
import com.totocastaldi.android.pomodoro.TimerUi
import com.totocastaldi.android.pomodoro.timer.Phase
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The content on a wide screen (REQ-DREAM-003): the remaining time, as large as the space allows, above one row with
 * the sound control, the information on the phase at the center of the screen, and the timer controls.
 */
@Composable
internal fun LandscapeContent(ui: TimerUi, soundEnabled: Boolean, actions: ScreenActions, modifier: Modifier) {
    Column(modifier.fillMaxSize()) {
        LargeTime(formatMinutesSeconds(ui.remaining), Modifier.weight(1f).fillMaxWidth())
        Spacer(Modifier.height(ROW_SPACING))
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().heightIn(min = CONTROL_SIZE)) {
            val controls = ui.status != TimerUi.Status.FINISHED
            if (controls) SoundControl(soundEnabled, actions, Modifier.align(Alignment.CenterStart))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().phaseInfoPadding(controls)) {
                PhaseInfo(ui)
            }
            if (controls) {
                TimerControls(
                    ui.status == TimerUi.Status.RUNNING,
                    actions,
                    Modifier.align(Alignment.CenterEnd)
                )
            }
        }
    }
}

/**
 * Keeps the information on the phase off the [controls], if they are shown, and at the center of the screen: the
 * camera cutout, when it is on a side, moves the center of the row away from it.
 */
@Composable
private fun Modifier.phaseInfoPadding(controls: Boolean): Modifier {
    val cutout = WindowInsets.displayCutout.asPaddingValues()
    val direction = LocalLayoutDirection.current
    val startMinusEnd = cutout.calculateEndPadding(direction) - cutout.calculateStartPadding(direction)
    val minStart = if (controls) CONTROL_SIZE + ROW_SPACING else 0.dp
    val minEnd = if (controls) CONTROL_SIZE * 2 + ROW_SPACING else 0.dp
    val end = max(minEnd, minStart - startMinusEnd)
    return padding(start = end + startMinusEnd, end = end)
}

/** The phase type and its state, the position in the cycle and the daily count, smaller if the space is not enough. */
@Composable
private fun PhaseInfo(ui: TimerUi) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.shrinkToFitWidth()) {
        Text(
            phaseLine(ui),
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            modifier = Modifier.testTag(PomodoroTags.PHASE)
        )
        Spacer(Modifier.width(ROW_SPACING))
        Text(
            stringResource(R.string.cycle_position, ui.phase.cyclePosition, Phase.POMODOROS_PER_CYCLE),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            modifier = Modifier.testTag(PomodoroTags.CYCLE)
        )
        // An empty count takes no space, so the rest stays at the center.
        if (ui.completedToday > 0) Spacer(Modifier.width(ROW_SPACING))
        DailyCountRow(ui.completedToday)
    }
}

/** Scales down the content, measured at its own size, when it is wider than the available width. */
private fun Modifier.shrinkToFitWidth() = layout { measurable, constraints ->
    val content = measurable.measure(Constraints())
    val scale = min(1f, constraints.maxWidth.toFloat() / content.width)
    layout((content.width * scale).toInt(), (content.height * scale).roundToInt()) {
        content.placeWithLayer(0, 0) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

/**
 * The [time] on the largest size that fits. The text takes only the height of its digits, without the space that the
 * font reserves above and below them, so the height of the screen limits the size as little as possible.
 */
@Composable
private fun LargeTime(time: String, modifier: Modifier) {
    val style = MaterialTheme.typography.displayLarge.copy(
        lineHeight = TextUnit.Unspecified,
        letterSpacing = 0.sp,
        // Digits of the same width: the size does not change with the time.
        fontFeatureSettings = "tnum"
    )
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(contentAlignment = Alignment.Center, modifier = modifier) {
        val density = LocalDensity.current
        val fontSize = remember(constraints, density, style, measurer) {
            with(density) {
                // The width is not exactly proportional to the size: it is measured again at each smaller size.
                var size = floor(constraints.maxHeight / TIME_HEIGHT_EM)
                do {
                    val width = measurer.measure("00:00", style.copy(fontSize = size.toSp())).size.width
                    val fits = width <= constraints.maxWidth
                    if (!fits) size = min(size - 1, floor(size * constraints.maxWidth / width))
                } while (!fits && size > 1)
                size.toSp()
            }
        }
        Text(
            time,
            style = style.copy(fontSize = fontSize),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .testTag(PomodoroTags.REMAINING)
                .layout { measurable, constraints ->
                    val text = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                    val em = fontSize.toPx()
                    val baseline = (em * TIME_BASELINE_EM).roundToInt()
                    layout(text.width, (em * TIME_HEIGHT_EM).toInt()) {
                        text.place(0, baseline - text[FirstBaseline])
                    }
                }
        )
    }
}

/** The phase type and, unless it is running, its state: paused, or finished and waiting for the tap. */
@Composable
private fun phaseLine(ui: TimerUi): String {
    val phase = stringResource(phaseName(ui.phase.type))
    return when (ui.status) {
        TimerUi.Status.RUNNING -> phase

        TimerUi.Status.PAUSED -> stringResource(R.string.phase_and_state, phase, stringResource(R.string.paused))

        TimerUi.Status.FINISHED -> stringResource(
            R.string.phase_and_state,
            stringResource(R.string.next_phase, phase),
            stringResource(R.string.tap_to_start)
        )
    }
}

private val ROW_SPACING = 16.dp

/** Digits are about 0.71 em high and have nothing below the baseline: a little space is left on both sides. */
private const val TIME_HEIGHT_EM = 0.77f
private const val TIME_BASELINE_EM = 0.74f
