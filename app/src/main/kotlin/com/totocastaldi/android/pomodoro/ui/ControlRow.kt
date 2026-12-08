package com.totocastaldi.android.pomodoro.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.totocastaldi.android.pomodoro.R

/** The controls on one row: [SoundControl] on the left, [TimerControls] on the right (REQ-DREAM-003). */
@Composable
internal fun ControlRow(running: Boolean, soundEnabled: Boolean, actions: ScreenActions) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.widthIn(max = CONTROL_ROW_MAX_WIDTH).fillMaxWidth()
    ) {
        SoundControl(soundEnabled, actions)
        TimerControls(running, actions)
    }
}

/** Sound on/off: the icon says the state of the end-of-phase sound, and only here is colored (REQ-ALERT-002). */
@Composable
internal fun SoundControl(enabled: Boolean, actions: ScreenActions, modifier: Modifier = Modifier) {
    ControlIcon(
        if (enabled) R.drawable.ic_volume_up else R.drawable.ic_volume_off,
        if (enabled) R.string.sound_on else R.string.sound_off,
        actions.onToggleSound,
        modifier.testTag(PomodoroTags.SOUND),
        tint = if (enabled) SOUND_ON_COLOR else LocalContentColor.current
    )
}

/**
 * Start/Pause, whose icon says the action it performs, and Skip phase, which ends the current phase and starts the
 * next one (REQ-TIMER-003). Their color does not depend on the state of the timer.
 */
@Composable
internal fun TimerControls(running: Boolean, actions: ScreenActions, modifier: Modifier = Modifier) {
    Row(modifier) {
        ControlIcon(
            if (running) R.drawable.ic_pause else R.drawable.ic_play,
            if (running) R.string.action_pause else R.string.action_start,
            actions.onToggle,
            Modifier.testTag(PomodoroTags.TOGGLE)
        )
        ControlIcon(
            R.drawable.ic_skip_next,
            R.string.action_skip,
            actions.onSkip,
            Modifier.testTag(PomodoroTags.SKIP)
        )
    }
}

/** A control: an icon without background or border, whose label is its accessibility description. */
@Composable
private fun ControlIcon(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    onClick: () -> Unit,
    modifier: Modifier,
    tint: Color = LocalContentColor.current
) {
    IconButton(onClick, modifier.size(CONTROL_SIZE)) {
        Icon(painterResource(icon), stringResource(label), Modifier.size(CONTROL_ICON_SIZE), tint)
    }
}

/** The touch area of a control. */
internal val CONTROL_SIZE = 56.dp

private val CONTROL_ICON_SIZE = 32.dp

/** Keeps the controls near each other on a wide screen. */
private val CONTROL_ROW_MAX_WIDTH = 400.dp

private const val AMBER = 0xFFFFA726
internal val SOUND_ON_COLOR = Color(AMBER)
