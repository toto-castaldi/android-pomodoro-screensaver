package com.totocastaldi.android.pomodoro

import com.totocastaldi.android.pomodoro.RotationSuggestion.Companion.SUGGESTION_TIMEOUT
import com.totocastaldi.android.pomodoro.RotationSuggestion.Companion.UNKNOWN_TILT
import com.totocastaldi.android.pomodoro.RotationSuggestion.Companion.rotationOfTilt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The rotation icon of the app with the automatic rotation of Android off (REQ-APP-001). */
class RotationSuggestionTest {
    private val suggestion = RotationSuggestion()

    private fun tilt(degrees: Int, screen: Int = PORTRAIT, autoRotate: Boolean = false, now: Duration = START) =
        suggestion.onTilt(degrees, screen, autoRotate, now)

    private fun shown(screen: Int = PORTRAIT, autoRotate: Boolean = false, now: Duration = START) =
        suggestion.shown(screen, autoRotate, now)

    @Test
    fun theTiltGivesTheRotationOfTheScreenThatMatchesThePhone() {
        assertEquals(PORTRAIT, rotationOfTilt(0, null))
        assertEquals(PORTRAIT, rotationOfTilt(350, null))
        // Right side up: landscape; left side up: reverse landscape.
        assertEquals(LANDSCAPE, rotationOfTilt(270, null))
        assertEquals(REVERSE_LANDSCAPE, rotationOfTilt(90, null))
        assertEquals(RotationSuggestion.UPSIDE_DOWN, rotationOfTilt(180, null))
    }

    @Test
    fun aTiltNearHalfWayKeepsThePreviousRotation() {
        assertEquals(PORTRAIT, rotationOfTilt(50, PORTRAIT))
        assertEquals(PORTRAIT, rotationOfTilt(300, PORTRAIT))
        assertEquals(REVERSE_LANDSCAPE, rotationOfTilt(65, PORTRAIT))
        assertEquals(REVERSE_LANDSCAPE, rotationOfTilt(40, REVERSE_LANDSCAPE))
        assertEquals(LANDSCAPE, rotationOfTilt(320, LANDSCAPE))
    }

    @Test
    fun aFlatPhoneKeepsThePreviousRotation() {
        assertNull(rotationOfTilt(UNKNOWN_TILT, null))
        assertEquals(LANDSCAPE, rotationOfTilt(UNKNOWN_TILT, LANDSCAPE))
    }

    @Test
    fun turningThePhoneWithTheAutomaticRotationOffShowsTheSuggestionForAFewSeconds() {
        tilt(0)
        assertNull(shown())
        tilt(270, now = START)
        assertEquals(LANDSCAPE, shown())
        assertEquals(LANDSCAPE, shown(now = START + SUGGESTION_TIMEOUT - 1.milliseconds))
        assertNull(shown(now = START + SUGGESTION_TIMEOUT))
        // Held still in the same orientation, it does not come back.
        tilt(275, now = START + 10.seconds)
        assertNull(shown(now = START + 10.seconds))
    }

    @Test
    fun theSuggestionGoesAwayWhenThePhoneIsTurnedBack() {
        tilt(0)
        tilt(90)
        assertEquals(REVERSE_LANDSCAPE, shown())
        tilt(0)
        assertNull(shown())
    }

    @Test
    fun withTheAutomaticRotationOnThereIsNoSuggestion() {
        tilt(0, autoRotate = true)
        tilt(270, autoRotate = true)
        assertNull(shown(autoRotate = true))
        // Shown with the automatic rotation off, it goes away when it is turned on.
        tilt(0)
        tilt(90)
        assertNull(shown(autoRotate = true))
    }

    @Test
    fun thereIsNoSuggestionForTheRotationOfTheScreenNorUpsideDown() {
        tilt(270, screen = LANDSCAPE)
        assertNull(shown(screen = LANDSCAPE))
        tilt(180, screen = LANDSCAPE)
        assertNull(shown(screen = LANDSCAPE))
    }

    @Test
    fun theSuggestionGoesAwayWhenTheScreenTurnsByItself() {
        tilt(0)
        tilt(270)
        assertNull(shown(screen = LANDSCAPE))
    }

    @Test
    fun aFlatPhoneDoesNotShowTheSuggestion() {
        tilt(270, screen = LANDSCAPE)
        tilt(UNKNOWN_TILT, screen = LANDSCAPE)
        assertNull(shown(screen = LANDSCAPE))
    }

    @Test
    fun theTapGivesTheRotationOfThePhoneOnce() {
        tilt(0)
        tilt(270)
        assertEquals(LANDSCAPE, suggestion.accept(PORTRAIT, autoRotate = false, now = START + 1.seconds))
        assertNull(shown())
        assertNull(suggestion.accept(PORTRAIT, autoRotate = false, now = START + 1.seconds))
        // Turned back to portrait, the new suggestion turns the screen back.
        tilt(0, screen = LANDSCAPE, now = START + 2.seconds)
        assertEquals(PORTRAIT, suggestion.accept(LANDSCAPE, autoRotate = false, now = START + 3.seconds))
    }

    @Test
    fun aTapAfterTheSuggestionWentAwayDoesNothing() {
        tilt(0)
        tilt(270)
        assertNull(suggestion.accept(PORTRAIT, autoRotate = false, now = START + SUGGESTION_TIMEOUT))
    }

    @Test
    fun theSuggestionIsShownForAboutFiveSeconds() {
        assertEquals(5.seconds, SUGGESTION_TIMEOUT)
    }

    private companion object {
        const val PORTRAIT = 0
        const val LANDSCAPE = 1
        const val REVERSE_LANDSCAPE = 3
        val START = 100.seconds
    }
}
