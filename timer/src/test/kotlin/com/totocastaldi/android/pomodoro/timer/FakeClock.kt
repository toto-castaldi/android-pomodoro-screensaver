package com.totocastaldi.android.pomodoro.timer

import kotlin.time.Duration

/** A clock that moves only when the test advances it. */
class FakeClock(var time: Duration = Duration.ZERO) : Clock {
    override fun now() = time

    fun advance(by: Duration) {
        time += by
    }
}
