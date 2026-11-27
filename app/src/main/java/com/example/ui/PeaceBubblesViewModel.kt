package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.BubbleAudioEngine
import com.example.audio.BubbleHapticEngine
import com.example.data.SettingsRepository
import com.example.model.BubbleSpeed
import com.example.model.DailyAffirmations
import com.example.model.PeaceBubble
import com.example.model.PeaceSettings
import com.example.model.PeaceStreakState
import com.example.model.PeaceWords
import com.example.model.PopEffect
import com.example.model.RevealedWord
import com.example.model.RippleParticle
import com.example.model.StardustParticle
import com.example.model.StreakTracker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

data class PeaceUiState(
    val isWelcomeScreen: Boolean = true,
    val isUserPaused: Boolean = false,
    val isAppInBackground: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val settings: PeaceSettings = PeaceSettings(),
    val systemReducedMotion: Boolean = false,
    val dailyAffirmation: String = DailyAffirmations.forCalendar(),
    val streakState: PeaceStreakState = PeaceStreakState(),
    val bubbles: List<PeaceBubble> = emptyList(),
    val stardustParticles: List<StardustParticle> = emptyList(),
    val popEffects: List<PopEffect> = emptyList(),
    val revealedWords: List<RevealedWord> = emptyList(),
    val focusedBubbleId: Long? = null,
) {
    val isSimulationPaused: Boolean
        get() = isUserPaused || isAppInBackground

    val effectiveReducedMotion: Boolean
        get() = settings.reducedMotion || systemReducedMotion
}

class PeaceBubblesViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val audioEngine = BubbleAudioEngine()
    private val hapticEngine = BubbleHapticEngine(application)

    private val _uiState = MutableStateFlow(PeaceUiState())
    val uiState: StateFlow<PeaceUiState> = _uiState.asStateFlow()

    private var canvasWidthPx: Float = 0f
    private var canvasHeightPx: Float = 0f
    private var densityPx: Float = application.resources.displayMetrics.density

    private var nextEntityId: Long = 1L
    private var spawnAccumulatorSec: Float = 0f
    private val wordDeck = ArrayDeque<String>()

    init {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { loadedSettings ->
                _uiState.update { state ->
                    state.copy(settings = loadedSettings)
                }
                syncAudioEngine()
            }
        }
        viewModelScope.launch {
            settingsRepository.streakFlow.collect { loadedStreak ->
                val normalized = StreakTracker.normalizeForDay(
                    state = loadedStreak,
                    todayEpochDay = DailyAffirmations.localEpochDay(),
                )
                _uiState.update { state ->
                    state.copy(streakState = normalized)
                }
            }
        }
    }

    fun updateCanvasSize(widthPx: Float, heightPx: Float, density: Float) {
        if (widthPx <= 0f || heightPx <= 0f) return
        val wasUninitialized = canvasWidthPx <= 0f || canvasHeightPx <= 0f
        canvasWidthPx = widthPx
        canvasHeightPx = heightPx
        densityPx = density
        if (wasUninitialized && _uiState.value.bubbles.isEmpty()) {
            seedInitialBubbles()
        }
    }

    fun setSystemReducedMotion(reduced: Boolean) {
        _uiState.update { it.copy(systemReducedMotion = reduced) }
    }

    fun refreshDailyAffirmation() {
        val current = DailyAffirmations.forCalendar()
        val today = DailyAffirmations.localEpochDay()
        _uiState.update { state ->
            val normalizedStreak = StreakTracker.normalizeForDay(state.streakState, today)
            if (state.dailyAffirmation == current && state.streakState == normalizedStreak) {
                state
            } else {
                state.copy(
                    dailyAffirmation = current,
                    streakState = normalizedStreak,
                )
            }
        }
    }

    fun beginSession() {
        val today = DailyAffirmations.localEpochDay()
        val updatedStreak = StreakTracker.recordSessionStart(_uiState.value.streakState, today)
        _uiState.update { state ->
            state.copy(
                isWelcomeScreen = false,
                isUserPaused = false,
                streakState = updatedStreak,
                focusedBubbleId = null,
            )
        }
        viewModelScope.launch { settingsRepository.saveStreak(updatedStreak) }
        if (_uiState.value.bubbles.size < desiredBubbleCount()) {
            seedInitialBubbles()
        }
        syncAudioEngine()
    }

    fun returnToWelcome() {
        val currentAffirmation = DailyAffirmations.forCalendar()
        _uiState.update { state ->
            state.copy(
                isWelcomeScreen = true,
                isUserPaused = false,
                dailyAffirmation = currentAffirmation,
                popEffects = emptyList(),
                revealedWords = emptyList(),
                focusedBubbleId = null,
            )
        }
        syncAudioEngine()
    }

    fun toggleUserPause() {
        _uiState.update { state ->
            state.copy(isUserPaused = !state.isUserPaused)
        }
        syncAudioEngine()
    }

    fun setAppInBackground(inBackground: Boolean) {
        _uiState.update { state ->
            state.copy(isAppInBackground = inBackground)
        }
        syncAudioEngine()
    }

    fun setSettingsOpen(open: Boolean) {
        _uiState.update { it.copy(isSettingsOpen = open) }
    }

    fun setFocusedBubble(bubbleId: Long?) {
        _uiState.update { it.copy(focusedBubbleId = bubbleId) }
    }

    fun setBubbleTonesEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setBubbleTonesEnabled(enabled) }
    }

    fun setBubbleToneVolume(volume: Float) {
        viewModelScope.launch { settingsRepository.setBubbleToneVolume(volume) }
    }

    fun setAmbientSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAmbientSoundEnabled(enabled) }
    }

    fun setAmbientVolume(volume: Float) {
        viewModelScope.launch { settingsRepository.setAmbientVolume(volume) }
    }

    fun setAmbientSoundscape(soundscape: com.example.model.AmbientSoundscape) {
        viewModelScope.launch { settingsRepository.setAmbientSoundscape(soundscape) }
    }

    fun setBubbleSpeed(speed: BubbleSpeed) {
        viewModelScope.launch { settingsRepository.setBubbleSpeed(speed) }
    }

    fun setShowWordsClearly(showClearly: Boolean) {
        viewModelScope.launch { settingsRepository.setShowWordsClearly(showClearly) }
    }

    fun setReducedMotion(reduced: Boolean) {
        viewModelScope.launch { settingsRepository.setReducedMotion(reduced) }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticFeedbackEnabled(enabled) }
    }

    fun setThemeStyle(theme: com.example.model.PeaceThemeStyle) {
        viewModelScope.launch { settingsRepository.setThemeStyle(theme) }
    }

    fun popBubble(bubbleId: Long) {
        val state = _uiState.value
        if (state.isWelcomeScreen || state.isSimulationPaused) return

        val target = state.bubbles.firstOrNull { it.id == bubbleId } ?: return
        val minR = 34f * densityPx
        val maxR = 64f * densityPx
        val sizeRatio = ((target.radiusPx - minR) / (maxR - minR)).coerceIn(0f, 1f)

        audioEngine.playBubblePop(sizeRatio)
        if (state.settings.hapticFeedbackEnabled) {
            hapticEngine.triggerBubblePop()
        }

        val particleCount = if (state.effectiveReducedMotion) 4 else 8
        val particles = List(particleCount) { idx ->
            val baseAngle = (2.0 * PI * idx / particleCount).toFloat()
            val jitter = Random.nextFloat() * 0.45f - 0.225f
            RippleParticle(
                angleRad = baseAngle + jitter,
                speedPx = (24f + Random.nextFloat() * 38f) * densityPx,
                radiusPx = (2.2f + Random.nextFloat() * 2.8f) * densityPx,
                hueOffset = Random.nextFloat(),
            )
        }

        // Clamp revealed word safely inside horizontal/vertical screen margins
        val marginX = 88f * densityPx
        val topMargin = 104f * densityPx
        val bottomMargin = 88f * densityPx
        val clampedX = target.xPx.coerceIn(
            marginX.coerceAtMost(canvasWidthPx * 0.5f),
            (canvasWidthPx - marginX).coerceAtLeast(canvasWidthPx * 0.5f),
        )
        val clampedY = target.yPx.coerceIn(
            topMargin.coerceAtMost(canvasHeightPx * 0.5f),
            (canvasHeightPx - bottomMargin).coerceAtLeast(canvasHeightPx * 0.5f),
        )

        val newPop = PopEffect(
            id = nextEntityId++,
            xPx = target.xPx,
            yPx = target.yPx,
            startRadiusPx = target.radiusPx,
            huePhase = target.huePhase,
            durationSeconds = if (state.effectiveReducedMotion) 0.55f else 0.85f,
            particles = particles,
        )

        val newReveal = RevealedWord(
            id = nextEntityId++,
            word = target.word,
            xPx = clampedX,
            yPx = clampedY,
        )

        val updatedStreak = StreakTracker.recordBubblePop(
            state = state.streakState,
            todayEpochDay = DailyAffirmations.localEpochDay(),
        )
        viewModelScope.launch { settingsRepository.saveStreak(updatedStreak) }

        _uiState.update { current ->
            current.copy(
                bubbles = current.bubbles.filterNot { it.id == bubbleId },
                popEffects = (current.popEffects + newPop).takeLast(14),
                revealedWords = (current.revealedWords + newReveal).takeLast(10),
                streakState = updatedStreak,
                focusedBubbleId = if (current.focusedBubbleId == bubbleId) null else current.focusedBubbleId,
            )
        }
    }

    fun advanceFrame(rawDtSeconds: Float) {
        val state = _uiState.value
        if (canvasWidthPx <= 0f || canvasHeightPx <= 0f) return
        if (state.isAppInBackground) return
        if (!state.isWelcomeScreen && state.isUserPaused) return

        val dt = rawDtSeconds.coerceIn(0f, 0.05f)
        val reducedMotion = state.effectiveReducedMotion
        val speedMult = state.settings.bubbleSpeed.multiplier *
            (if (reducedMotion) 0.55f else 1f) *
            (if (state.isWelcomeScreen) 0.72f else 1f)
        val driftScale = if (reducedMotion) 0.18f else 1f

        val updatedStardust = if (reducedMotion) {
            mutableListOf()
        } else {
            state.stardustParticles.mapNotNull { mote ->
                val nextElapsed = mote.elapsedSeconds + dt
                if (nextElapsed >= mote.lifetimeSeconds) {
                    null
                } else {
                    mote.copy(
                        xPx = mote.xPx + mote.vxPxPerSec * dt,
                        yPx = mote.yPx + mote.vyPxPerSec * dt,
                        elapsedSeconds = nextElapsed,
                    )
                }
            }.toMutableList()
        }

        val emitIntervalSec = (0.22f / state.settings.bubbleSpeed.multiplier).coerceIn(0.14f, 0.34f)
        val maxStardustCount = 130

        val updatedBubbles = state.bubbles.mapNotNull { b ->
            val newAge = b.ageSeconds + dt
            val newY = b.yPx - b.speedPxPerSec * speedMult * dt
            val sway = sin(b.driftPhase + newAge * b.driftFreqRad) * b.driftAmpPx * driftScale
            val margin = b.radiusPx + 12f * densityPx
            val newX = (b.baseXPx + sway).coerceIn(
                margin.coerceAtMost(canvasWidthPx * 0.5f),
                (canvasWidthPx - margin).coerceAtLeast(canvasWidthPx * 0.5f),
            )
            val newHue = (b.huePhase + dt * (if (reducedMotion) 0.02f else 0.07f)) % 1f
            val fadeAlpha = (newAge / 0.8f).coerceIn(0f, 1f)

            var nextDustAccum = b.stardustAccumSec + dt
            if (!reducedMotion &&
                nextDustAccum >= emitIntervalSec &&
                updatedStardust.size < maxStardustCount &&
                newY in -b.radiusPx..(canvasHeightPx + b.radiusPx)
            ) {
                nextDustAccum = 0f
                val spreadX = (Random.nextFloat() * 2f - 1f) * b.radiusPx * 0.52f
                val wakeY = b.yPx + b.radiusPx * (0.55f + Random.nextFloat() * 0.38f)
                updatedStardust.add(
                    StardustParticle(
                        id = nextEntityId++,
                        xPx = newX + spreadX,
                        yPx = wakeY,
                        vxPxPerSec = (Random.nextFloat() * 2f - 1f) * 7f * densityPx,
                        vyPxPerSec = (4f + Random.nextFloat() * 10f) * densityPx,
                        radiusPx = (1.3f + Random.nextFloat() * 1.9f) * densityPx,
                        huePhase = (newHue + Random.nextFloat() * 0.24f) % 1f,
                        twinklePhase = Random.nextFloat() * (2f * PI.toFloat()),
                        lifetimeSeconds = 1.25f + Random.nextFloat() * 0.9f,
                    )
                )
            }

            if (newY < -b.radiusPx * 1.4f) {
                null
            } else {
                b.copy(
                    xPx = newX,
                    yPx = newY,
                    huePhase = newHue,
                    ageSeconds = newAge,
                    spawnFadeAlpha = fadeAlpha,
                    stardustAccumSec = nextDustAccum,
                )
            }
        }.toMutableList()

        val targetCount = if (state.isWelcomeScreen) 5 else desiredBubbleCount()
        spawnAccumulatorSec += dt
        val spawnInterval = (1.15f / state.settings.bubbleSpeed.multiplier).coerceIn(0.65f, 1.8f)

        if (updatedBubbles.size < targetCount && spawnAccumulatorSec >= spawnInterval) {
            spawnAccumulatorSec = 0f
            updatedBubbles.add(createBottomBubble(updatedBubbles))
        }

        val updatedPops = state.popEffects.mapNotNull { pop ->
            val nextElapsed = pop.elapsedSeconds + dt
            if (nextElapsed >= pop.durationSeconds) null else pop.copy(elapsedSeconds = nextElapsed)
        }

        val updatedWords = state.revealedWords.mapNotNull { word ->
            val nextElapsed = word.elapsedSeconds + dt
            if (nextElapsed >= word.totalDurationSeconds) null else word.copy(elapsedSeconds = nextElapsed)
        }

        _uiState.update { current ->
            current.copy(
                bubbles = updatedBubbles,
                stardustParticles = updatedStardust,
                popEffects = updatedPops,
                revealedWords = updatedWords,
            )
        }
    }

    private fun desiredBubbleCount(): Int {
        if (canvasWidthPx <= 0f || canvasHeightPx <= 0f) return 7
        val areaDpSq = (canvasWidthPx / densityPx) * (canvasHeightPx / densityPx)
        return (areaDpSq / 44000f).toInt().coerceIn(7, 15)
    }

    private fun seedInitialBubbles() {
        if (canvasWidthPx <= 0f || canvasHeightPx <= 0f) return
        val count = desiredBubbleCount()
        val list = mutableListOf<PeaceBubble>()
        repeat(count) { idx ->
            val yFraction = 0.16f + (idx.toFloat() / count) * 0.78f
            val yPx = canvasHeightPx * yFraction
            list.add(createBubbleAt(yPx = yPx, existing = list))
        }
        _uiState.update { it.copy(bubbles = list) }
    }

    private fun createBottomBubble(existing: List<PeaceBubble>): PeaceBubble {
        val radiusMax = 62f * densityPx
        val spawnY = canvasHeightPx + radiusMax * (0.9f + Random.nextFloat() * 0.5f)
        return createBubbleAt(yPx = spawnY, existing = existing)
    }

    private fun createBubbleAt(yPx: Float, existing: List<PeaceBubble>): PeaceBubble {
        val widthDp = canvasWidthPx / densityPx
        val sizeScale = if (widthDp >= 600f) 1.15f else 1.0f
        val radiusDp = (36f + Random.nextFloat() * 26f) * sizeScale
        val radiusPx = radiusDp * densityPx
        val margin = radiusPx + 18f * densityPx
        val minX = margin.coerceAtMost(canvasWidthPx * 0.5f)
        val maxX = (canvasWidthPx - margin).coerceAtLeast(canvasWidthPx * 0.5f)

        // Pick an x coordinate that avoids heavy overlap with nearby bubbles
        var chosenX = if (maxX > minX) minX + Random.nextFloat() * (maxX - minX) else canvasWidthPx * 0.5f
        repeat(5) {
            val candidate = if (maxX > minX) minX + Random.nextFloat() * (maxX - minX) else canvasWidthPx * 0.5f
            val tooClose = existing.any { other ->
                val dx = other.baseXPx - candidate
                val dy = other.yPx - yPx
                (dx * dx + dy * dy) < (other.radiusPx + radiusPx) * (other.radiusPx + radiusPx) * 0.9f
            }
            if (!tooClose) {
                chosenX = candidate
                return@repeat
            }
        }

        val speedPxPerSec = (28f + Random.nextFloat() * 24f) * densityPx
        val driftAmpPx = (14f + Random.nextFloat() * 20f) * densityPx
        val driftFreqRad = 0.45f + Random.nextFloat() * 0.55f

        return PeaceBubble(
            id = nextEntityId++,
            word = nextWord(),
            xPx = chosenX,
            yPx = yPx,
            baseXPx = chosenX,
            radiusPx = radiusPx,
            speedPxPerSec = speedPxPerSec,
            driftAmpPx = driftAmpPx,
            driftFreqRad = driftFreqRad,
            driftPhase = Random.nextFloat() * (2f * PI.toFloat()),
            huePhase = Random.nextFloat(),
            wobblePhase = Random.nextFloat() * (2f * PI.toFloat()),
        )
    }

    private fun nextWord(): String {
        if (wordDeck.isEmpty()) {
            PeaceWords.all.shuffled().forEach { wordDeck.addLast(it) }
        }
        return wordDeck.removeFirst()
    }

    private fun syncAudioEngine() {
        val state = _uiState.value
        audioEngine.updateState(
            ambientEnabled = state.settings.ambientSoundEnabled,
            ambientVolume = state.settings.ambientVolume,
            ambientSoundscape = state.settings.ambientSoundscape,
            bubbleTonesEnabled = state.settings.bubbleTonesEnabled,
            bubbleToneVolume = state.settings.bubbleToneVolume,
            isPaused = state.isUserPaused,
            isBackgrounded = state.isAppInBackground,
        )
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }
}
