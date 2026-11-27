package com.example.model

import androidx.annotation.StringRes
import com.example.R
import java.util.Calendar
import java.util.TimeZone

enum class BubbleSpeed(
    val multiplier: Float,
    @StringRes val labelRes: Int,
) {
    GENTLE(0.68f, R.string.speed_gentle),
    CALM(1.0f, R.string.speed_calm),
    FLOWING(1.42f, R.string.speed_flowing),
}

enum class PeaceThemeStyle(
    @StringRes val labelRes: Int,
) {
    MORNING_DEW(R.string.theme_morning_dew),
    SUNSET_GLOW(R.string.theme_sunset_glow),
    TWILIGHT_CALM(R.string.theme_twilight_calm),
}

enum class AmbientSoundscape(
    @StringRes val labelRes: Int,
) {
    SPA_HARMONY(R.string.soundscape_spa_harmony),
    GENTLE_OCEAN(R.string.soundscape_gentle_ocean),
    SOFT_RAIN(R.string.soundscape_soft_rain),
}

data class PeaceSettings(
    val bubbleTonesEnabled: Boolean = false,
    val bubbleToneVolume: Float = 0.70f,
    val ambientSoundEnabled: Boolean = false,
    val ambientVolume: Float = 0.50f,
    val ambientSoundscape: AmbientSoundscape = AmbientSoundscape.SPA_HARMONY,
    val bubbleSpeed: BubbleSpeed = BubbleSpeed.CALM,
    val showWordsClearly: Boolean = false,
    val reducedMotion: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,
    val themeStyle: PeaceThemeStyle = PeaceThemeStyle.MORNING_DEW,
)

data class PeaceBubble(
    val id: Long,
    val word: String,
    val xPx: Float,
    val yPx: Float,
    val baseXPx: Float,
    val radiusPx: Float,
    val speedPxPerSec: Float,
    val driftAmpPx: Float,
    val driftFreqRad: Float,
    val driftPhase: Float,
    val huePhase: Float,
    val wobblePhase: Float,
    val ageSeconds: Float = 0f,
    val spawnFadeAlpha: Float = 1f,
    val stardustAccumSec: Float = 0f,
)

data class StardustParticle(
    val id: Long,
    val xPx: Float,
    val yPx: Float,
    val vxPxPerSec: Float,
    val vyPxPerSec: Float,
    val radiusPx: Float,
    val huePhase: Float,
    val twinklePhase: Float,
    val elapsedSeconds: Float = 0f,
    val lifetimeSeconds: Float = 1.6f,
)

data class RippleParticle(
    val angleRad: Float,
    val speedPx: Float,
    val radiusPx: Float,
    val hueOffset: Float,
)

data class PopEffect(
    val id: Long,
    val xPx: Float,
    val yPx: Float,
    val startRadiusPx: Float,
    val huePhase: Float,
    val elapsedSeconds: Float = 0f,
    val durationSeconds: Float = 0.85f,
    val particles: List<RippleParticle>,
)

data class RevealedWord(
    val id: Long,
    val word: String,
    val xPx: Float,
    val yPx: Float,
    val elapsedSeconds: Float = 0f,
    val holdDurationSeconds: Float = 2.0f,
    val fadeDurationSeconds: Float = 0.9f,
) {
    val totalDurationSeconds: Float get() = holdDurationSeconds + fadeDurationSeconds

    val alpha: Float
        get() {
            val fadeIn = (elapsedSeconds / 0.22f).coerceIn(0f, 1f)
            val fadeOut = if (elapsedSeconds <= holdDurationSeconds) {
                1f
            } else {
                1f - ((elapsedSeconds - holdDurationSeconds) / fadeDurationSeconds).coerceIn(0f, 1f)
            }
            return fadeIn * fadeOut
        }
}

object PeaceWords {
    val all: List<String> = listOf(
        "Hope",
        "Love",
        "Peace",
        "Joy",
        "Kindness",
        "Courage",
        "Breathe",
        "Belong",
        "Wonder",
        "Rest",
        "Grace",
        "Trust",
        "Compassion",
        "Patience",
        "Gratitude",
        "Forgive",
        "Together",
        "Gentle",
        "Listen",
        "Enough",
        "Create",
        "Delight",
        "Welcome",
        "Stillness",
        "Renew",
    )
}

object DailyAffirmations {
    val all: List<String> = listOf(
        "I welcome this moment with a soft heart and steady breath.",
        "Peace begins in the quiet space I give myself today.",
        "I release what I cannot hold and trust the gentle unfolding of today.",
        "There is no rush; I am allowed to move at the pace of calm.",
        "I offer myself the same kindness I freely give to others.",
        "Each breath brings me home to stillness and clarity.",
        "I am enough, just as I am, in this present moment.",
        "Small moments of quiet care nourish my whole day.",
        "I let go of tension and make room for wonder and ease.",
        "Today I choose patience, warmth, and gentle curiosity.",
        "My presence is a quiet gift to the world around me.",
        "Even amidst busyness, I carry a calm sanctuary within.",
        "I listen deeply to what brings rest and renewal to my spirit.",
        "Hope grows quietly wherever I choose compassion.",
        "I honor my need to pause, breathe, and begin again.",
        "Gratitude softens the edges of today and reveals hidden light.",
        "I am supported, grounded, and open to quiet joy.",
        "Letting go creates space for something gentle and new.",
        "I meet today with an unhurried mind and a welcoming heart.",
        "Stillness is always only one slow breath away.",
        "I forgive myself gently and step forward with grace.",
        "Every calm pause strengthens my capacity for peace.",
        "I notice beauty in simple, ordinary moments today.",
        "My breath anchors me softly to what truly matters.",
        "I trust my quiet resilience and honor my own rhythm.",
        "Today I sow seeds of kindness, patience, and belonging.",
        "Rest is not a detour; it is part of a whole and peaceful life.",
        "I welcome delight without needing everything to be perfect.",
        "I breathe in calm, and I breathe out whatever feels heavy.",
        "Courage can be quiet, gentle, and steady.",
        "Together with this moment, I am at peace.",
    )

    fun localEpochDay(calendar: Calendar = Calendar.getInstance()): Long {
        val utcMidnight = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH),
            )
        }
        return utcMidnight.timeInMillis / 86_400_000L
    }

    fun forCalendar(calendar: Calendar = Calendar.getInstance()): String {
        val localEpochDay = localEpochDay(calendar)
        val index = (((localEpochDay % all.size) + all.size) % all.size).toInt()
        return all[index]
    }
}

data class PeaceStreakState(
    val streakDays: Int = 0,
    val lastActiveEpochDay: Long = -1L,
    val popsToday: Int = 0,
) {
    val heartFillProgress: Float
        get() = (popsToday.toFloat() / DAILY_HEART_GOAL_POPS.toFloat()).coerceIn(0f, 1f)

    companion object {
        const val DAILY_HEART_GOAL_POPS = 5
    }
}

object StreakTracker {
    fun normalizeForDay(state: PeaceStreakState, todayEpochDay: Long): PeaceStreakState {
        return when {
            state.lastActiveEpochDay < 0L -> PeaceStreakState()
            state.lastActiveEpochDay == todayEpochDay -> state
            state.lastActiveEpochDay == todayEpochDay - 1L -> state.copy(popsToday = 0)
            else -> PeaceStreakState(streakDays = 0, lastActiveEpochDay = -1L, popsToday = 0)
        }
    }

    fun recordSessionStart(state: PeaceStreakState, todayEpochDay: Long): PeaceStreakState {
        return when {
            state.lastActiveEpochDay == todayEpochDay -> state
            state.lastActiveEpochDay == todayEpochDay - 1L -> PeaceStreakState(
                streakDays = (state.streakDays + 1).coerceAtLeast(1),
                lastActiveEpochDay = todayEpochDay,
                popsToday = 0,
            )
            else -> PeaceStreakState(
                streakDays = 1,
                lastActiveEpochDay = todayEpochDay,
                popsToday = 0,
            )
        }
    }

    fun recordBubblePop(state: PeaceStreakState, todayEpochDay: Long): PeaceStreakState {
        val activeToday = recordSessionStart(state, todayEpochDay)
        return activeToday.copy(popsToday = activeToday.popsToday + 1)
    }
}
