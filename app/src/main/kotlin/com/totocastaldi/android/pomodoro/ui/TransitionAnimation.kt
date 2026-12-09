package com.totocastaldi.android.pomodoro.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.totocastaldi.android.pomodoro.PomodoroAnimation
import com.totocastaldi.android.pomodoro.R
import com.totocastaldi.android.pomodoro.TimerSession
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

/**
 * The transition animation after a confirmed phase, on the black screen: after a pomodoro of work
 * ([backToWork] false) the [animation] chosen by the user (REQ-ALERT-003, REQ-ALERT-004), saying that the break
 * started only if [breakStarted], that is after a tap and not after the end of a timed flash, when the break stays
 * stopped; after a break ([backToWork] true) the one of the end of a break (REQ-ALERT-005). The lit pixels move over
 * the whole screen and every colour fades in and out smoothly, with no flash and no sound. It lasts
 * [TimerSession.TRANSITION_DURATION], which the session ends by its clock; a tap anywhere calls [onTap].
 */
@Composable
fun TransitionAnimation(animation: PomodoroAnimation, breakStarted: Boolean, backToWork: Boolean, onTap: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            1f,
            tween(TimerSession.TRANSITION_DURATION.inWholeMilliseconds.toInt(), easing = LinearEasing)
        )
    }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onTap)
            .testTag(PomodoroTags.TRANSITION),
        contentAlignment = Alignment.Center
    ) {
        if (backToWork) {
            BackToWorkAnimation(progress::value)
        } else {
            when (animation) {
                PomodoroAnimation.RINGS -> RingsAnimation(progress::value, breakStarted)
                PomodoroAnimation.WATER -> WaterAnimation(progress::value, breakStarted)
                PomodoroAnimation.STRETCH -> StretchAnimation(progress::value, breakStarted)
                PomodoroAnimation.EYES -> EyesAnimation(progress::value, breakStarted)
            }
        }
    }
}

/**
 * Tomato red rings grow from the centre beyond the corners while «Pomodoro completed» rises from the bottom edge to
 * the top one. [progress] goes from 0 to 1.
 */
@Composable
private fun BoxWithConstraintsScope.RingsAnimation(progress: () -> Float, breakStarted: Boolean) {
    val travel = constraints.maxHeight.toFloat()
    Canvas(Modifier.fillMaxSize()) {
        val maxRadius = hypot(size.width, size.height) / 2
        val p = progress()
        repeat(RINGS) { i ->
            val local = ((p - i * RING_DELAY) / RING_SPAN).coerceIn(0f, 1f)
            if (local > 0f && local < 1f) {
                drawCircle(
                    color = TOMATO.copy(alpha = RING_ALPHA * sin(PI * local).toFloat()),
                    radius = local * maxRadius,
                    center = Offset(size.width / 2, size.height / 2),
                    style = Stroke(width = RING_WIDTH.toPx())
                )
            }
        }
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.graphicsLayer {
            val p = progress()
            // From below the bottom edge to above the top one.
            translationY = travel * (1f - 2f * p) * TEXT_TRAVEL
            alpha = sin(PI * p).toFloat()
        }
    ) {
        Icon(
            painterResource(R.drawable.ic_check),
            contentDescription = null,
            tint = TOMATO,
            modifier = Modifier.size(72.dp)
        )
        Text(stringResource(R.string.pomodoro_completed), style = MaterialTheme.typography.displaySmall)
        if (breakStarted) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.break_started), style = MaterialTheme.typography.titleLarge)
        }
    }
}

/** Tomato red, the colour of the completed pomodoro. */
@Suppress("MagicNumber")
private val TOMATO = Color(0xFFE5533D)
private const val RINGS = 3
private const val RING_DELAY = 0.2f
private const val RING_SPAN = 0.6f
private const val RING_ALPHA = 0.6f
private val RING_WIDTH = 24.dp

/** Half the height the text travels, as a fraction of the screen height. */
private const val TEXT_TRAVEL = 0.45f
