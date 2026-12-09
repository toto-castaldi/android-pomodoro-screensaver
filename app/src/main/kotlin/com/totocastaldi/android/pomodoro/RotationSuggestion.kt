package com.totocastaldi.android.pomodoro

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * When the app suggests turning its screen (REQ-APP-001, docs/design/app-activity.md): with the automatic rotation of
 * Android off, turning the phone into another orientation than the screen's shows the suggestion for [timeout]; a tap
 * on it turns the screen. With the automatic rotation on there is never a suggestion: the screen follows the phone.
 *
 * Rotations are quarter turns of the screen, as the values of `Surface.ROTATION_*`: 0 natural portrait, 1 landscape,
 * 2 upside down, 3 reverse landscape. Times come from a monotonic clock.
 */
class RotationSuggestion(private val timeout: Duration = SUGGESTION_TIMEOUT) {
    /** The rotation of the screen that matches how the phone is held, null until the phone is first tilted. */
    var phoneRotation: Int? = null
        private set

    private var proposed: Int? = null
    private var shownAt = Duration.ZERO

    /**
     * A reading of the tilt of the phone, in degrees clockwise from its natural position, or [UNKNOWN_TILT] when it is
     * flat, while the screen has [screenRotation]. Turning the phone into a new orientation shows the suggestion, if
     * [autoRotate] is off and the screen is not already in it.
     */
    fun onTilt(degrees: Int, screenRotation: Int, autoRotate: Boolean, now: Duration) {
        val rotation = rotationOfTilt(degrees, phoneRotation)
        if (rotation == phoneRotation) return
        phoneRotation = rotation
        proposed = rotation?.takeIf { !autoRotate && it != screenRotation && it != UPSIDE_DOWN }
        shownAt = now
    }

    /** The rotation that the suggestion shown at [now] proposes, null when it is not shown. */
    fun shown(screenRotation: Int, autoRotate: Boolean, now: Duration): Int? =
        proposed?.takeIf { !autoRotate && it != screenRotation && now - shownAt < timeout }

    /** The tap on the suggestion: the rotation to give the screen, null if none was shown; the suggestion goes away. */
    fun accept(screenRotation: Int, autoRotate: Boolean, now: Duration): Int? =
        shown(screenRotation, autoRotate, now).also { proposed = null }

    companion object {
        /** How long a suggestion is shown. */
        val SUGGESTION_TIMEOUT = 5.seconds

        /** The tilt of a phone lying flat, as `OrientationEventListener.ORIENTATION_UNKNOWN`. */
        const val UNKNOWN_TILT = -1

        /** Upside down: like Android, never suggested. */
        const val UPSIDE_DOWN = 2

        private const val QUARTER = 90
        private const val TURNS = 4
        private const val FULL_TURN = 360

        /** How far past the half-way tilt the phone keeps its previous orientation, so it does not flicker. */
        private const val HYSTERESIS = 15

        /**
         * The rotation of the screen that matches a [degrees] tilt, given the [previous] one: the nearest quarter turn,
         * unless the tilt is still within [HYSTERESIS] degrees past the half-way point from the previous one; the
         * previous one when the phone is flat.
         */
        fun rotationOfTilt(degrees: Int, previous: Int?): Int? {
            // A tilt of 90° (left side up) needs the screen turned the other way: rotation 3, and 270° rotation 1.
            val tiltOf = { rotation: Int -> (TURNS - rotation) % TURNS * QUARTER }
            val keep = degrees < 0 ||
                (previous != null && angle(degrees, tiltOf(previous)) <= QUARTER / 2 + HYSTERESIS)
            return if (keep) previous else (TURNS - (degrees + QUARTER / 2) / QUARTER % TURNS) % TURNS
        }

        private fun angle(a: Int, b: Int): Int {
            val diff = Math.floorMod(a - b, FULL_TURN)
            return minOf(diff, FULL_TURN - diff)
        }
    }
}
