package com.totocastaldi.android.pomodoro.ui

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

/** An offset of the content block, in dp, from its centered position. */
data class Shift(val x: Int, val y: Int) {
    companion object {
        val CENTER = Shift(0, 0)
    }
}

/**
 * The anti burn-in movement of the content block (REQ-DREAM-002): every [BURN_IN_INTERVAL] the block moves to a
 * random offset within ±[MAX_BURN_IN_SHIFT_DP] dp on both axes, at least [MIN_BURN_IN_STEP_DP] dp away from the
 * current one, in one of eight compass directions different from the one of the previous move.
 */
class BurnInShift(private val random: Random) {
    var current: Shift = Shift.CENTER
        private set

    private var lastDirection: Int? = null

    /** Moves to the next offset and returns it. */
    fun next(): Shift {
        val candidates = CANDIDATES.filter { candidate ->
            val dx = candidate.x - current.x
            val dy = candidate.y - current.y
            hypot(dx.toDouble(), dy.toDouble()) >= MIN_BURN_IN_STEP_DP && direction(dx, dy) != lastDirection
        }
        val chosen = candidates[random.nextInt(candidates.size)]
        lastDirection = direction(chosen.x - current.x, chosen.y - current.y)
        current = chosen
        return chosen
    }

    private companion object {
        val CANDIDATES = (-MAX_BURN_IN_SHIFT_DP..MAX_BURN_IN_SHIFT_DP).flatMap { x ->
            (-MAX_BURN_IN_SHIFT_DP..MAX_BURN_IN_SHIFT_DP).map { y -> Shift(x, y) }
        }
    }
}

private const val DIRECTIONS = 8

/** The direction of a move: one of [DIRECTIONS] sectors of 45°, the first centered on the positive x axis. */
internal fun direction(dx: Int, dy: Int): Int {
    val turns = atan2(dy.toDouble(), dx.toDouble()) / (2 * PI) + 1.0 / (2 * DIRECTIONS)
    return Math.floorMod(floor(turns * DIRECTIONS).toInt(), DIRECTIONS)
}

/** The largest offset of the content block on each axis: a few pixels. */
const val MAX_BURN_IN_SHIFT_DP = 8

/** The smallest move, so that every move changes the lit pixels. */
const val MIN_BURN_IN_STEP_DP = 2

/** How often the content block moves: at least once a minute. */
val BURN_IN_INTERVAL = 60.seconds

/** How long a move takes: gradual, so that it does not distract. */
val BURN_IN_MOVE_DURATION = 2.seconds

/** The opacity of the content outside the alert: light grey, about 60% of white, on pure black. */
const val DIMMED_CONTENT_ALPHA = 0.6f
