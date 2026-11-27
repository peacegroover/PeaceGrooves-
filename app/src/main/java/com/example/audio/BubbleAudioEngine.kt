package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.AmbientSoundscape
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

class BubbleAudioEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var ambientEnabled: Boolean = false

    @Volatile
    private var ambientVolume: Float = 0.50f

    @Volatile
    private var ambientSoundscape: AmbientSoundscape = AmbientSoundscape.SPA_HARMONY

    @Volatile
    private var bubbleTonesEnabled: Boolean = false

    @Volatile
    private var bubbleToneVolume: Float = 0.70f

    @Volatile
    private var isPaused: Boolean = false

    @Volatile
    private var isBackgrounded: Boolean = false

    private var ambientJob: Job? = null
    private val activePopTracks = AtomicInteger(0)

    // Pentatonic frequencies in Hz (C4..G5) for warm, harmonious bubble pops & spa chimes
    private val pentatonicScale = doubleArrayOf(
        261.63, // C4
        293.66, // D4
        329.63, // E4
        392.00, // G4
        440.00, // A4
        523.25, // C5
        587.33, // D5
        659.25, // E5
        783.99, // G5
    )

    // Continuous phase accumulators for seamless, click-free Spa Harmony pad
    private val padBaseFreqs = doubleArrayOf(
        130.81, // C3
        196.00, // G3
        261.63, // C4
        293.66, // D4
        329.63, // E4
        493.88, // B4
    )
    private val padWeights = doubleArrayOf(0.26, 0.22, 0.18, 0.14, 0.16, 0.08)
    private val padLfoRatesHz = doubleArrayOf(0.055, 0.041, 0.067, 0.031, 0.048, 0.027)

    private val leftPhases = DoubleArray(padBaseFreqs.size)
    private val rightPhases = DoubleArray(padBaseFreqs.size)
    private val lfoPhases = DoubleArray(padBaseFreqs.size) { it * 1.1 }

    // Singing bowl chime state for Spa Harmony
    private var spaChimeFreq = 523.25
    private var spaChimePhase = 0.0
    private var spaChimeTimeSec = 10.0
    private var spaChimeNextIntervalSec = 4.2
    private var spaChimePanL = 0.65
    private var spaChimePanR = 0.35

    // Ocean wave & rain filter state
    private var oceanWavePhase1 = 0.0
    private var oceanWavePhase2 = 1.4
    private var rainDriftPhase = 0.0
    private var pinkB0L = 0.0
    private var pinkB1L = 0.0
    private var pinkB2L = 0.0
    private var pinkB0R = 0.0
    private var pinkB1R = 0.0
    private var pinkB2R = 0.0
    private var lpLeft1 = 0.0
    private var lpRight1 = 0.0
    private var lpLeft2 = 0.0
    private var lpRight2 = 0.0

    // Rain droplet accent state
    private var rainDropPhase = 0.0
    private var rainDropFreq = 880.0
    private var rainDropTimeSec = 5.0
    private var rainDropNextSec = 0.65
    private var rainDropPanL = 0.5
    private var rainDropPanR = 0.5

    private var currentAmbientGain = 0.0
    private var activeSoundscape = AmbientSoundscape.SPA_HARMONY
    private var soundscapeCrossfadeGain = 1.0

    fun updateState(
        ambientEnabled: Boolean,
        ambientVolume: Float,
        ambientSoundscape: AmbientSoundscape,
        bubbleTonesEnabled: Boolean,
        bubbleToneVolume: Float,
        isPaused: Boolean,
        isBackgrounded: Boolean,
    ) {
        this.ambientEnabled = ambientEnabled
        this.ambientVolume = ambientVolume.coerceIn(0f, 1f)
        this.ambientSoundscape = ambientSoundscape
        this.bubbleTonesEnabled = bubbleTonesEnabled
        this.bubbleToneVolume = bubbleToneVolume.coerceIn(0f, 1f)
        this.isPaused = isPaused
        this.isBackgrounded = isBackgrounded

        val shouldPlayAmbient = ambientEnabled && !isPaused && !isBackgrounded && this.ambientVolume > 0.005f
        if (shouldPlayAmbient) {
            ensureAmbientLoopRunning()
        }
    }

    private fun ensureAmbientLoopRunning() {
        synchronized(this) {
            if (ambientJob?.isActive == true) return
            ambientJob = scope.launch {
                runAmbientStream()
            }
        }
    }

    private suspend fun runAmbientStream() {
        val sampleRate = 44100
        val channelConfig = AudioFormat.CHANNEL_OUT_STEREO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBufBytes = AudioTrack.getMinBufferSize(sampleRate, channelConfig, encoding)
            .coerceAtLeast(4096)
        val chunkFrames = 2048
        val bufferBytes = maxOf(minBufBytes, chunkFrames * 2 * 2 * 2)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(encoding)
                        .setSampleRate(sampleRate)
                        .setChannelMask(channelConfig)
                        .build()
                )
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        val pcmChunk = ShortArray(chunkFrames * 2)
        val twoPi = 2.0 * PI
        val invSampleRate = 1.0 / sampleRate
        val fadeInStep = 1.0 / (sampleRate * 2.2)     // Gentle ~2.2s fade-in
        val fadeOutStep = 1.0 / (sampleRate * 0.65)   // Smooth ~0.65s fade-out
        val switchStep = 1.0 / (sampleRate * 0.35)    // Smooth ~0.35s crossfade dip on soundscape switch
        var silentSamples = 0
        val noiseRng = Random(4242)

        try {
            track.play()
            while (scope.isActive) {
                val targetActive = ambientEnabled && !isPaused && !isBackgrounded
                val targetGain = if (targetActive) ambientVolume * 0.30 else 0.0
                val desiredSoundscape = ambientSoundscape

                for (i in 0 until chunkFrames) {
                    // Smooth slew of master ambient gain
                    if (currentAmbientGain < targetGain) {
                        currentAmbientGain = (currentAmbientGain + fadeInStep).coerceAtMost(targetGain)
                    } else if (currentAmbientGain > targetGain) {
                        currentAmbientGain = (currentAmbientGain - fadeOutStep).coerceAtLeast(targetGain)
                    }

                    // Smooth fade dip when switching between soundscapes
                    if (activeSoundscape != desiredSoundscape) {
                        soundscapeCrossfadeGain = (soundscapeCrossfadeGain - switchStep).coerceAtLeast(0.0)
                        if (soundscapeCrossfadeGain <= 0.0001) {
                            activeSoundscape = desiredSoundscape
                        }
                    } else if (soundscapeCrossfadeGain < 1.0) {
                        soundscapeCrossfadeGain = (soundscapeCrossfadeGain + switchStep).coerceAtMost(1.0)
                    }

                    val totalGain = currentAmbientGain * soundscapeCrossfadeGain

                    // Generate dual-channel pink noise for natural organic textures
                    val wL = noiseRng.nextDouble() * 2.0 - 1.0
                    val wR = noiseRng.nextDouble() * 2.0 - 1.0
                    pinkB0L = 0.99765 * pinkB0L + wL * 0.0990460
                    pinkB1L = 0.96300 * pinkB1L + wL * 0.2965164
                    pinkB2L = 0.57000 * pinkB2L + wL * 1.0526913
                    val pinkL = (pinkB0L + pinkB1L + pinkB2L + wL * 0.1848) * 0.055

                    pinkB0R = 0.99765 * pinkB0R + wR * 0.0990460
                    pinkB1R = 0.96300 * pinkB1R + wR * 0.2965164
                    pinkB2R = 0.57000 * pinkB2R + wR * 1.0526913
                    val pinkR = (pinkB0R + pinkB1R + pinkB2R + wR * 0.1848) * 0.055

                    var outL = 0.0
                    var outR = 0.0

                    when (activeSoundscape) {
                        AmbientSoundscape.SPA_HARMONY -> {
                            var sumL = 0.0
                            var sumR = 0.0
                            for (v in padBaseFreqs.indices) {
                                val lfo = 0.55 + 0.45 * sin(lfoPhases[v])
                                lfoPhases[v] += twoPi * padLfoRatesHz[v] * invSampleRate
                                if (lfoPhases[v] >= twoPi) lfoPhases[v] -= twoPi

                                val freqL = padBaseFreqs[v] + if (v % 2 == 0) 0.11 else -0.09
                                val freqR = padBaseFreqs[v] - if (v % 2 == 0) 0.11 else -0.09

                                leftPhases[v] += twoPi * freqL * invSampleRate
                                rightPhases[v] += twoPi * freqR * invSampleRate
                                if (leftPhases[v] >= twoPi) leftPhases[v] -= twoPi
                                if (rightPhases[v] >= twoPi) rightPhases[v] -= twoPi

                                val toneL = sin(leftPhases[v]) + (if (v < 2) 0.08 * sin(leftPhases[v] * 2.0) else 0.0)
                                val toneR = sin(rightPhases[v]) + (if (v < 2) 0.08 * sin(rightPhases[v] * 2.0) else 0.0)
                                val w = padWeights[v] * lfo
                                sumL += toneL * w
                                sumR += toneR * w
                            }

                            // Soft singing-bowl spa chime blooming periodically
                            spaChimeTimeSec += invSampleRate
                            if (spaChimeTimeSec >= spaChimeNextIntervalSec) {
                                spaChimeTimeSec = 0.0
                                spaChimeNextIntervalSec = 4.6 + noiseRng.nextDouble() * 3.4
                                val idx = noiseRng.nextInt(4, pentatonicScale.size)
                                spaChimeFreq = pentatonicScale[idx]
                                val pan = 0.25 + noiseRng.nextDouble() * 0.5
                                spaChimePanL = 1.0 - pan * 0.5
                                spaChimePanR = 0.5 + pan * 0.5
                            }
                            val chimeEnv = if (spaChimeTimeSec < 3.6) {
                                val attack = (spaChimeTimeSec / 0.08).coerceIn(0.0, 1.0)
                                attack * exp(-spaChimeTimeSec * 1.15) * 0.16
                            } else {
                                0.0
                            }
                            spaChimePhase += twoPi * spaChimeFreq * invSampleRate
                            if (spaChimePhase >= twoPi) spaChimePhase -= twoPi
                            val chimeSig = (sin(spaChimePhase) + 0.18 * sin(spaChimePhase * 2.0)) * chimeEnv

                            lpLeft1 += 0.015 * (pinkL - lpLeft1)
                            lpRight1 += 0.015 * (pinkR - lpRight1)

                            outL = sumL + chimeSig * spaChimePanL + lpLeft1 * 0.25
                            outR = sumR + chimeSig * spaChimePanR + lpRight1 * 0.25
                        }

                        AmbientSoundscape.GENTLE_OCEAN -> {
                            oceanWavePhase1 += twoPi * 0.088 * invSampleRate // ~11.3s primary wave
                            oceanWavePhase2 += twoPi * 0.052 * invSampleRate // ~19.2s deeper swell
                            if (oceanWavePhase1 >= twoPi) oceanWavePhase1 -= twoPi
                            if (oceanWavePhase2 >= twoPi) oceanWavePhase2 -= twoPi

                            val crestL = 0.5 + 0.5 * sin(oceanWavePhase1)
                            val crestR = 0.5 + 0.5 * sin(oceanWavePhase1 - 0.35)
                            val deepSwell = 0.5 + 0.5 * sin(oceanWavePhase2)

                            val cutoffL = 0.025 + 0.105 * (crestL * crestL)
                            val cutoffR = 0.025 + 0.105 * (crestR * crestR)

                            lpLeft1 += cutoffL * (pinkL - lpLeft1)
                            lpLeft2 += (cutoffL * 0.85) * (lpLeft1 - lpLeft2)
                            lpRight1 += cutoffR * (pinkR - lpRight1)
                            lpRight2 += (cutoffR * 0.85) * (lpRight1 - lpRight2)

                            val waveAmpL = 0.48 + 0.85 * (crestL * 0.72 + deepSwell * 0.28)
                            val waveAmpR = 0.48 + 0.85 * (crestR * 0.72 + deepSwell * 0.28)

                            outL = lpLeft2 * waveAmpL * 1.45
                            outR = lpRight2 * waveAmpR * 1.45
                        }

                        AmbientSoundscape.SOFT_RAIN -> {
                            rainDriftPhase += twoPi * 0.042 * invSampleRate
                            if (rainDriftPhase >= twoPi) rainDriftPhase -= twoPi
                            val rainSwell = 0.86 + 0.14 * sin(rainDriftPhase)

                            // Two-stage gentle warm rain filter (smooth, cozy, non-hissy)
                            lpLeft1 += 0.14 * (pinkL - lpLeft1)
                            lpLeft2 += 0.11 * (lpLeft1 - lpLeft2)
                            lpRight1 += 0.14 * (pinkR - lpRight1)
                            lpRight2 += 0.11 * (lpRight1 - lpRight2)

                            // Delicate water-drop accents
                            rainDropTimeSec += invSampleRate
                            if (rainDropTimeSec >= rainDropNextSec) {
                                rainDropTimeSec = 0.0
                                rainDropNextSec = 0.38 + noiseRng.nextDouble() * 0.95
                                rainDropFreq = 680.0 + noiseRng.nextDouble() * 580.0
                                val pan = noiseRng.nextDouble()
                                rainDropPanL = 1.0 - pan * 0.6
                                rainDropPanR = 0.4 + pan * 0.6
                            }
                            val dropEnv = if (rainDropTimeSec < 0.14) {
                                val att = (rainDropTimeSec / 0.008).coerceIn(0.0, 1.0)
                                att * exp(-rainDropTimeSec * 28.0) * 0.045
                            } else {
                                0.0
                            }
                            rainDropPhase += twoPi * rainDropFreq * (1.0 + 0.08 * rainDropTimeSec) * invSampleRate
                            if (rainDropPhase >= twoPi) rainDropPhase -= twoPi
                            val dropSig = sin(rainDropPhase) * dropEnv

                            outL = lpLeft2 * rainSwell * 1.35 + dropSig * rainDropPanL
                            outR = lpRight2 * rainSwell * 1.35 + dropSig * rainDropPanR
                        }
                    }

                    val sampleL = tanh(outL * totalGain)
                    val sampleR = tanh(outR * totalGain)

                    pcmChunk[i * 2] = (sampleL * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
                    pcmChunk[i * 2 + 1] = (sampleR * 32767.0).toInt().coerceIn(-32768, 32767).toShort()

                    if (currentAmbientGain <= 0.0001 && targetGain == 0.0) {
                        silentSamples++
                    } else {
                        silentSamples = 0
                    }
                }

                track.write(pcmChunk, 0, pcmChunk.size)

                // Once faded out completely and disabled/paused/backgrounded, stop gracefully
                if (silentSamples > sampleRate / 4 && (!ambientEnabled || isPaused || isBackgrounded)) {
                    break
                }
            }
        } catch (_: Throwable) {
            // AudioTrack may throw on lifecycle disposal; exit cleanly
        } finally {
            runCatching {
                track.pause()
                track.flush()
                track.release()
            }
            synchronized(this) {
                ambientJob = null
            }
        }
    }

    /**
     * Plays a soft, melodic bubble tone scaled subtly by bubble size (larger = warmer/lower).
     */
    fun playBubblePop(sizeRatio: Float = 0.5f) {
        if (!bubbleTonesEnabled || isPaused || isBackgrounded || bubbleToneVolume <= 0.005f) return
        if (activePopTracks.get() >= 6) return

        scope.launch(Dispatchers.IO) {
            if (activePopTracks.incrementAndGet() > 6) {
                activePopTracks.decrementAndGet()
                return@launch
            }

            val sampleRate = 44100
            val durationSec = 0.62
            val totalSamples = (sampleRate * durationSec).toInt()
            val pcm = ShortArray(totalSamples)

            // Larger bubbles bias toward lower pentatonic notes; smaller toward airy upper notes
            val clampedSize = sizeRatio.coerceIn(0f, 1f)
            val baseIndex = ((1f - clampedSize) * (pentatonicScale.size - 3)).toInt()
            val noteIndex = (baseIndex + Random.nextInt(0, 3)).coerceIn(0, pentatonicScale.lastIndex)
            val baseFreq = pentatonicScale[noteIndex] * Random.nextDouble(0.992, 1.008)

            val masterVol = bubbleToneVolume * 0.24
            val twoPi = 2.0 * PI
            var phase = 0.0
            val attackSamples = (sampleRate * 0.018).toInt()
            val tailFadeSamples = (sampleRate * 0.06).toInt()

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                // Gentle water-droplet upward pitch bloom in first ~35ms
                val instantFreq = baseFreq * (1.0 + 0.042 * (1.0 - exp(-t / 0.032)))
                phase += twoPi * instantFreq / sampleRate

                val attackEnv = if (i < attackSamples) {
                    0.5 * (1.0 - cos(PI * i / attackSamples))
                } else {
                    1.0
                }
                val decayEnv = exp(-t * 5.2)
                val tailEnv = if (i > totalSamples - tailFadeSamples) {
                    val rem = (totalSamples - i).toDouble() / tailFadeSamples
                    0.5 * (1.0 - cos(PI * rem))
                } else {
                    1.0
                }

                // Soft fundamental + warm 2nd harmonic + fleeting 3rd shimmer
                val osc = sin(phase) +
                    0.18 * exp(-t * 8.0) * sin(phase * 2.0) +
                    0.04 * exp(-t * 14.0) * sin(phase * 3.0)

                val sample = tanh(osc * attackEnv * decayEnv * tailEnv * masterVol)
                pcm[i] = (sample * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
            }

            var track: AudioTrack? = null
            try {
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                delay((durationSec * 1000).toLong() + 40L)
            } catch (_: Throwable) {
                // Ignore transient audio playback failure
            } finally {
                runCatching {
                    track?.pause()
                    track?.flush()
                    track?.release()
                }
                activePopTracks.decrementAndGet()
            }
        }
    }

    fun release() {
        ambientEnabled = false
        isBackgrounded = true
        ambientJob?.cancel()
        scope.cancel()
    }
}
