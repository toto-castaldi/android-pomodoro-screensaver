package com.totocastaldi.android.pomodoro.timer

import java.time.Instant
import java.time.ZoneId
import kotlin.time.toJavaDuration

/** A wall clock in [zone] that reads [start] when [clock] is at [origin] and then moves with [clock]. */
class FakeCalendar(
    private val clock: FakeClock,
    private val start: Instant,
    private val zone: ZoneId,
    private val origin: kotlin.time.Duration = clock.time
) : java.time.Clock() {
    override fun getZone(): ZoneId = zone

    override fun withZone(zone: ZoneId) = FakeCalendar(clock, start, zone, origin)

    override fun instant(): Instant = start.plus((clock.time - origin).toJavaDuration())
}
