package com.totocastaldi.android.pomodoro.ui

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The figure of «Get up and stretch» at one moment, as the positions of its joints: the unit is the height of the
 * figure, the origin is the point on the ground under its right foot and y goes down, as on the screen.
 */
@Suppress("MagicNumber")
internal class StretchPose private constructor(angles: FloatArray) {
    val rightFoot = Offset.Zero
    val rightKnee = rightFoot + limb(SHIN, angles[0])
    val hip = rightKnee + limb(THIGH, angles[1])
    val leftKnee = hip + limb(THIGH, angles[2])
    val leftFoot = leftKnee + limb(SHIN, angles[3])
    val shoulder = hip + limb(TORSO, angles[4])
    val head = shoulder + limb(NECK + HEAD_RADIUS, angles[4])
    val rightElbow = shoulder + limb(ARM, angles[5])
    val rightHand = rightElbow + limb(ARM, angles[6])
    val leftElbow = shoulder + limb(ARM, angles[7])
    val leftHand = leftElbow + limb(ARM, angles[8])

    val joints = listOf(
        rightFoot, rightKnee, hip, leftKnee, leftFoot, shoulder, head, rightElbow, rightHand, leftElbow, leftHand
    )

    companion object {
        const val HEAD_RADIUS = 0.075f
        private const val SHIN = 0.22f
        private const val THIGH = 0.22f
        private const val TORSO = 0.28f
        private const val NECK = 0.035f
        private const val ARM = 0.15f

        /** The height of the seat the figure gets up from, and its distance from the foot, on the left. */
        const val SEAT_HEIGHT = SHIN
        const val SEAT_DISTANCE = THIGH

        // Degrees clockwise from upwards: right shin and thigh, going up; left thigh and shin, going down; torso; right
        // arm and forearm; left arm and forearm.
        private val SITTING = floatArrayOf(0f, -90f, 96f, 186f, 10f, 165f, 100f, 170f, 106f)
        private val STANDING = floatArrayOf(-12f, -12f, 192f, 192f, 0f, 165f, 170f, 195f, 190f)
        private val ARMS_UP = floatArrayOf(-12f, -12f, 192f, 192f, 0f, 45f, -5f, 315f, 365f)
        private val BENT_RIGHT = floatArrayOf(-12f, -12f, 192f, 192f, 18f, 63f, 28f, 333f, 393f)
        private val BENT_LEFT = floatArrayOf(-12f, -12f, 192f, 192f, -18f, 27f, -33f, 297f, 332f)

        /** The poses with the moments at which each one is reached. */
        private val MOVES = listOf(
            0f to SITTING,
            0.14f to SITTING,
            0.32f to STANDING,
            0.48f to ARMS_UP,
            0.62f to BENT_RIGHT,
            0.8f to BENT_LEFT,
            0.92f to ARMS_UP,
            1f to ARMS_UP
        )

        /** The pose at [progress], from 0 to 1: sitting, then getting up, raising the arms and bending to the sides. */
        fun at(progress: Float): StretchPose {
            val p = progress.coerceIn(0f, 1f)
            val next = MOVES.indexOfFirst { (time, _) -> time >= p }.coerceAtLeast(1)
            val (startTime, start) = MOVES[next - 1]
            val (endTime, end) = MOVES[next]
            val linear = (p - startTime) / (endTime - startTime)
            val eased = (1f - cos(PI * linear).toFloat()) / 2
            return StretchPose(FloatArray(start.size) { start[it] + (end[it] - start[it]) * eased })
        }

        private fun limb(length: Float, degrees: Float): Offset {
            val radians = degrees * PI / 180
            return Offset(length * sin(radians).toFloat(), -length * cos(radians).toFloat())
        }
    }
}
