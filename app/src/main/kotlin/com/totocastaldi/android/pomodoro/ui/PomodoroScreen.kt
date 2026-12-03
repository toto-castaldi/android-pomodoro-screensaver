package com.totocastaldi.android.pomodoro.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.totocastaldi.android.pomodoro.R
import com.totocastaldi.android.pomodoro.TimerUi
import com.totocastaldi.android.pomodoro.roundUpToSeconds
import com.totocastaldi.android.pomodoro.timer.Phase
import com.totocastaldi.android.pomodoro.timer.PhaseType
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * The screensaver: remaining time, phase type, position in the cycle and the Start/Pause button (REQ-DREAM-001).
 * A finished phase shows the next one and waits for a tap anywhere, which [onConfirm] passes on. Before the saved
 * state is read, [ui] is null and the screen is black.
 */
@Composable
fun PomodoroScreen(ui: TimerUi?, onToggle: () -> Unit, onConfirm: () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(background = Color.Black, surface = Color.Black)) {
        Surface(modifier = Modifier.fillMaxSize().testTag(PomodoroTags.SCREEN)) {
            if (ui != null) {
                val finished = ui.status == TimerUi.Status.FINISHED
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (finished) Modifier.clickable(onClick = onConfirm) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    TimerContent(ui, onToggle)
                }
            }
        }
    }
}

@Composable
private fun TimerContent(ui: TimerUi, onToggle: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(24.dp)
    ) {
        val phase = stringResource(phaseName(ui.phase.type))
        Text(
            if (ui.status == TimerUi.Status.FINISHED) stringResource(R.string.next_phase, phase) else phase,
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            formatMinutesSeconds(ui.remaining),
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier.testTag(PomodoroTags.REMAINING)
        )
        Text(
            stringResource(R.string.cycle_position, ui.phase.cyclePosition, Phase.POMODOROS_PER_CYCLE),
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(24.dp))
        if (ui.status == TimerUi.Status.FINISHED) {
            Text(stringResource(R.string.tap_to_start), style = MaterialTheme.typography.titleLarge)
        } else {
            val running = ui.status == TimerUi.Status.RUNNING
            // The line stays in the layout while running, so the button does not move.
            Text(
                stringResource(R.string.paused),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.alpha(if (running) 0f else 1f)
            )
            Spacer(Modifier.height(16.dp))
            ToggleButton(running, onToggle)
        }
    }
}

/** The Start/Pause button: label and icon say the action it performs. */
@Composable
private fun ToggleButton(running: Boolean, onToggle: () -> Unit) {
    Button(onClick = onToggle, modifier = Modifier.testTag(PomodoroTags.TOGGLE)) {
        Icon(
            painterResource(if (running) R.drawable.ic_pause else R.drawable.ic_play),
            contentDescription = null,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(stringResource(if (running) R.string.action_pause else R.string.action_start))
    }
}

private fun phaseName(type: PhaseType) = when (type) {
    PhaseType.WORK -> R.string.phase_work
    PhaseType.SHORT_BREAK -> R.string.phase_short_break
    PhaseType.LONG_BREAK -> R.string.phase_long_break
}

/** A duration as mm:ss, seconds rounded up: a phase shows 00:00 only when its time is over. */
fun formatMinutesSeconds(duration: Duration): String = duration.roundUpToSeconds().toComponents { minutes, seconds, _ ->
    String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
}

@Preview
@Composable
private fun PomodoroScreenPreview() {
    PomodoroScreen(TimerUi(Phase.FIRST, 25.minutes, TimerUi.Status.PAUSED), onToggle = {}, onConfirm = {})
}
