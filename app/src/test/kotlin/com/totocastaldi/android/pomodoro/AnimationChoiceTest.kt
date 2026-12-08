package com.totocastaldi.android.pomodoro

import com.totocastaldi.android.pomodoro.PomodoroAnimation.RINGS
import com.totocastaldi.android.pomodoro.PomodoroAnimation.WATER
import com.totocastaldi.android.pomodoro.timer.Clock
import com.totocastaldi.android.pomodoro.timer.Phase
import com.totocastaldi.android.pomodoro.timer.PhaseDurations
import com.totocastaldi.android.pomodoro.timer.PhaseType
import com.totocastaldi.android.pomodoro.timer.TimerState
import com.totocastaldi.android.pomodoro.timer.TimerStatus
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimationChoiceTest {
    private val all = PomodoroAnimation.entries.toSet()
    private val saved = mutableListOf<PomodoroAnimation>()

    private fun choice(
        selected: Set<PomodoroAnimation>,
        last: PomodoroAnimation? = null,
        random: Random = Random(SEED)
    ) = AnimationChoice(selected, last, random) { saved += it }

    /** Always gives the candidate at [index], whatever their number. */
    private class Fixed(private val index: Int) : Random() {
        override fun nextBits(bitCount: Int) = error("only nextInt(until) is expected")

        override fun nextInt(until: Int) = index.coerceAtMost(until - 1)
    }

    @Test
    fun theOnlySelectedAnimationIsAlwaysShown() {
        for (only in all) {
            for (last in all + null) {
                val choice = choice(setOf(only), last)
                repeat(5) {
                    choice.next()
                    assertEquals(only, choice.current)
                }
            }
        }
    }

    @Test
    fun theInjectedRandomChoosesAmongTheSelectedOnes() {
        val selected = setOf(RINGS, WATER)
        assertEquals(RINGS, choice(selected, random = Fixed(0)).apply { next() }.current)
        assertEquals(WATER, choice(selected, random = Fixed(1)).apply { next() }.current)
    }

    @Test
    fun withMoreSelectedTheSameOneIsNeverShownTwiceInARowAndEachOneIsShown() {
        val choice = choice(all)
        repeat(RUNS) { choice.next() }
        assertTrue(saved.zipWithNext().all { (a, b) -> a != b })
        assertEquals(all, saved.toSet())
    }

    @Test
    fun theCandidatesHaveTheSameProbability() {
        for (last in all + null) {
            val random = Random(SEED)
            val shown = List(RUNS) { choice(all, last, random).apply { next() }.current }
            val candidates = all - setOfNotNull(last)
            val counts = shown.groupingBy { it }.eachCount()
            assertEquals(candidates, counts.keys)
            val expected = RUNS / candidates.size
            for (count in counts.values) assertTrue("$counts", count in expected * 9 / 10..expected * 11 / 10)
        }
    }

    @Test
    fun theLastOneShownIsExcludedInANewProcessToo() {
        repeat(20) {
            val before = saved.lastOrNull()
            choice(all, before, Random(it)).next()
            assertNotEquals(before, saved.last())
        }
    }

    @Test
    fun aLastOneNoLongerSelectedDoesNotLimitTheChoice() {
        assertEquals(WATER, choice(setOf(WATER), RINGS).apply { next() }.current)
    }

    @Test
    fun onlyTheEndOfAPomodoroChoosesAndAnInterruptedAnimationCountsAsShown() {
        var now = Duration.ZERO
        val session = TimerSession(
            PhaseDurations.STANDARD,
            Clock { now },
            TimerState(Phase(PhaseType.WORK, 1), TimerStatus.Finished),
            AlertSetting(animation = choice(setOf(RINGS, WATER), RINGS))
        ) {}
        session.tick()
        assertEquals(emptyList<PomodoroAnimation>(), saved)
        session.confirm()
        assertTrue(session.ui.transition)
        assertEquals(WATER, session.animation)
        assertEquals(listOf(WATER), saved)
        // The tap that interrupts it, and the end of the break.
        session.confirm()
        now += 5.minutes
        session.tick()
        session.confirm()
        assertEquals(listOf(WATER), saved)
        now += 25.minutes
        session.tick()
        session.confirm()
        session.onDreamStopped()
        assertEquals(listOf(WATER, RINGS), saved)
    }

    @Test
    fun aTapSelectsAndDeselectsButNeverTheOnlyOne() {
        assertEquals(setOf(RINGS, WATER), setOf(RINGS).toggled(WATER))
        assertEquals(setOf(WATER), setOf(RINGS, WATER).toggled(RINGS))
        assertEquals(setOf(WATER), setOf(WATER).toggled(WATER))
    }

    private companion object {
        const val SEED = 16
        const val RUNS = 3000
    }
}
