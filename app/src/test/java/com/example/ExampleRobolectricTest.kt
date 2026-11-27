package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.model.DailyAffirmations
import com.example.model.PeaceStreakState
import com.example.model.PeaceWords
import com.example.model.StreakTracker
import com.example.ui.PeaceBubblesViewModel
import com.example.ui.components.PeaceBubblesScreen
import com.example.ui.theme.PeaceBubblesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app metadata strings and word deck are configured`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Peace Bubbles", context.getString(R.string.app_name))
        assertEquals("PeaceGrooves • imagine. create. peace.", context.getString(R.string.footer_brand))
        assertEquals(25, PeaceWords.all.size)
        assertTrue(PeaceWords.all.containsAll(listOf("Hope", "Love", "Peace", "Stillness", "Renew")))
    }

    @Test
    fun `daily affirmation stays consistent within 24h day and changes next day`() {
        val day1Morning = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 26, 8, 15, 0)
        }
        val day1Night = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 26, 23, 55, 0)
        }
        val day2Morning = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 27, 0, 5, 0)
        }

        val morningText = DailyAffirmations.forCalendar(day1Morning)
        val nightText = DailyAffirmations.forCalendar(day1Night)
        val nextDayText = DailyAffirmations.forCalendar(day2Morning)

        assertEquals(morningText, nightText)
        assertNotEquals(morningText, nextDayText)
    }

    @Test
    fun `viewModel starts silent and reveals word on bubble pop`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = PeaceBubblesViewModel(app)
        val initial = vm.uiState.value
        assertTrue(initial.isWelcomeScreen)
        assertFalse(initial.settings.bubbleTonesEnabled)
        assertFalse(initial.settings.ambientSoundEnabled)
        assertTrue(initial.dailyAffirmation.isNotBlank())

        vm.updateCanvasSize(1080f, 1920f, 3f)
        vm.beginSession()
        val activeState = vm.uiState.value
        assertFalse(activeState.isWelcomeScreen)
        assertTrue(activeState.bubbles.isNotEmpty())

        val firstBubble = activeState.bubbles.first()
        vm.popBubble(firstBubble.id)

        val poppedState = vm.uiState.value
        assertTrue(poppedState.bubbles.none { it.id == firstBubble.id })
        assertEquals(1, poppedState.popEffects.size)
        assertEquals(1, poppedState.revealedWords.size)
        assertEquals(firstBubble.word, poppedState.revealedWords.first().word)
    }

    @Test
    fun `floating bubbles emit trailing stardust unless reduced motion is active`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = PeaceBubblesViewModel(app)
        vm.updateCanvasSize(1080f, 1920f, 3f)
        vm.beginSession()

        repeat(15) {
            vm.advanceFrame(0.033f)
        }
        assertTrue(vm.uiState.value.stardustParticles.isNotEmpty())

        vm.setSystemReducedMotion(true)
        vm.advanceFrame(0.033f)
        assertTrue(vm.uiState.value.stardustParticles.isEmpty())
    }

    @Test
    fun `daily streak increments on consecutive days resets if missed and fills heart`() {
        val day10 = 100L
        var streak = StreakTracker.recordSessionStart(PeaceStreakState(), day10)
        assertEquals(1, streak.streakDays)
        assertEquals(0f, streak.heartFillProgress, 0.001f)

        repeat(5) {
            streak = StreakTracker.recordBubblePop(streak, day10)
        }
        assertEquals(1, streak.streakDays)
        assertEquals(1f, streak.heartFillProgress, 0.001f)

        // Consecutive day 11 starts empty heart and increments streak to 2
        val normalizedDay11 = StreakTracker.normalizeForDay(streak, day10 + 1L)
        assertEquals(1, normalizedDay11.streakDays)
        assertEquals(0f, normalizedDay11.heartFillProgress, 0.001f)

        val activeDay11 = StreakTracker.recordBubblePop(normalizedDay11, day10 + 1L)
        assertEquals(2, activeDay11.streakDays)
        assertEquals(0.2f, activeDay11.heartFillProgress, 0.001f)

        // Missing a day resets streak back to 0 normalized / 1 on next play
        val afterGap = StreakTracker.normalizeForDay(activeDay11, day10 + 3L)
        assertEquals(0, afterGap.streakDays)
        assertEquals(0f, afterGap.heartFillProgress, 0.001f)
    }

    @Test
    fun `welcome daily affirmation begin and settings sheet render and interact`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = PeaceBubblesViewModel(app)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            PeaceBubblesTheme {
                PeaceBubblesScreen(viewModel = vm)
            }
        }
        composeRule.mainClock.advanceTimeBy(100)

        composeRule.onNodeWithTag("daily_heart_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("daily_affirmation_header").assertIsDisplayed()
        composeRule.onNodeWithTag("daily_affirmation_text").assertIsDisplayed()
        composeRule.onNodeWithText("A little space to breathe.").assertIsDisplayed()
        composeRule.onNodeWithTag("begin_button").performClick()
        composeRule.mainClock.advanceTimeBy(500)

        composeRule.onNodeWithTag("daily_heart_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("daily_streak_count", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("pause_toggle_button").performClick()
        composeRule.mainClock.advanceTimeBy(150)
        composeRule.onNodeWithTag("paused_badge").assertIsDisplayed()

        // Simulation is paused so no infinite frame loops remain; autoAdvance can run sheet & scroll animations cleanly
        composeRule.mainClock.autoAdvance = true

        composeRule.onNodeWithTag("play_settings_button").performClick()
        composeRule.waitForIdle()

        listOf(
            "theme_option_morning_dew",
            "theme_option_sunset_glow",
            "theme_option_twilight_calm",
            "bubble_tones_switch",
            "bubble_tone_volume_slider",
            "ambient_sound_switch",
            "ambient_volume_slider",
            "soundscape_chip_spa_harmony",
            "soundscape_chip_gentle_ocean",
            "soundscape_chip_soft_rain",
            "show_words_clearly_switch",
            "reduced_motion_switch",
            "haptic_feedback_switch",
        ).forEach { tag ->
            composeRule.onNodeWithTag(tag).performScrollTo()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
        }

        composeRule.onNodeWithTag("theme_option_sunset_glow").performScrollTo()
        composeRule.onNodeWithTag("theme_option_sunset_glow").performClick()
        composeRule.onNodeWithTag("soundscape_chip_gentle_ocean").performScrollTo()
        composeRule.onNodeWithTag("soundscape_chip_gentle_ocean").performClick()
        composeRule.onNodeWithTag("haptic_feedback_switch").performScrollTo()
        composeRule.onNodeWithTag("haptic_feedback_switch").performClick()
        composeRule.waitForIdle()
    }
}
