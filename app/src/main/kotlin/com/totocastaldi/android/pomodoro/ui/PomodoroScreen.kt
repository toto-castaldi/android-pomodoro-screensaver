package com.totocastaldi.android.pomodoro.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.totocastaldi.android.pomodoro.PomodoroAnimation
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
 * The screensaver: remaining time and icon of the phase, both also Start/Pause controls, pomodoros of the cycle,
 * number of those completed today, the Sound on/off button and the Skip phase button, hidden while a phase is finished
 * (REQ-DREAM-001, REQ-TIMER-004, REQ-ALERT-002, REQ-TIMER-003). A finished phase flashes the whole screen while
 * [TimerUi.flashing] is true, shows the next phase and waits for a tap anywhere, also after the flash, which
 * [ScreenActions.onConfirm] gets (REQ-ALERT-001). While [TimerUi.transition] is true the transition [animation]
 * covers the next phase, running after a tap or stopped after a timed flash, and a tap anywhere calls
 * [ScreenActions.onConfirm]: over a break, the chosen animation of the end of a pomodoro (REQ-ALERT-003); over a
 * pomodoro of work, the one of the end of a break (REQ-ALERT-005). Before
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
                        TransitionAnimation(
                            animation,
                            breakStarted = ui.status == TimerUi.Status.RUNNING,
                            // After a confirmed break the phase shown is work.
                            backToWork = ui.phase.type == PhaseType.WORK,
                            onTap = actions.onConfirm
                        )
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

/** The flash of the end-of-phase alert: white with black content, then black, once a second over the whole screen. */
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
 * What the user can do on the screen: a tap on the remaining time or on the icon of the phase (Start/Pause), the Sound
 * on/off button, a tap that confirms a finished phase or ends the transition animation, the Skip phase button and, only
 * if [onSettings] is not null, the button with three dots that opens the settings (REQ-APP-001).
 */
class ScreenActions(
    val onToggle: () -> Unit,
    val onToggleSound: () -> Unit,
    val onConfirm: () -> Unit,
    val onSkip: () -> Unit,
    val onSettings: (() -> Unit)? = null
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

/**
 * The content in a centred column (REQ-DREAM-003). With the settings button, the content takes the whole screen and
 * the button is in its top end corner, away from the column and from the bottom corners.
 */
@Composable
private fun PortraitContent(ui: TimerUi, soundEnabled: Boolean, actions: ScreenActions, modifier: Modifier) {
    val onSettings = actions.onSettings
    if (onSettings == null) {
        PortraitColumn(ui, soundEnabled, actions, modifier)
    } else {
        Box(modifier.fillMaxSize()) {
            PortraitColumn(ui, soundEnabled, actions, Modifier.align(Alignment.Center))
            if (ui.status != TimerUi.Status.FINISHED) SettingsControl(onSettings, Modifier.align(Alignment.TopEnd))
        }
    }
}

@Composable
private fun PortraitColumn(ui: TimerUi, soundEnabled: Boolean, actions: ScreenActions, modifier: Modifier) {
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        // The space on the left is as wide as the icon of the paused state: the phase icon is centred.
        PhaseIcon(ui, actions, Modifier.padding(start = PAUSED_ICON_SIZE))
        Text(
            formatMinutesSeconds(ui.remaining),
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier.testTag(PomodoroTags.REMAINING).startPauseControl(ui.status, actions)
        )
        Spacer(Modifier.height(8.dp))
        PomodoroCount(ui)
        Spacer(Modifier.height(40.dp))
        // The row keeps its height without controls, so nothing moves when a phase finishes.
        Box(Modifier.height(CONTROL_SIZE)) {
            if (ui.status != TimerUi.Status.FINISHED) ControlRow(soundEnabled, actions)
        }
    }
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
