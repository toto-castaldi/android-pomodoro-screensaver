package com.totocastaldi.android.pomodoro.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StretchPoseTest {
    private val poses = (0..STEPS).map { StretchPose.at(it.toFloat() / STEPS) }

    @Test
    fun theFigureSitsThenStandsThenStretches() {
        val sitting = poses.first()
        assertEquals(-StretchPose.SEAT_HEIGHT, sitting.hip.y, DELTA)
        assertEquals(-StretchPose.SEAT_DISTANCE, sitting.hip.x, DELTA)
        val end = poses.last()
        assertTrue("it has not got up", end.hip.y < sitting.hip.y * 1.8f)
        assertTrue("the arms are not up", end.rightHand.y < end.head.y && end.leftHand.y < end.head.y)
        assertTrue("it never bends right", poses.any { it.head.x > it.hip.x + BEND && it.rightHand.y < it.head.y })
        assertTrue("it never bends left", poses.any { it.head.x < it.hip.x - BEND && it.rightHand.y < it.head.y })
    }

    @Test
    fun theFigureMovesSmoothly() {
        poses.zipWithNext { a, b ->
            a.joints.zip(b.joints) { from, to ->
                assertTrue("$from jumps to $to", (to - from).getDistance() < MAX_STEP)
            }
        }
    }

    @Test
    fun theFigureStaysInsideItsDrawing() {
        for (joint in poses.flatMap { it.joints }) {
            assertTrue("$joint", joint.x in -0.57f..0.34f && joint.y in -1.02f..0.05f)
        }
    }

    private companion object {
        const val STEPS = 400
        const val DELTA = 0.001f
        const val BEND = 0.05f
        const val MAX_STEP = 0.03f
    }
}
