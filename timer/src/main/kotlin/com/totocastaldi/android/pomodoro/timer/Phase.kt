package com.totocastaldi.android.pomodoro.timer

/** The three kinds of phase of the cycle (REQ-TIMER-001). */
enum class PhaseType { WORK, SHORT_BREAK, LONG_BREAK }

/**
 * A phase of the cycle: its [type] and the position of its pomodoro in the cycle, 1 to [POMODOROS_PER_CYCLE].
 * A break has the position of the pomodoro it follows.
 */
data class Phase(val type: PhaseType, val cyclePosition: Int) {
    init {
        require(isValid(type, cyclePosition)) { "Not a phase of the cycle: $type at $cyclePosition" }
    }

    /**
     * The pomodoros of the cycle already passed, completed or skipped, 0 to [POMODOROS_PER_CYCLE]: in a break also the
     * one it follows.
     */
    val passedPomodoros: Int get() = if (type == PhaseType.WORK) cyclePosition - 1 else cyclePosition

    /**
     * The phase that follows this one:
     * WORK(1) → SHORT_BREAK → WORK(2) → SHORT_BREAK → WORK(3) → SHORT_BREAK → WORK(4) → LONG_BREAK → WORK(1).
     */
    fun next(): Phase = when (type) {
        PhaseType.WORK ->
            if (cyclePosition < POMODOROS_PER_CYCLE) {
                Phase(PhaseType.SHORT_BREAK, cyclePosition)
            } else {
                Phase(PhaseType.LONG_BREAK, cyclePosition)
            }

        PhaseType.SHORT_BREAK -> Phase(PhaseType.WORK, cyclePosition + 1)

        PhaseType.LONG_BREAK -> FIRST
    }

    companion object {
        /** Pomodoros of a cycle: the long break follows the last one. */
        const val POMODOROS_PER_CYCLE = 4

        /** The first pomodoro of the cycle. */
        val FIRST = Phase(PhaseType.WORK, 1)

        /** Whether [type] at [cyclePosition] is a phase of the cycle. */
        fun isValid(type: PhaseType, cyclePosition: Int): Boolean = when (type) {
            PhaseType.WORK -> cyclePosition in 1..POMODOROS_PER_CYCLE
            PhaseType.SHORT_BREAK -> cyclePosition in 1 until POMODOROS_PER_CYCLE
            PhaseType.LONG_BREAK -> cyclePosition == POMODOROS_PER_CYCLE
        }
    }
}

/** The duration of a phase of [type]. */
fun PhaseDurations.of(type: PhaseType) = when (type) {
    PhaseType.WORK -> work
    PhaseType.SHORT_BREAK -> shortBreak
    PhaseType.LONG_BREAK -> longBreak
}
