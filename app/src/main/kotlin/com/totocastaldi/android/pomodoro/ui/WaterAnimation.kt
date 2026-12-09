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
 * «Drink a glass of water» (REQ-ALERT-004): a glass emptied through its straw, with the invitation to drink, the
 * completed pomodoro and the started break, rises from the bottom edge of the screen to the top one, always whole,
 * slower in the middle, while bubbles rise all over the screen. [progress] goes from 0 to 1.
 */
@Composable
internal fun BoxWithConstraintsScope.WaterAnimation(progress: () -> Float, breakStarted: Boolean) {
    val travel = constraints.maxHeight.toFloat()
    Canvas(Modifier.fillMaxSize()) { drawBubbles(progress()) }
    val modifier = Modifier
        .graphicsLayer {
            val p = progress()
            translationY = (travel - size.height).coerceAtLeast(0f) / 2 * rise(p)
            alpha = min(1f, min(p, 1f - p) / FADE)
        }
        .padding(CONTENT_MARGIN)
        .testTag(PomodoroTags.WATER)
    if (maxWidth > maxHeight) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(32.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
        ) {
            Glass(progress)
            Texts(breakStarted)
        }
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = modifier
        ) {
            Glass(progress)
            Texts(breakStarted)
        }
    }
}

@Composable
private fun Texts(breakStarted: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(R.string.animation_water),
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
private fun Glass(progress: () -> Float) {
    Canvas(Modifier.size(width = 130.dp, height = 190.dp)) { drawGlass(progress()) }
}

/** The glass on a grid as wide and as high as the fractions below, the straw leaning out of its right side. */
@Suppress("MagicNumber")
private fun DrawScope.drawGlass(p: Float) {
    val top = size.height * 0.2f
    val bottom = size.height * 0.97f
    val stroke = 5.dp.toPx()

    // The sides of the glass, narrower at the bottom.
    fun left(y: Float) = size.width * (0.06f + 0.14f * (y - top) / (bottom - top))
    fun right(y: Float) = size.width * 0.94f - left(y) + size.width * 0.06f

    val drunk = ((p - DRINK_START) / (DRINK_END - DRINK_START)).coerceIn(0f, 1f)
    val level = FULL + (EMPTY - FULL) * drunk
    val surface = bottom - (bottom - top) * level
    val wave = 4.dp.toPx()
    val water = Path().apply {
        moveTo(left(surface), surface)
        for (i in 0..WAVE_STEPS) {
            val x = left(surface) + (right(surface) - left(surface)) * i / WAVE_STEPS
            lineTo(x, surface + wave * sin(2 * PI * (i.toFloat() / WAVE_STEPS + WAVES * p)).toFloat())
        }
        lineTo(right(bottom), bottom)
        lineTo(left(bottom), bottom)
        close()
    }
    drawPath(water, WATER_COLOR)
    val straw = Path().apply {
        moveTo(size.width * 0.42f, bottom - stroke * 2)
        lineTo(size.width * 0.66f, size.height * 0.1f)
        lineTo(size.width * 0.9f, size.height * 0.03f)
    }
    drawPath(straw, STRAW_COLOR, style = Stroke(stroke * 1.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    val glass = Path().apply {
        moveTo(left(top), top)
        lineTo(left(bottom), bottom)
        lineTo(right(bottom), bottom)
        lineTo(right(top), top)
    }
    drawPath(glass, GLASS_COLOR, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Bubbles spread over the width, each rising from the bottom edge to the top one, fading in and out. */
@Suppress("MagicNumber")
private fun DrawScope.drawBubbles(p: Float) {
    repeat(BUBBLES) { i ->
        val delay = i * BUBBLE_DELAY % (1f - BUBBLE_SPAN)
        val local = ((p - delay) / BUBBLE_SPAN).coerceIn(0f, 1f)
        val x = (i + 0.5f) / BUBBLES + 0.02f * sin(2 * PI * (2 * local + i)).toFloat()
        drawCircle(
            color = WATER_COLOR.copy(alpha = BUBBLE_ALPHA * sin(PI * local).toFloat()),
            radius = (6 + i * 5 % 12).dp.toPx(),
            center = Offset(size.width * x, size.height * (1f - local)),
            style = Stroke(3.dp.toPx())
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
private val WATER_COLOR = Color(0xFF4FC3F7)

@Suppress("MagicNumber")
private val GLASS_COLOR = Color(0xFFE1F5FE)

@Suppress("MagicNumber")
private val STRAW_COLOR = Color(0xFFE5533D)

/** The part of the animation in which the content fades in, and then out. */
private const val FADE = 0.2f
private val CONTENT_MARGIN = 24.dp

/** When the water starts and stops going down, and its level then, as a fraction of the glass. */
private const val DRINK_START = 0.2f
private const val DRINK_END = 0.8f
private const val FULL = 0.85f
private const val EMPTY = 0.08f
private const val WAVE_STEPS = 24
private const val WAVES = 4

private const val BUBBLES = 18
private const val BUBBLE_SPAN = 0.6f

/** Spreads the starts of neighbouring bubbles. */
private const val BUBBLE_DELAY = 0.618f
private const val BUBBLE_ALPHA = 0.6f
