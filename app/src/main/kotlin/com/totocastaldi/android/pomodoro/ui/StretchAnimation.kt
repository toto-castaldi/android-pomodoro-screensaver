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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.totocastaldi.android.pomodoro.R
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * «Get up and stretch» (REQ-ALERT-004): a figure gets up from a stool and stretches, with the invitation to do it, the
 * completed pomodoro and the started break; all of it rises from the bottom edge of the screen to the top one, always
 * whole, slower in the middle, while arrows rise all over the screen. [progress] goes from 0 to 1.
 */
@Composable
internal fun BoxWithConstraintsScope.StretchAnimation(progress: () -> Float, breakStarted: Boolean) {
    val travel = constraints.maxHeight.toFloat()
    Canvas(Modifier.fillMaxSize()) { drawArrows(progress()) }
    val modifier = Modifier
        .graphicsLayer {
            val p = progress()
            translationY = (travel - size.height).coerceAtLeast(0f) / 2 * rise(p)
            alpha = min(1f, min(p, 1f - p) / FADE)
        }
        .padding(CONTENT_MARGIN)
        .testTag(PomodoroTags.STRETCH)
    if (maxWidth > maxHeight) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(32.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
        ) {
            Figure(progress)
            Texts(breakStarted)
        }
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = modifier
        ) {
            Figure(progress)
            Texts(breakStarted)
        }
    }
}

@Composable
private fun Texts(breakStarted: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(R.string.animation_stretch),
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
private fun Figure(progress: () -> Float) {
    Canvas(Modifier.size(width = 180.dp, height = 210.dp)) { drawFigure(StretchPose.at(progress())) }
}

/** The figure in front of the stool, which stays where it is when the figure gets up. */
@Suppress("MagicNumber")
private fun DrawScope.drawFigure(pose: StretchPose) {
    val unit = size.height * FIGURE_HEIGHT
    val ground = Offset(size.width * FOOT_X, size.height * GROUND_Y)
    val limb = Stroke(unit * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    fun line(joints: List<Offset>) = Path().apply {
        joints.map { ground + it * unit }.forEachIndexed { i, joint ->
            if (i == 0) moveTo(joint.x, joint.y) else lineTo(joint.x, joint.y)
        }
    }

    val seatX = -StretchPose.SEAT_DISTANCE
    val seatY = -StretchPose.SEAT_HEIGHT + 0.055f
    val wood = Stroke(unit * 0.035f, cap = StrokeCap.Round)
    drawPath(line(listOf(Offset(seatX - 0.1f, seatY), Offset(seatX + 0.1f, seatY))), STOOL_COLOR, style = wood)
    for (side in listOf(-1f, 1f)) {
        val leg = line(listOf(Offset(seatX + side * 0.06f, seatY), Offset(seatX + side * 0.085f, 0f)))
        drawPath(leg, STOOL_COLOR, style = wood)
    }

    with(pose) {
        val legs = line(listOf(rightFoot, rightKnee, hip, leftKnee, leftFoot))
        val arms = line(listOf(rightHand, rightElbow, shoulder, leftElbow, leftHand))
        for (path in listOf(legs, line(listOf(hip, shoulder)), arms)) drawPath(path, FIGURE_COLOR, style = limb)
        drawCircle(FIGURE_COLOR, radius = unit * StretchPose.HEAD_RADIUS, center = ground + head * unit)
    }
}

/** Arrows pointing up spread over the width, each rising from the bottom edge to the top one, fading in and out. */
@Suppress("MagicNumber")
private fun DrawScope.drawArrows(p: Float) {
    repeat(ARROWS) { i ->
        val delay = i * ARROW_DELAY % (1f - ARROW_SPAN)
        val local = ((p - delay) / ARROW_SPAN).coerceIn(0f, 1f)
        val x = size.width * (i + 0.5f) / ARROWS
        val y = size.height * (1f - local)
        val half = (6 + i * 5 % 8).dp.toPx()
        val arrow = Path().apply {
            moveTo(x - half, y + half)
            lineTo(x, y)
            lineTo(x + half, y + half)
        }
        drawPath(
            arrow,
            STOOL_COLOR.copy(alpha = ARROW_ALPHA * sin(PI * local).toFloat()),
            style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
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
private val FIGURE_COLOR = Color(0xFF81C784)

@Suppress("MagicNumber")
private val STOOL_COLOR = Color(0xFFFFB74D)

/** The part of the animation in which the content fades in, and then out. */
private const val FADE = 0.2f
private val CONTENT_MARGIN = 24.dp

/** The unit of [StretchPose] and its origin, as fractions of the size of the drawing. */
private const val FIGURE_HEIGHT = 0.88f
private const val FOOT_X = 0.62f
private const val GROUND_Y = 0.93f

private const val ARROWS = 16
private const val ARROW_SPAN = 0.6f

/** Spreads the starts of neighbouring arrows. */
private const val ARROW_DELAY = 0.618f
private const val ARROW_ALPHA = 0.6f
