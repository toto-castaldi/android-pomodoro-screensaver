package com.totocastaldi.android.pomodoro.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.totocastaldi.android.pomodoro.R
import com.totocastaldi.android.pomodoro.TimerUi
import com.totocastaldi.android.pomodoro.timer.Phase
import com.totocastaldi.android.pomodoro.timer.PhaseType

/**
 * The icon of the phase (REQ-DREAM-001), gray while paused and then followed by the icon of the paused state, whose
 * space is always taken so that nothing moves. Icon and space are a Start/Pause control. While a phase is finished the
 * icon is the one of the next phase and is not a control.
 */
@Composable
internal fun PhaseIcon(ui: TimerUi, actions: ScreenActions, modifier: Modifier = Modifier) {
    val description = phaseDescription(ui)
    val paused = ui.status == TimerUi.Status.PAUSED
    val color = if (paused) PAUSED_COLOR else LocalContentColor.current
    val icon = if (ui.phase.type == PhaseType.WORK) R.drawable.ic_phase_work else R.drawable.ic_phase_break
    Row(
        verticalAlignment = Alignment.CenterVertically,
        // The control is outside clearAndSetSemantics, which would clear its action.
        modifier = modifier
            .testTag(PomodoroTags.PHASE)
            .startPauseControl(ui.status, actions)
            .clearAndSetSemantics { contentDescription = description }
    ) {
        Icon(painterResource(icon), null, Modifier.size(PHASE_ICON_SIZE), color)
        if (paused) {
            Icon(painterResource(R.drawable.ic_paused), null, Modifier.size(PAUSED_ICON_SIZE), color)
        } else {
            Spacer(Modifier.size(PAUSED_ICON_SIZE))
        }
    }
}

/**
 * The pomodoros of the cycle, colored those already passed (REQ-DREAM-001), then the number of those completed today,
 * absent when there are none (REQ-TIMER-004).
 */
@Composable
internal fun PomodoroCount(ui: TimerUi) {
    val position = stringResource(R.string.cycle_position, ui.phase.cyclePosition, Phase.POMODOROS_PER_CYCLE)
    val completed = pluralStringResource(R.plurals.daily_count_description, ui.completedToday, ui.completedToday)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = TOMATO_SIZE)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(TOMATO_SPACING),
            modifier = Modifier.testTag(PomodoroTags.CYCLE).clearAndSetSemantics { contentDescription = position }
        ) {
            repeat(Phase.POMODOROS_PER_CYCLE) {
                val icon = if (it < ui.phase.passedPomodoros) R.drawable.ic_tomato else R.drawable.ic_tomato_gray
                Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(TOMATO_SIZE))
            }
        }
        if (ui.completedToday > 0) {
            Spacer(Modifier.width(COUNT_SPACING))
            Text(
                stringResource(R.string.daily_count_number, ui.completedToday),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                modifier = Modifier.testTag(PomodoroTags.DAILY_COUNT).clearAndSetSemantics {
                    contentDescription = completed
                }
            )
        }
    }
}

/** The phase and its state: running, paused, or finished, with the next phase and the invitation to tap. */
@Composable
private fun phaseDescription(ui: TimerUi): String {
    val type = stringResource(phaseName(ui.phase.type))
    val (phase, state) = when (ui.status) {
        TimerUi.Status.RUNNING -> type to R.string.running
        TimerUi.Status.PAUSED -> type to R.string.paused
        TimerUi.Status.FINISHED -> stringResource(R.string.next_phase, type) to R.string.tap_to_start
    }
    return stringResource(R.string.phase_and_state, phase, stringResource(state))
}

private fun phaseName(type: PhaseType) = when (type) {
    PhaseType.WORK -> R.string.phase_work
    PhaseType.SHORT_BREAK -> R.string.phase_short_break
    PhaseType.LONG_BREAK -> R.string.phase_long_break
}

private val PHASE_ICON_SIZE = 40.dp
internal val PAUSED_ICON_SIZE = 28.dp
internal val TOMATO_SIZE = 28.dp
private val TOMATO_SPACING = 4.dp
private val COUNT_SPACING = 12.dp

private const val GRAY = 0xFF808080
internal val PAUSED_COLOR = Color(GRAY)
