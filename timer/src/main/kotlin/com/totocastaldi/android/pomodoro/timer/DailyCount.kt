package com.totocastaldi.android.pomodoro.timer

import java.time.LocalDate

/** The pomodoros completed on the local [date] (REQ-TIMER-004): [count] on that date, zero on any other. */
data class DailyCount(val date: LocalDate, val count: Int) {
    init {
        require(count >= 0) { "Negative count: $count" }
    }

    /** The pomodoros completed on [day]. */
    fun on(day: LocalDate): Int = if (day == date) count else 0

    /** This count with one more pomodoro completed on [day]: a new day starts again from one. */
    fun plusOne(day: LocalDate): DailyCount = DailyCount(day, on(day) + 1)

    companion object {
        /** No pomodoro completed yet. */
        val NONE = DailyCount(LocalDate.MIN, 0)
    }
}
