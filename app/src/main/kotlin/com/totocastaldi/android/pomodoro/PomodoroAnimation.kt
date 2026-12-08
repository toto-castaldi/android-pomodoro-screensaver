package com.totocastaldi.android.pomodoro

import androidx.annotation.StringRes

/**
 * The transition animations after a confirmed pomodoro of work that the user can choose (REQ-ALERT-004), in the order
 * of the settings screen, with the [id] saved on disk, which never changes, and the [title] shown to the user. A new
 * animation is an entry here and its drawing in [com.totocastaldi.android.pomodoro.ui.TransitionAnimation].
 */
enum class PomodoroAnimation(val id: String, @param:StringRes val title: Int) {
    RINGS("rings", R.string.animation_rings),
    WATER("water", R.string.animation_water),
    STRETCH("stretch", R.string.animation_stretch),
    EYES("eyes", R.string.animation_eyes);

    companion object {
        /** The only animation selected until the user chooses. */
        val DEFAULT = RINGS

        /** The animation saved as [id], or null without one or with an unknown one. */
        fun ofId(id: String?): PomodoroAnimation? = entries.find { it.id == id }
    }
}
