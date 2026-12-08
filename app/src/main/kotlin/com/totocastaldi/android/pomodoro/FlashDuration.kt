package com.totocastaldi.android.pomodoro

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * How long the end-of-phase alert flashes (REQ-ALERT-001), in the order of the settings screen, with the [id] saved on
 * disk, which never changes, and the [limit] after which the flash stops by itself, null to flash until the tap.
 */
enum class FlashDuration(val id: String, val limit: Duration?) {
    UNTIL_TAP("until_tap", null),
    SECONDS_5("5s", 5.seconds),
    SECONDS_15("15s", 15.seconds),
    SECONDS_30("30s", 30.seconds),
    SECONDS_60("60s", 60.seconds);

    companion object {
        /** The duration until the user chooses. */
        val DEFAULT = UNTIL_TAP

        /** The duration saved as [id]; [DEFAULT] without one or with an unknown one. */
        fun ofId(id: String?): FlashDuration = entries.find { it.id == id } ?: DEFAULT
    }
}
