package com.totocastaldi.android.pomodoro.timer

import com.totocastaldi.android.pomodoro.timer.PhaseType.LONG_BREAK
import com.totocastaldi.android.pomodoro.timer.PhaseType.SHORT_BREAK
import com.totocastaldi.android.pomodoro.timer.PhaseType.WORK
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PhaseTest {
    @Test
    fun theCycleAlternatesFourPomodorosWithShortBreaksThenALongBreakAndStartsAgain() {
        val expected = listOf(
            Phase(WORK, 1),
            Phase(SHORT_BREAK, 1),
            Phase(WORK, 2),
            Phase(SHORT_BREAK, 2),
            Phase(WORK, 3),
            Phase(SHORT_BREAK, 3),
            Phase(WORK, 4),
            Phase(LONG_BREAK, 4),
            Phase(WORK, 1)
        )
        assertEquals(expected, generateSequence(Phase.FIRST) { it.next() }.take(expected.size).toList())
    }

    @Test
    fun aPomodoroIsPassedFromItsBreakUntilTheNewCycle() {
        val passed = generateSequence(Phase.FIRST) { it.next() }.take(9).map { it.passedPomodoros }.toList()
        assertEquals(listOf(0, 1, 1, 2, 2, 3, 3, 4, 0), passed)
    }

    @Test
    fun rejectsPhasesOutsideTheCycle() {
        assertThrows(IllegalArgumentException::class.java) { Phase(WORK, 0) }
        assertThrows(IllegalArgumentException::class.java) { Phase(WORK, 5) }
        assertThrows(IllegalArgumentException::class.java) { Phase(SHORT_BREAK, 4) }
        assertThrows(IllegalArgumentException::class.java) { Phase(LONG_BREAK, 3) }
    }
}
