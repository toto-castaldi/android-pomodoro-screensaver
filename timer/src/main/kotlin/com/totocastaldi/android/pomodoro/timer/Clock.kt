package com.totocastaldi.android.pomodoro.timer

import kotlin.time.Duration

/**
 * A monotonic clock: [now] is the time elapsed since an arbitrary origin and never goes back. The timer measures
 * the time of a running phase only through it, so tests inject a fake one.
 */
fun interface Clock {
    fun now(): Duration
}
