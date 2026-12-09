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

/** The controls on one row: [SoundControl] on the left, [SkipControl] on the right (REQ-DREAM-003). */
@Composable
internal fun ControlRow(soundEnabled: Boolean, actions: ScreenActions) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.widthIn(max = CONTROL_ROW_MAX_WIDTH).fillMaxWidth()
    ) {
        SoundControl(soundEnabled, actions)
        SkipControl(actions)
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
 * Skip phase, which ends the current phase and starts the next one (REQ-TIMER-003). Its color does not depend on the
 * state of the timer.
 */
@Composable
internal fun SkipControl(actions: ScreenActions, modifier: Modifier = Modifier) {
    ControlIcon(R.drawable.ic_skip_next, R.string.action_skip, actions.onSkip, modifier.testTag(PomodoroTags.SKIP))
}

/**
 * The button with three dots that opens the settings, shown only by the app opened from the launcher (REQ-APP-001).
 * Its color does not depend on the state of the timer.
 */
@Composable
internal fun SettingsControl(onSettings: () -> Unit, modifier: Modifier = Modifier) {
    ControlIcon(R.drawable.ic_more_vert, R.string.action_settings, onSettings, modifier.testTag(PomodoroTags.SETTINGS))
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
