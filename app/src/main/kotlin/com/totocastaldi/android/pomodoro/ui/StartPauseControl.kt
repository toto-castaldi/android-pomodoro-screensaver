package com.totocastaldi.android.pomodoro.ui

import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.totocastaldi.android.pomodoro.R
import com.totocastaldi.android.pomodoro.TimerUi

/**
 * Makes the remaining time or the icon of the phase a Start/Pause control (REQ-DREAM-001), except while a phase is
 * finished, when a tap anywhere confirms it. The element does not change, not even while pressed. For accessibility
 * the action is the label of the click, not a content description: that would replace the time or the phase.
 */
@Composable
internal fun Modifier.startPauseControl(status: TimerUi.Status, actions: ScreenActions): Modifier {
    val action = when (status) {
        TimerUi.Status.RUNNING -> R.string.action_pause
        TimerUi.Status.PAUSED -> R.string.action_start
        TimerUi.Status.FINISHED -> return this
    }
    return clickable(
        interactionSource = null,
        indication = null,
        onClickLabel = stringResource(action),
        role = Role.Button,
        onClick = actions.onToggle
    )
}
