package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

enum class SoundEffect {
    BOOT,
    POWER_OFF,
    TICK,
    ROTATE,
    DROP,
    SOFT_DROP,
    LINE_CLEAR,
    TETRIS_CLEAR,
    SHOOT,
    EXPLOSION,
    POINT,
    HIT,
    PAUSE,
    GAME_OVER,
    START,
}

private data class ToneStep(val freqHz: Double, val durationMs: Int, val volume: Double = 0.24)

class RetroSoundEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    @Volatile var enabled: Boolean = true
    private var activeJob: Job? = null

    fun play(effect: SoundEffect) {
        if (!enabled) return
        val steps = when (effect) {
            SoundEffect.BOOT -> listOf(
                ToneStep(523.25, 70, 0.20),
                ToneStep(659.25, 70, 0.22),
                ToneStep(783.99, 70, 0.24),
                ToneStep(1046.50, 160, 0.26),
            )
            SoundEffect.POWER_OFF -> listOf(
                ToneStep(587.33, 60, 0.18),
                ToneStep(440.0, 60, 0.14),
                ToneStep(293.66, 110, 0.10),
            )
            SoundEffect.START -> listOf(
                ToneStep(440.0, 55, 0.22),
                ToneStep(554.37, 55, 0.22),
                ToneStep(659.25, 55, 0.24),
                ToneStep(880.0, 120, 0.26),
            )
            SoundEffect.TICK -> listOf(
                ToneStep(980.0, 22, 0.13),
            )
            SoundEffect.ROTATE -> listOf(
                ToneStep(700.0, 26, 0.16),
                ToneStep(1050.0, 26, 0.16),
            )
            SoundEffect.SOFT_DROP -> listOf(
                ToneStep(320.0, 18, 0.10),
            )
            SoundEffect.DROP -> listOf(
                ToneStep(220.0, 38, 0.22),
                ToneStep(140.0, 45, 0.24),
            )
            SoundEffect.LINE_CLEAR -> listOf(
                ToneStep(523.25, 50, 0.22),
                ToneStep(659.25, 50, 0.22),
                ToneStep(783.99, 75, 0.25),
            )
            SoundEffect.TETRIS_CLEAR -> listOf(
                ToneStep(523.25, 55, 0.24),
                ToneStep(659.25, 55, 0.24),
                ToneStep(783.99, 55, 0.26),
                ToneStep(1046.50, 75, 0.28),
                ToneStep(783.99, 50, 0.24),
                ToneStep(1046.50, 150, 0.30),
            )
            SoundEffect.SHOOT -> listOf(
                ToneStep(1200.0, 20, 0.14),
                ToneStep(680.0, 25, 0.12),
            )
            SoundEffect.EXPLOSION -> listOf(
                ToneStep(190.0, 35, 0.24),
                ToneStep(130.0, 45, 0.22),
                ToneStep(95.0, 60, 0.18),
            )
            SoundEffect.POINT -> listOf(
                ToneStep(880.0, 35, 0.18),
                ToneStep(1174.66, 55, 0.20),
            )
            SoundEffect.HIT -> listOf(
                ToneStep(340.0, 28, 0.18),
                ToneStep(510.0, 28, 0.16),
            )
            SoundEffect.PAUSE -> listOf(
                ToneStep(659.25, 55, 0.18),
                ToneStep(493.88, 70, 0.16),
            )
            SoundEffect.GAME_OVER -> listOf(
                ToneStep(659.25, 110, 0.24),
                ToneStep(587.33, 110, 0.22),
                ToneStep(523.25, 110, 0.22),
                ToneStep(440.0, 150, 0.24),
                ToneStep(349.23, 240, 0.26),
            )
        }

        // Prevent overlapping ticks from spamming AudioTrack buffers
        val isShortTick = effect == SoundEffect.TICK || effect == SoundEffect.SOFT_DROP
        if (isShortTick && activeJob?.isActive == true) {
            return
        }
        activeJob?.cancel()
        activeJob = scope.launch {
            playSequence(steps, isNoise = effect == SoundEffect.EXPLOSION)
        }
    }

    private fun playSequence(steps: List<ToneStep>, isNoise: Boolean) {
        val totalSamples = steps.sumOf { (sampleRate * it.durationMs) / 1000 }
        if (totalSamples <= 0) return

        val pcm = ShortArray(totalSamples)
        var offset = 0
        var noiseSeed = 1337
        for (step in steps) {
            val count = (sampleRate * step.durationMs) / 1000
            val phaseIncrement = step.freqHz / sampleRate
            var phase = 0.0
            for (i in 0 until count) {
                val env = when {
                    i < 48 -> i / 48.0
                    i > count - 96 -> ((count - i).coerceAtLeast(0)) / 96.0
                    else -> 1.0
                }
                val raw = if (isNoise) {
                    noiseSeed = (noiseSeed * 1664525 + 1013904223)
                    val rnd = ((noiseSeed ushr 16) and 0xFF) / 127.5 - 1.0
                    val sq = if (sin(2.0 * PI * phase) >= 0.0) 1.0 else -1.0
                    0.55 * rnd + 0.45 * sq
                } else {
                    // Authentic piezo square wave with subtle harmonic softening
                    if (sin(2.0 * PI * phase) >= 0.0) 0.85 else -0.85
                }
                val sample = (raw * step.volume * env * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                if (offset + i < totalSamples) {
                    pcm[offset + i] = sample.toShort()
                }
                phase += phaseIncrement
                if (phase >= 1.0) phase -= 1.0
            }
            offset += count
        }

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(pcm.size * 2)

        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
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
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            val totalMs = steps.sumOf { it.durationMs }.toLong()
            Thread.sleep(totalMs + 25L)
        } catch (_: Throwable) {
            // Silently ignore on headless environments without audio sinks
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    fun release() {
        activeJob?.cancel()
        scope.cancel()
    }
}
