package com.totocastaldi.android.pomodoro

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager

/**
 * Plays the phone's default notification sound once, on the notification stream, only when the system would let
 * a notification sound (REQ-ALERT-002, docs/design/dream-service.md).
 */
class NotificationSound(private val context: Context) {
    fun play() {
        val audio = context.getSystemService(AudioManager::class.java)
        val notifications = context.getSystemService(NotificationManager::class.java)
        if (!notificationSoundAllowed(audio.ringerMode, notifications.currentInterruptionFilter)) return
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        RingtoneManager.getRingtone(context, uri)?.apply {
            audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            play()
        }
    }
}

/**
 * Whether a notification may sound: the ringer is in normal mode (not silent or vibrate) and Do Not Disturb lets
 * everything through.
 */
fun notificationSoundAllowed(ringerMode: Int, interruptionFilter: Int): Boolean =
    ringerMode == AudioManager.RINGER_MODE_NORMAL && interruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL
