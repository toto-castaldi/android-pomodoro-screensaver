package com.totocastaldi.android.pomodoro.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.totocastaldi.android.pomodoro.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The transition animation after a confirmed break (REQ-ALERT-005), always the same: a stylized tomato comes back on
 * the screen from the bottom edge, growing and swaying, with «Back to work» (below it in portrait, beside it in
 * landscape); the whole rises to the top edge, always whole and slower in the middle, fading in and out, while small
 * leaves rise over the whole screen. [progress] goes from 0 to 1.
 */
@Composable
internal fun BoxWithConstraintsScope.BackToWorkAnimation(progress: () -> Float) {
    val travel = constraints.maxHeight.toFloat()
    Canvas(Modifier.fillMaxSize()) { drawLeaves(progress()) }
    val modifier = Modifier
        .graphicsLayer {
            val p = progress()
            translationY = (travel - size.height).coerceAtLeast(0f) / 2 * rise(p)
            alpha = min(1f, min(p, 1f - p) / FADE)
        }
        .padding(CONTENT_MARGIN)
        .testTag(PomodoroTags.BACK_TO_WORK)
    if (maxWidth > maxHeight) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(32.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
        ) {
            Tomato(progress)
            Invitation()
        }
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = modifier
        ) {
            Tomato(progress)
            Invitation()
        }
    }
}

@Composable
private fun Invitation() {
    Text(
        stringResource(R.string.back_to_work),
        style = MaterialTheme.typography.displaySmall,
        textAlign = TextAlign.Center
    )
}

/** The tomato, growing from a small one to its full size and swaying from side to side around its base. */
@Composable
private fun Tomato(progress: () -> Float) {
    Canvas(
        Modifier
            .size(BIG_TOMATO_SIZE)
            .graphicsLayer {
                val p = progress()
                val scale = MIN_SCALE + (1f - MIN_SCALE) * grow(p)
                scaleX = scale
                scaleY = scale
                rotationZ = SWAY_DEGREES * sin(2 * PI * SWAYS * p).toFloat()
                transformOrigin = BASE
            }
    ) { drawTomato() }
}

/** A round red tomato with a green star of sepals and a short stem on top. */
@Suppress("MagicNumber")
private fun DrawScope.drawTomato() {
    val w = size.width
    val h = size.height
    val body = Offset(w / 2, h * 0.58f)
    val radius = min(w, h) * 0.4f
    drawCircle(TOMATO, radius, body)
    drawCircle(HIGHLIGHT, radius * 0.16f, body + Offset(-radius * 0.42f, -radius * 0.38f))
    val top = Offset(w / 2, body.y - radius * 0.9f)
    val sepals = Path().apply {
        repeat(SEPALS) { i ->
            val angle = PI * (i + 0.5) / SEPALS
            val tip = top + Offset(
                (radius * 0.62f * cos(angle)).toFloat(),
                (radius * 0.28f * sin(angle)).toFloat()
            )
            moveTo(top.x, top.y)
            lineTo(tip.x, tip.y)
        }
    }
    drawPath(sepals, LEAF, style = Stroke(width = radius * 0.16f, cap = StrokeCap.Round))
    drawLine(
        LEAF,
        top,
        top + Offset(radius * 0.08f, -radius * 0.32f),
        strokeWidth = radius * 0.1f,
        cap = StrokeCap.Round
    )
}

/** Small green leaves that rise from below the screen to above it, spread over its width, fading in and out. */
@Suppress("MagicNumber")
private fun DrawScope.drawLeaves(p: Float) {
    repeat(LEAVES) { i ->
        val delay = i * LEAF_DELAY % (1f - LEAF_SPAN)
        val local = ((p - delay) / LEAF_SPAN).coerceIn(0f, 1f)
        if (local > 0f && local < 1f) {
            val x = size.width * ((i * LEAF_SPREAD) % 1f) + 12.dp.toPx() * sin(2 * PI * (local + i * 0.1)).toFloat()
            val y = size.height * (1.05f - 1.1f * local)
            val r = (3f + 3f * (i % 3)).dp.toPx()
            drawOval(
                color = LEAF.copy(alpha = LEAF_ALPHA * sin(PI * local).toFloat()),
                topLeft = Offset(x - r, y - r / 2),
                size = Size(2 * r, r)
            )
        }
    }
}

/** From 0 to 1 in the first part of the animation, smoothly, then 1. */
private fun grow(p: Float): Float = ((1 - cos(PI * (p / GROWING).coerceIn(0f, 1f))) / 2).toFloat()

/** From 1, the bottom, to -1, the top, at half speed in the middle, where the content is read. */
@Suppress("MagicNumber")
private fun rise(p: Float): Float {
    val u = 1f - 2f * p
    return 0.5f * u + 0.5f * u * u * u
}

/** Tomato red, the colour of the pomodoro. */
@Suppress("MagicNumber")
private val TOMATO = Color(0xFFE5533D)

@Suppress("MagicNumber")
private val HIGHLIGHT = Color(0x66FFFFFF)

@Suppress("MagicNumber")
private val LEAF = Color(0xFF66BB6A)

private val BIG_TOMATO_SIZE = 160.dp

/** The middle of the bottom edge of the tomato, around which it grows and sways. */
@Suppress("MagicNumber")
private val BASE = TransformOrigin(0.5f, 1f)
private val CONTENT_MARGIN = 24.dp

/** The part of the animation in which the content fades in, and then out. */
private const val FADE = 0.2f

/** The size the tomato starts from, as a fraction of the full one, and the part of the animation in which it grows. */
private const val MIN_SCALE = 0.3f
private const val GROWING = 0.5f

/** How far the tomato tilts on each side, and how many times it sways right and left. */
private const val SWAY_DEGREES = 12f
private const val SWAYS = 2

private const val SEPALS = 5
private const val LEAVES = 24
private const val LEAF_SPAN = 0.5f
private const val LEAF_DELAY = 0.618f
private const val LEAF_SPREAD = 0.382f
private const val LEAF_ALPHA = 0.5f
