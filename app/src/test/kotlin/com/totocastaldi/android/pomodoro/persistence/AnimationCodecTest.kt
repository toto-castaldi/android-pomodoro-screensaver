package com.totocastaldi.android.pomodoro.persistence

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.totocastaldi.android.pomodoro.PomodoroAnimation
import com.totocastaldi.android.pomodoro.PomodoroAnimation.RINGS
import com.totocastaldi.android.pomodoro.PomodoroAnimation.WATER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnimationCodecTest {
    private fun read(saved: String) = mutablePreferencesOf(TimerKeys.ANIMATIONS to saved).readAnimations()

    @Test
    fun onlyRingsIsSelectedWithoutAKnownSavedValue() {
        assertEquals(setOf(RINGS), mutablePreferencesOf().readAnimations())
        for (saved in listOf("", "unknown", "unknown,other", ",")) assertEquals(setOf(RINGS), read(saved))
    }

    @Test
    fun unknownValuesAreIgnored() {
        assertEquals(setOf(WATER), read("unknown,water"))
        assertEquals(setOf(RINGS, WATER), read("rings,unknown,water"))
    }

    @Test
    fun theAnimationOfTheSingleChoiceIsTheOnlyOneSelected() {
        for (animation in PomodoroAnimation.entries) assertEquals(setOf(animation), read(animation.id))
        // The key and the ids of the single choice, which are on the phones.
        assertEquals("pref_pomodoro_animation", TimerKeys.ANIMATIONS.name)
        assertEquals(setOf(WATER), read("water"))
        assertEquals(setOf(RINGS), read("rings"))
    }

    @Test
    fun everySelectionIsReadAsWritten() {
        val all = PomodoroAnimation.entries
        for (bits in 1 until (1 shl all.size)) {
            val selection = all.filter { bits and (1 shl it.ordinal) != 0 }.toSet()
            assertEquals(selection, mutablePreferencesOf().apply { writeAnimations(selection) }.readAnimations())
        }
        assertEquals(all.size, all.distinctBy { it.id }.size)
    }

    @Test
    fun theLastAnimationShownIsReadAsWrittenAndNoneWithoutAKnownOne() {
        assertNull(mutablePreferencesOf().readLastAnimation())
        assertNull(mutablePreferencesOf(TimerKeys.LAST_ANIMATION to "unknown").readLastAnimation())
        for (animation in PomodoroAnimation.entries) {
            val written = mutablePreferencesOf().apply { writeLastAnimation(animation) }
            assertEquals(animation, written.readLastAnimation())
        }
    }
}
