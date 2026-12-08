package com.totocastaldi.android.pomodoro

import android.content.ComponentName
import android.content.pm.PackageManager
import android.service.dreams.DreamService
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.totocastaldi.android.pomodoro.persistence.TimerStore
import com.totocastaldi.android.pomodoro.ui.PomodoroTags
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The settings screen opened by "Customize" (REQ-DREAM-004) on the app's own preferences file, the one the
 * screensaver reads; the choices found there are put back at the end.
 */
@RunWith(AndroidJUnit4::class)
class SettingsActivityTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    /** A store opened as the screensaver opens its own. */
    private val dreamStore = TimerStore.of(context)
    private var original = false
    private var originalAnimations = emptySet<PomodoroAnimation>()
    private var originalFlash = FlashDuration.DEFAULT

    @Before
    fun readTheChoice() {
        original = runBlocking { dreamStore.loadSoundEnabled() }
        originalAnimations = runBlocking { dreamStore.animations.first() }
        originalFlash = runBlocking { dreamStore.loadFlashDuration() }
    }

    @After
    fun restoreTheChoice() {
        save(original)
        select(originalAnimations)
        save(originalFlash)
    }

    /** Saves [animations] as the selection: first adds, then removes, as at least one is always selected. */
    private fun select(animations: Set<PomodoroAnimation>) {
        val selected = runBlocking { dreamStore.animations.first() }
        (animations - selected).forEach(dreamStore::toggleAnimation)
        (selected - animations).forEach(dreamStore::toggleAnimation)
        waitForSaved(animations)
    }

    private fun waitForSaved(animations: Set<PomodoroAnimation>) {
        runBlocking { withTimeout(TIMEOUT_MS) { dreamStore.animations.first { it == animations } } }
    }

    private fun option(animation: PomodoroAnimation) =
        compose.onNodeWithTag(PomodoroTags.SETTINGS_ANIMATION + animation.id)

    /** Waits for the list of all the animations with only [selected] checked. */
    private fun waitForAnimations(selected: Set<PomodoroAnimation>) = compose.waitUntil(TIMEOUT_MS) {
        runCatching {
            PomodoroAnimation.entries.forEach {
                if (it in selected) option(it).assertIsOn() else option(it).assertIsOff()
            }
        }.isSuccess
    }

    @Test
    fun theScreenSelectsMoreAnimationsAndNeverDeselectsTheLastOne() {
        val all = PomodoroAnimation.entries
        select(setOf(all.first()))
        ActivityScenario.launch(SettingsActivity::class.java).use {
            var selected = setOf(all.first())
            fun tap(animation: PomodoroAnimation) {
                option(animation).performScrollTo().assertTextEquals(context.getString(animation.title)).performClick()
                selected = selected.toggled(animation)
                waitForAnimations(selected)
                waitForSaved(selected)
            }
            waitForAnimations(selected)
            option(all.first()).assertIsNotEnabled()
            all.drop(1).forEach(::tap)
            assertEquals(all.toSet(), selected)
            all.forEach { option(it).assertIsEnabled() }
            all.dropLast(1).forEach(::tap)
            assertEquals(setOf(all.last()), selected)
            option(all.last()).assertIsNotEnabled()
            tap(all.last())
            assertEquals(setOf(all.last()), selected)
        }
    }

    private fun save(duration: FlashDuration) {
        dreamStore.saveFlashDuration(duration)
        waitForSaved(duration)
    }

    private fun waitForSaved(duration: FlashDuration) {
        runBlocking { dreamStore.flashDuration.first { it == duration } }
    }

    private fun option(duration: FlashDuration) = compose.onNodeWithTag(PomodoroTags.SETTINGS_FLASH + duration.id)

    /** Waits for the list of all the durations with only [chosen] selected. */
    private fun waitForFlash(chosen: FlashDuration) = compose.waitUntil(TIMEOUT_MS) {
        runCatching {
            FlashDuration.entries.forEach {
                if (it == chosen) option(it).assertIsSelected() else option(it).assertIsNotSelected()
            }
        }.isSuccess
    }

    private fun label(duration: FlashDuration) = duration.limit?.inWholeSeconds?.toInt()
        ?.let { context.resources.getQuantityString(R.plurals.flash_seconds, it, it) }
        ?: context.getString(R.string.flash_until_tap)

    @Test
    fun theScreenShowsTheSavedFlashDurationAndSavesTheOneTapped() {
        save(FlashDuration.UNTIL_TAP)
        ActivityScenario.launch(SettingsActivity::class.java).use {
            waitForFlash(FlashDuration.UNTIL_TAP)
            for (duration in FlashDuration.entries.reversed()) {
                option(duration).performScrollTo().assertTextEquals(label(duration)).performClick()
                waitForFlash(duration)
                waitForSaved(duration)
            }
        }
    }

    /** Saves the choice as the button of the screensaver does, and waits for the write. */
    private fun save(enabled: Boolean) {
        dreamStore.saveSoundEnabled(enabled)
        waitForSaved(enabled)
    }

    private fun waitForSaved(enabled: Boolean) {
        runBlocking { dreamStore.soundEnabled.first { it == enabled } }
    }

    private fun switch() = compose.onNodeWithTag(PomodoroTags.SETTINGS_SOUND)

    private fun waitForSwitch(on: Boolean) = compose.waitUntil(TIMEOUT_MS) {
        runCatching { if (on) switch().assertIsOn() else switch().assertIsOff() }.isSuccess
    }

    @Test
    fun theScreenShowsTheSavedChoice() {
        for (enabled in listOf(true, false)) {
            save(enabled)
            ActivityScenario.launch(SettingsActivity::class.java).use { waitForSwitch(enabled) }
        }
    }

    @Test
    fun aChangeOnTheScreenIsTheChoiceTheScreensaverReads() {
        save(false)
        ActivityScenario.launch(SettingsActivity::class.java).use {
            waitForSwitch(false)
            switch().performClick()
            waitForSwitch(true)
            waitForSaved(true)
            assertEquals(true, runBlocking { TimerStore.of(context).loadSoundEnabled() })
            switch().performClick()
            waitForSwitch(false)
            waitForSaved(false)
        }
    }

    @Test
    fun aChangeInTheScreensaverIsShownByTheOpenScreen() {
        save(false)
        ActivityScenario.launch(SettingsActivity::class.java).use {
            waitForSwitch(false)
            save(true)
            waitForSwitch(true)
        }
    }

    @Test
    fun theScreensaverDeclaresTheScreenAsItsSettings() {
        val service = context.packageManager.getServiceInfo(
            ComponentName(context, PomodoroDream::class.java),
            PackageManager.GET_META_DATA
        )
        val declared = service.loadXmlMetaData(context.packageManager, DreamService.DREAM_META_DATA).use { xml ->
            while (xml.name != "dream") xml.next()
            xml.getAttributeValue("http://schemas.android.com/apk/res/android", "settingsActivity")
        }
        assertEquals(SettingsActivity::class.java.name, declared)
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
    }
}
