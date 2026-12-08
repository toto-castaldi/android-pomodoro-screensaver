package com.totocastaldi.android.pomodoro

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random

/**
 * Which transition animation plays after each confirmed pomodoro (REQ-ALERT-004): one of the [selected] ones, at least
 * one, chosen by [random] with the same probability among those that are not the last shown, [last]. The one chosen
 * goes to [saveLast] when it starts, so it counts as shown even if a tap or the end of the process interrupts it.
 */
class AnimationChoice(
    private val selected: Set<PomodoroAnimation> = setOf(PomodoroAnimation.DEFAULT),
    private var last: PomodoroAnimation? = null,
    private val random: Random = Random.Default,
    private val saveLast: (PomodoroAnimation) -> Unit = {}
) {
    /** The animation to show: the one chosen by the last [next]. */
    var current by mutableStateOf(last ?: selected.first())
        private set

    /** Chooses the animation of a pomodoro just confirmed. */
    internal fun next() {
        val candidates = selected.filter { it != last }.ifEmpty { selected }
        current = candidates.random(random)
        last = current
        saveLast(current)
    }
}

/** This selection with [animation] added, or removed unless it is the only one (REQ-ALERT-004). */
fun Set<PomodoroAnimation>.toggled(animation: PomodoroAnimation): Set<PomodoroAnimation> =
    if (animation in this) (this - animation).ifEmpty { this } else this + animation
