package com.totocastaldi.android.pomodoro.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.totocastaldi.android.pomodoro.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * «Rest your eyes» (REQ-ALERT-004): an eye that opens, looks around and slowly blinks, with the invitation to look
 * into the distance, the completed pomodoro and the started break, rises from the bottom edge of the screen to the top
 * one, always whole, slower in the middle, while points of light move away from the centre to the edges. [progress]
 * goes from 0 to 1.
 */
@Composable
internal fun BoxWithConstraintsScope.EyesAnimation(progress: () -> Float, breakStarted: Boolean) {
    val travel = constraints.maxHeight.toFloat()
    Canvas(Modifier.fillMaxSize()) { drawLights(progress()) }
    val modifier = Modifier
        .graphicsLayer {
            val p = progress()
            translationY = (travel - size.height).coerceAtLeast(0f) / 2 * rise(p)
            alpha = min(1f, min(p, 1f - p) / FADE)
        }
        .padding(CONTENT_MARGIN)
        .testTag(PomodoroTags.EYES)
    if (maxWidth > maxHeight) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(32.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
        ) {
            Eye(progress)
            Texts(breakStarted)
        }
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = modifier
        ) {
            Eye(progress)
            Texts(breakStarted)
        }
    }
}

@Composable
private fun Texts(breakStarted: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(R.string.eyes_invitation),
            style = MaterialTheme.typography.displaySmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.pomodoro_completed),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        if (breakStarted) {
            Text(
                stringResource(R.string.break_started),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun Eye(progress: () -> Float) {
    Canvas(Modifier.size(width = 240.dp, height = 140.dp)) { drawEye(progress()) }
}

/** The eye, as open as [openness] says, with the iris cut by the lids and moved by the gaze. */
@Suppress("MagicNumber")
private fun DrawScope.drawEye(p: Float) {
    val stroke = 6.dp.toPx()
    val middle = size.height / 2
    // A quadratic curve reaches half the height of its control point.
    val lid = (size.height - 2 * stroke) * openness(p)
    val eye = Path().apply {
        moveTo(stroke, middle)
        quadraticTo(size.width / 2, middle - lid, size.width - stroke, middle)
        quadraticTo(size.width / 2, middle + lid, stroke, middle)
        close()
    }
    val gaze = size.width * 0.12f * sin(2 * PI * GAZES * p).toFloat()
    val iris = Offset(size.width / 2 + gaze, middle)
    val radius = size.height * 0.31f
    clipPath(eye) {
        drawCircle(IRIS_COLOR, radius, iris)
        drawCircle(Color.Black, radius * 0.5f, iris)
        drawCircle(EYE_COLOR, radius * 0.17f, iris + Offset(radius * 0.3f, -radius * 0.3f))
    }
    drawPath(eye, EYE_COLOR, style = Stroke(stroke, join = StrokeJoin.Round))
}

/** From 0, closed, to 1, open: it opens at the start, blinks in the middle and closes at the end. */
private fun openness(p: Float): Float {
    val opening = smooth(p / OPENING)
    val closing = smooth((1f - p) / OPENING)
    val blink = smooth(abs(p - BLINK) / BLINK_HALF)
    return min(min(opening, closing), blink)
}

private fun smooth(x: Float): Float = ((1 - cos(PI * x.coerceIn(0f, 1f))) / 2).toFloat()

/** Points of light that leave the centre in all directions and reach the edges, growing, fading in and out. */
@Suppress("MagicNumber")
private fun DrawScope.drawLights(p: Float) {
    repeat(LIGHTS) { i ->
        val delay = i * LIGHT_DELAY % (1f - LIGHT_SPAN)
        val local = ((p - delay) / LIGHT_SPAN).coerceIn(0f, 1f)
        val angle = i * GOLDEN_ANGLE
        // An ellipse through the corners of the screen, accelerating as things do when they come nearer.
        val distance = local * local * 0.71f
        drawCircle(
            color = IRIS_COLOR.copy(alpha = LIGHT_ALPHA * sin(PI * local).toFloat()),
            radius = (2f + 6f * local).dp.toPx(),
            center = Offset(
                size.width * (0.5f + distance * cos(angle).toFloat()),
                size.height * (0.5f + distance * sin(angle).toFloat())
            )
        )
    }
}

/** From 1, the bottom, to -1, the top, at half speed in the middle, where the content is read. */
@Suppress("MagicNumber")
private fun rise(p: Float): Float {
    val u = 1f - 2f * p
    return 0.5f * u + 0.5f * u * u * u
}

@Suppress("MagicNumber")
private val IRIS_COLOR = Color(0xFF81C784)

@Suppress("MagicNumber")
private val EYE_COLOR = Color(0xFFE8F5E9)

/** The part of the animation in which the content fades in, and then out. */
private const val FADE = 0.2f
private val CONTENT_MARGIN = 24.dp

/** The part of the animation in which the eye opens, and then closes; when it blinks, and half of how long. */
private const val OPENING = 0.25f
private const val BLINK = 0.5f
private const val BLINK_HALF = 0.08f

/** How many times the eye looks right and then left. */
private const val GAZES = 2

private const val LIGHTS = 36
private const val LIGHT_SPAN = 0.6f

/** Spreads the starts and the directions of the lights. */
private const val LIGHT_DELAY = 0.618f
private const val GOLDEN_ANGLE = 2.39996
private const val LIGHT_ALPHA = 0.6f
