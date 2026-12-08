package com.totocastaldi.android.pomodoro.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.totocastaldi.android.pomodoro.R
import com.totocastaldi.android.pomodoro.TimerUi
import com.totocastaldi.android.pomodoro.timer.Phase
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The content on a wide screen (REQ-DREAM-003): the remaining time, as large as the space allows, above one row with
 * the phase type and its state, the position in the cycle, the daily count and the buttons, which are icons only.
 */
@Composable
internal fun LandscapeContent(ui: TimerUi, soundEnabled: Boolean, actions: ScreenActions, modifier: Modifier) {
    Column(modifier.fillMaxSize()) {
        LargeTime(formatMinutesSeconds(ui.remaining), Modifier.weight(1f).fillMaxWidth())
        Spacer(Modifier.height(ROW_SPACING))
        Row(
            horizontalArrangement = Arrangement.spacedBy(ROW_SPACING),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().heightIn(min = ICON_BUTTON_SIZE)
        ) {
            // The phase takes the space left by the rest of the row, which does not move when its text changes.
            Text(
                phaseLine(ui),
                style = MaterialTheme.typography.titleLarge.copy(lineHeight = PHASE_LINE_HEIGHT),
                autoSize = TextAutoSize.StepBased(minFontSize = PHASE_MIN_SIZE, maxFontSize = PHASE_MAX_SIZE),
                maxLines = 1,
                modifier = Modifier.weight(1f).testTag(PomodoroTags.PHASE)
            )
            Text(
                stringResource(R.string.cycle_position, ui.phase.cyclePosition, Phase.POMODOROS_PER_CYCLE),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                modifier = Modifier.testTag(PomodoroTags.CYCLE)
            )
            DailyCountRow(ui.completedToday)
            if (ui.status != TimerUi.Status.FINISHED) {
                IconControls(ui.status == TimerUi.Status.RUNNING, soundEnabled, actions)
            }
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

/** The buttons of [ControlRow] as icons, whose labels are their accessibility descriptions. */
@Composable
private fun IconControls(running: Boolean, soundEnabled: Boolean, actions: ScreenActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val button = Modifier.size(ICON_BUTTON_SIZE)
        val shape = MaterialTheme.shapes.large
        FilledIconButton(actions.onToggle, button.testTag(PomodoroTags.TOGGLE), shape = shape) {
            ControlIcon(toggleIcon(running), stringResource(toggleLabel(running)))
        }
        OutlinedIconButton(actions.onToggleSound, button.testTag(PomodoroTags.SOUND), shape = shape) {
            ControlIcon(soundIcon(soundEnabled), stringResource(soundLabel(soundEnabled)))
        }
        OutlinedIconButton(actions.onSkip, button.testTag(PomodoroTags.SKIP), shape = shape) {
            ControlIcon(R.drawable.ic_skip_next, stringResource(R.string.action_skip))
        }
    }
}

@Composable
private fun ControlIcon(@DrawableRes icon: Int, description: String) {
    Icon(painterResource(icon), contentDescription = description, modifier = Modifier.size(28.dp))
}

private val ROW_SPACING = 16.dp
private val ICON_BUTTON_SIZE = 56.dp

private val PHASE_MIN_SIZE = 12.sp
private val PHASE_MAX_SIZE = 22.sp
private val PHASE_LINE_HEIGHT = 1.3.em

/** Digits are about 0.71 em high and have nothing below the baseline: a little space is left on both sides. */
private const val TIME_HEIGHT_EM = 0.77f
private const val TIME_BASELINE_EM = 0.74f
