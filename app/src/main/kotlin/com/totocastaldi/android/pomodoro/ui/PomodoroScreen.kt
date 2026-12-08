package com.totocastaldi.android.pomodoro.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.totocastaldi.android.pomodoro.PomodoroAnimation
import com.totocastaldi.android.pomodoro.R
import com.totocastaldi.android.pomodoro.TimerUi
import com.totocastaldi.android.pomodoro.roundUpToSeconds
import com.totocastaldi.android.pomodoro.timer.Phase
import com.totocastaldi.android.pomodoro.timer.PhaseType
import java.util.Locale
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay

/**
 * The screensaver: remaining time, which is also the Start/Pause control, phase type, position in the cycle, the
 * pomodoros completed today, the Sound on/off button and the Skip phase button, hidden while a phase is finished
 * (REQ-DREAM-001, REQ-TIMER-004, REQ-ALERT-002, REQ-TIMER-003). A finished phase flashes the whole screen while
 * [TimerUi.flashing] is true, shows the next phase and waits for a tap anywhere, also after the flash, which
 * [ScreenActions.onConfirm] gets (REQ-ALERT-001). While [TimerUi.transition] is true the transition [animation]
 * covers the running break, and a tap anywhere calls [ScreenActions.onConfirm] (REQ-ALERT-003). Before
 * the saved state is read, [ui] is null and the screen is black. Outside the alert and the animation, the content is
 * dimmed and moves a few pixels every minute, by offsets that [burnInRandom] chooses (REQ-DREAM-002).
 */
@Composable
fun PomodoroScreen(
    ui: TimerUi?,
    soundEnabled: Boolean,
    actions: ScreenActions,
    animation: PomodoroAnimation = PomodoroAnimation.DEFAULT,
    burnInRandom: Random = Random.Default
) {
    val shift by produceState(Shift.CENTER) {
        val burnIn = BurnInShift(burnInRandom)
        while (true) {
            delay(BURN_IN_INTERVAL)
            value = burnIn.next()
        }
    }
    val move = tween<Dp>(BURN_IN_MOVE_DURATION.inWholeMilliseconds.toInt())
    val shiftX by animateDpAsState(shift.x.dp, move)
    val shiftY by animateDpAsState(shift.y.dp, move)
    MaterialTheme(colorScheme = darkColorScheme(background = Color.Black, surface = Color.Black)) {
        Surface(modifier = Modifier.fillMaxSize().testTag(PomodoroTags.SCREEN)) {
            if (ui != null) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val landscape = maxWidth > maxHeight
                    val content = @Composable { TimerContent(ui, soundEnabled, actions, landscape) }
                    val offset: Density.() -> IntOffset = { IntOffset(shiftX.roundToPx(), shiftY.roundToPx()) }
                    if (ui.transition) {
                        TransitionAnimation(animation, actions.onConfirm)
                    } else if (ui.status == TimerUi.Status.FINISHED) {
                        // One touch area for the flash and the wait after it: a touch is not lost when the flash stops.
                        Box(
                            Modifier
                                .fillMaxSize()
                                .clickable(onClick = actions.onConfirm)
                                .testTag(if (ui.flashing) PomodoroTags.ALERT else PomodoroTags.WAITING)
                        ) {
                            if (ui.flashing) FlashingAlert(content) else DimmedContent(offset, content)
                        }
                    } else {
                        DimmedContent(offset, content)
                    }
                }
            }
        }
    }
}

/**
 * The [content] outside the alert and the animation: dimmed on black, moved by the anti burn-in [offset]
 * (REQ-DREAM-002).
 */
@Composable
private fun DimmedContent(offset: Density.() -> IntOffset, content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().contentMargin(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .offset(offset)
                .graphicsLayer { alpha = DIMMED_CONTENT_ALPHA }
                .testTag(PomodoroTags.CONTENT)
        ) {
            content()
        }
    }
}

/** The flash of the end-of-phase alert: white with black text, then black, once a second over the whole screen. */
@Composable
private fun FlashingAlert(content: @Composable () -> Unit) {
    val white by produceState(initialValue = true) {
        while (true) {
            delay(FLASH_HALF_PERIOD)
            value = !value
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (white) Color.White else Color.Black)
            .contentMargin(),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides if (white) Color.Black else Color.White) { content() }
    }
}

/**
 * The space around the content block that its anti burn-in movement can take: the block is at most as large as the
 * screen minus this margin on each side, so every offset keeps it entirely on the screen (REQ-DREAM-002).
 */
private val BURN_IN_MARGIN = MAX_BURN_IN_SHIFT_DP.dp

/** Keeps the content off the camera cutout, which in landscape is on a side, and inside [BURN_IN_MARGIN]. */
@Composable
private fun Modifier.contentMargin(): Modifier =
    windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)).padding(BURN_IN_MARGIN)

/** The space between the edges of the screen and the content at rest, margin of the movement included. */
private val CONTENT_PADDING = 24.dp

/** Half the period of the flash: white then black, one flash a second, below three a second (REQ-ALERT-001). */
val FLASH_HALF_PERIOD = 500.milliseconds

/**
 * What the user can do on the screen: a tap on the remaining time (Start/Pause), the Sound on/off button, a tap that
 * confirms a finished phase or ends the transition animation, and the Skip phase button.
 */
class ScreenActions(
    val onToggle: () -> Unit,
    val onToggleSound: () -> Unit,
    val onConfirm: () -> Unit,
    val onSkip: () -> Unit
)

@Composable
private fun TimerContent(ui: TimerUi, soundEnabled: Boolean, actions: ScreenActions, landscape: Boolean) {
    val modifier = Modifier.padding(CONTENT_PADDING - BURN_IN_MARGIN)
    if (landscape) {
        LandscapeContent(ui, soundEnabled, actions, modifier)
    } else {
        PortraitContent(ui, soundEnabled, actions, modifier)
    }
}

/** The content in a centred column (REQ-DREAM-003). */
@Composable
private fun PortraitContent(ui: TimerUi, soundEnabled: Boolean, actions: ScreenActions, modifier: Modifier) {
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        val phase = stringResource(phaseName(ui.phase.type))
        Text(
            if (ui.status == TimerUi.Status.FINISHED) stringResource(R.string.next_phase, phase) else phase,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.testTag(PomodoroTags.PHASE)
        )
        Text(
            formatMinutesSeconds(ui.remaining),
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier.testTag(PomodoroTags.REMAINING).timeControl(ui.status, actions)
        )
        Text(
            stringResource(R.string.cycle_position, ui.phase.cyclePosition, Phase.POMODOROS_PER_CYCLE),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.testTag(PomodoroTags.CYCLE)
        )
        Spacer(Modifier.height(16.dp))
        DailyCountRow(ui.completedToday)
        Spacer(Modifier.height(16.dp))
        if (ui.status == TimerUi.Status.FINISHED) {
            Text(
                stringResource(R.string.tap_to_start),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.testTag(PomodoroTags.STATE)
            )
        } else {
            val running = ui.status == TimerUi.Status.RUNNING
            // The line stays in the layout while running, so nothing moves.
            Text(
                stringResource(R.string.paused),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.alpha(if (running) 0f else 1f).testTag(PomodoroTags.STATE)
            )
            Spacer(Modifier.height(16.dp))
            ControlRow(soundEnabled, actions)
        }
    }
}

/**
 * The pomodoros completed today: one pomodoro icon each, or one icon and the number when they are more than
 * [MAX_DAILY_COUNT_ICONS]. The row keeps its height when empty, so the layout does not move.
 */
@Composable
internal fun DailyCountRow(count: Int) {
    val description = pluralStringResource(R.plurals.daily_count_description, count, count)
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(DAILY_COUNT_ICON_SIZE)
            .testTag(PomodoroTags.DAILY_COUNT)
            .clearAndSetSemantics { contentDescription = description }
    ) {
        repeat(if (count > MAX_DAILY_COUNT_ICONS) 1 else count) {
            Image(
                painterResource(R.drawable.ic_tomato),
                contentDescription = null,
                modifier = Modifier.size(DAILY_COUNT_ICON_SIZE).testTag(PomodoroTags.DAILY_COUNT_ICON)
            )
        }
        if (count > MAX_DAILY_COUNT_ICONS) {
            Text(stringResource(R.string.daily_count_number, count), style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** The most pomodoros of the daily count drawn one icon each. */
const val MAX_DAILY_COUNT_ICONS = 8

private val DAILY_COUNT_ICON_SIZE = 24.dp

internal fun phaseName(type: PhaseType) = when (type) {
    PhaseType.WORK -> R.string.phase_work
    PhaseType.SHORT_BREAK -> R.string.phase_short_break
    PhaseType.LONG_BREAK -> R.string.phase_long_break
}

/** A duration as mm:ss, seconds rounded up: a phase shows 00:00 only when its time is over. */
fun formatMinutesSeconds(duration: Duration): String = duration.roundUpToSeconds().toComponents { minutes, seconds, _ ->
    String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
}

@Preview
@Composable
private fun PomodoroScreenPreview() {
    PomodoroScreen(
        TimerUi(Phase.FIRST, 25.minutes, TimerUi.Status.PAUSED, completedToday = 3),
        soundEnabled = false,
        actions = ScreenActions(onToggle = {}, onToggleSound = {}, onConfirm = {}, onSkip = {})
    )
}
