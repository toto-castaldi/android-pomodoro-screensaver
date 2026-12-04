package com.totocastaldi.android.pomodoro

import android.app.NotificationManager
import android.media.AudioManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The end-of-phase sound follows the rules of a notification (REQ-ALERT-002). */
class NotificationSoundTest {
    @Test
    fun soundsOnlyWithTheRingerNormalAndDoNotDisturbOff() {
        assertTrue(
            notificationSoundAllowed(AudioManager.RINGER_MODE_NORMAL, NotificationManager.INTERRUPTION_FILTER_ALL)
        )
    }

    @Test
    fun silentOrVibrateRingerMutesIt() {
        for (mode in listOf(AudioManager.RINGER_MODE_SILENT, AudioManager.RINGER_MODE_VIBRATE)) {
            assertFalse(notificationSoundAllowed(mode, NotificationManager.INTERRUPTION_FILTER_ALL))
        }
    }

    @Test
    fun doNotDisturbMutesIt() {
        val filters = listOf(
            NotificationManager.INTERRUPTION_FILTER_PRIORITY,
            NotificationManager.INTERRUPTION_FILTER_ALARMS,
            NotificationManager.INTERRUPTION_FILTER_NONE,
            NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        )
        for (filter in filters) assertFalse(notificationSoundAllowed(AudioManager.RINGER_MODE_NORMAL, filter))
    }
}
