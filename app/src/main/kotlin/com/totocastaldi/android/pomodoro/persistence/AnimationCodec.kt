package com.totocastaldi.android.pomodoro.persistence

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import com.totocastaldi.android.pomodoro.PomodoroAnimation

private const val SEPARATOR = ","

/**
 * The saved selection of the transition animations (REQ-ALERT-004): unknown ids are ignored, and without a known one
 * only the default one is selected.
 */
fun Preferences.readAnimations(): Set<PomodoroAnimation> = this[TimerKeys.ANIMATIONS].orEmpty()
    .split(SEPARATOR)
    .mapNotNull(PomodoroAnimation::ofId)
    .toSet()
    .ifEmpty { setOf(PomodoroAnimation.DEFAULT) }

/** Writes the selection of the transition animations. */
fun MutablePreferences.writeAnimations(animations: Set<PomodoroAnimation>) {
    this[TimerKeys.ANIMATIONS] = animations.sorted().joinToString(SEPARATOR) { it.id }
}

/** The last transition animation shown, or null without a known one. */
fun Preferences.readLastAnimation(): PomodoroAnimation? = PomodoroAnimation.ofId(this[TimerKeys.LAST_ANIMATION])

/** Writes the last transition animation shown. */
fun MutablePreferences.writeLastAnimation(animation: PomodoroAnimation) {
    this[TimerKeys.LAST_ANIMATION] = animation.id
}
