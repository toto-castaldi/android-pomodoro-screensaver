package com.totocastaldi.android.pomodoro.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.totocastaldi.android.pomodoro.R

/**
 * The suggestion to turn the screen of the app (REQ-APP-001): while [visible], a round button with a turning icon in
 * the bottom-right corner, which calls [onRotate]. In portrait it is in the corner, below the centred content; in
 * landscape on the row of the controls, on the left of Skip phase, so that it covers neither the time, nor the phase,
 * nor the controls, whatever their anti burn-in offset. The screensaver does not show it.
 */
@Composable
fun RotationButton(visible: Boolean, onRotate: () -> Unit) {
    BoxWithConstraints(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
    ) {
        val landscape = maxWidth > maxHeight
        AnimatedVisibility(
            visible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = if (landscape) LANDSCAPE_END_PADDING else EDGE_PADDING,
                    bottom = if (landscape) LANDSCAPE_BOTTOM_PADDING else EDGE_PADDING
                )
        ) {
            val turn by rememberInfiniteTransition().animateFloat(
                initialValue = 0f,
                targetValue = QUARTER_TURN,
                animationSpec = infiniteRepeatable(tween(TURN_MILLIS, easing = LinearEasing), RepeatMode.Reverse)
            )
            IconButton(
                onRotate,
                Modifier.size(BUTTON_SIZE).background(BUTTON_COLOR, CircleShape).testTag(PomodoroTags.ROTATE)
            ) {
                Icon(
                    painterResource(R.drawable.ic_screen_rotation),
                    stringResource(R.string.action_rotate),
                    Modifier.size(ICON_SIZE).rotate(-turn),
                    Color.White
                )
            }
        }
    }
}

private val BUTTON_SIZE = 48.dp
private val ICON_SIZE = 24.dp

/** Visible on black and on the white of the flash. */
private val BUTTON_COLOR = Color(DARK_GRAY)

/** From the corner in portrait: as far as the content at rest is from the edges. */
private val EDGE_PADDING = 24.dp

/** In landscape: at the centre of the row of the controls, on the left of Skip phase with a space larger than the anti
 * burn-in offset. */
private val LANDSCAPE_BOTTOM_PADDING = EDGE_PADDING + (CONTROL_SIZE - BUTTON_SIZE) / 2
private val LANDSCAPE_END_PADDING = EDGE_PADDING + CONTROL_SIZE + 16.dp

private const val DARK_GRAY = 0xFF303030
private const val QUARTER_TURN = 90f
private const val TURN_MILLIS = 700
