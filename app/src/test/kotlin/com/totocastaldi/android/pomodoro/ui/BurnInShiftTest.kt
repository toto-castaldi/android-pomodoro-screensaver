package com.totocastaldi.android.pomodoro.ui

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The anti burn-in movement of the content block (REQ-DREAM-002). */
class BurnInShiftTest {
    @Test
    fun theBlockMovesAtLeastOnceAMinute() {
        assertTrue(BURN_IN_INTERVAL <= 1.minutes)
        assertTrue(BURN_IN_MOVE_DURATION < BURN_IN_INTERVAL)
    }

    @Test
    fun everyMoveChangesThePositionWithinAFewPixels() {
        val shift = BurnInShift(Random(SEED))
        var previous = shift.current
        repeat(MOVES) {
            val next = shift.next()
            assertNotEquals(previous, next)
            assertTrue(hypot((next.x - previous.x).toDouble(), (next.y - previous.y).toDouble()) >= MIN_BURN_IN_STEP_DP)
            assertTrue(abs(next.x) <= MAX_BURN_IN_SHIFT_DP && abs(next.y) <= MAX_BURN_IN_SHIFT_DP)
            previous = next
        }
    }

    @Test
    fun everyMoveGoesInADifferentDirectionFromThePreviousOne() {
        val shift = BurnInShift(Random(SEED))
        var position = shift.current
        var previousDirection: Int? = null
        repeat(MOVES) {
            val next = shift.next()
            val direction = direction(next.x - position.x, next.y - position.y)
            assertNotEquals(previousDirection, direction)
            previousDirection = direction
            position = next
        }
    }

    @Test
    fun directionsAreSectorsOf45Degrees() {
        assertEquals(0, direction(1, 0))
        assertEquals(1, direction(1, 1))
        assertEquals(2, direction(0, 1))
        assertEquals(4, direction(-1, 0))
        assertEquals(6, direction(0, -1))
        assertEquals(7, direction(1, -1))
    }

    @Test
    fun theMovesCoverTheWholeMargin() {
        val shift = BurnInShift(Random(SEED))
        val positions = List(MOVES) { shift.next() }
        assertTrue(positions.any { it.x > 0 } && positions.any { it.x < 0 })
        assertTrue(positions.any { it.y > 0 } && positions.any { it.y < 0 })
    }

    private companion object {
        const val SEED = 42
        const val MOVES = 1000
    }
}
