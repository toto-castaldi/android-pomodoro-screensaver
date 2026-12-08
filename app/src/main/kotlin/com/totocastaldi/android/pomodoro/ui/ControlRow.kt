package com.totocastaldi.android.pomodoro.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.totocastaldi.android.pomodoro.R

/**
 * The three buttons on one row, of the same width and height: Start/Pause, whose label and icon say the action it
 * performs; Sound on/off, whose label and icon say the current state of the end-of-phase sound; Skip phase, which
 * ends the current phase and starts the next one (REQ-TIMER-003).
 */
@Composable
internal fun ControlRow(running: Boolean, soundEnabled: Boolean, actions: ScreenActions) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.widthIn(max = CONTROL_ROW_MAX_WIDTH).fillMaxWidth().height(IntrinsicSize.Min)
    ) {
        val button = Modifier.weight(1f).fillMaxHeight()
        Button(
            onClick = actions.onToggle,
            shape = MaterialTheme.shapes.large,
            contentPadding = CONTROL_PADDING,
            modifier = button.testTag(PomodoroTags.TOGGLE)
        ) {
            ControlLabel(
                toggleIcon(running),
                stringResource(toggleLabel(running))
            )
        }
        OutlinedButton(
            onClick = actions.onToggleSound,
            shape = MaterialTheme.shapes.large,
            contentPadding = CONTROL_PADDING,
            modifier = button.testTag(PomodoroTags.SOUND)
        ) {
            ControlLabel(
                soundIcon(soundEnabled),
                stringResource(soundLabel(soundEnabled))
            )
        }
        OutlinedButton(
            onClick = actions.onSkip,
            shape = MaterialTheme.shapes.large,
            contentPadding = CONTROL_PADDING,
            modifier = button.testTag(PomodoroTags.SKIP)
        ) {
            ControlLabel(R.drawable.ic_skip_next, stringResource(R.string.action_skip))
        }
    }
}

/** The content of a control button: the icon above and the label below, on two lines at most. */
@Composable
private fun ControlLabel(@DrawableRes icon: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, textAlign = TextAlign.Center, maxLines = 2)
    }
}

/** Keeps the buttons from stretching over a wide screen. */
private val CONTROL_ROW_MAX_WIDTH = 400.dp

/** Narrow sides, so the labels have almost the whole width of their button. */
private val CONTROL_PADDING = PaddingValues(horizontal = 8.dp, vertical = 12.dp)

@DrawableRes
internal fun toggleIcon(running: Boolean) = if (running) R.drawable.ic_pause else R.drawable.ic_play

@StringRes
internal fun toggleLabel(running: Boolean) = if (running) R.string.action_pause else R.string.action_start

@DrawableRes
internal fun soundIcon(enabled: Boolean) = if (enabled) R.drawable.ic_volume_up else R.drawable.ic_volume_off

@StringRes
internal fun soundLabel(enabled: Boolean) = if (enabled) R.string.sound_on else R.string.sound_off
