package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEffectsPlayer(private val context: Context) {

    @OptIn(ExperimentalCoroutinesApi::class)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(2))
    private val trackPermits = Semaphore(permits = 3)

    private val cachedVibrator: Vibrator? by lazy {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var vibrationEnabled: Boolean = true

    fun playDiceRoll() {
        if (soundEnabled) {
            scope.launch {
                playBurstTones(
                    listOf(
                        ToneSpec(320.0, 35, 0.25),
                        ToneSpec(460.0, 35, 0.25),
                        ToneSpec(380.0, 35, 0.25),
                        ToneSpec(540.0, 45, 0.30)
                    ),
                    gapMs = 24
                )
            }
        }
        vibrate(durationMs = 28L, amplitude = 90)
    }

    fun playTokenStep() {
        if (soundEnabled) {
            scope.launch {
                playSingleTone(freqHz = 620.0, durationMs = 42, volume = 0.24)
            }
        }
        vibrate(durationMs = 12L, amplitude = 50)
    }

    fun playCapture() {
        if (soundEnabled) {
            scope.launch {
                playBurstTones(
                    listOf(
                        ToneSpec(520.0, 65, 0.42),
                        ToneSpec(340.0, 80, 0.42),
                        ToneSpec(210.0, 120, 0.45)
                    ),
                    gapMs = 12
                )
            }
        }
        vibrate(durationMs = 85L, amplitude = 200)
    }

    fun playHomeReached() {
        if (soundEnabled) {
            scope.launch {
                playBurstTones(
                    listOf(
                        ToneSpec(523.25, 70, 0.35),
                        ToneSpec(659.25, 70, 0.35),
                        ToneSpec(783.99, 130, 0.38)
                    ),
                    gapMs = 15
                )
            }
        }
        vibrate(durationMs = 55L, amplitude = 150)
    }

    fun playBaseDeploy() {
        if (soundEnabled) {
            scope.launch {
                playBurstTones(
                    listOf(
                        ToneSpec(440.0, 50, 0.28),
                        ToneSpec(587.33, 60, 0.30),
                        ToneSpec(783.99, 90, 0.32)
                    ),
                    gapMs = 12
                )
            }
        }
        vibrate(durationMs = 38L, amplitude = 120)
    }

    fun playExtraTurn() {
        if (soundEnabled) {
            scope.launch {
                playBurstTones(
                    listOf(
                        ToneSpec(659.25, 45, 0.24),
                        ToneSpec(880.0, 75, 0.26)
                    ),
                    gapMs = 10
                )
            }
        }
        vibrate(durationMs = 24L, amplitude = 85)
    }

    fun playVictory() {
        if (soundEnabled) {
            scope.launch {
                playBurstTones(
                    listOf(
                        ToneSpec(523.25, 90, 0.40),
                        ToneSpec(659.25, 90, 0.40),
                        ToneSpec(783.99, 90, 0.40),
                        ToneSpec(1046.50, 260, 0.45)
                    ),
                    gapMs = 25
                )
            }
        }
        vibrate(durationMs = 140L, amplitude = 230)
    }

    fun playButtonClick() {
        if (soundEnabled) {
            scope.launch {
                playSingleTone(freqHz = 760.0, durationMs = 24, volume = 0.16)
            }
        }
        vibrate(durationMs = 10L, amplitude = 40)
    }

    fun playLadderClimb() {
        if (soundEnabled) {
            scope.launch {
                playBurstTones(
                    listOf(
                        ToneSpec(440.0, 55, 0.28),
                        ToneSpec(554.37, 55, 0.30),
                        ToneSpec(659.25, 65, 0.32),
                        ToneSpec(880.0, 110, 0.35)
                    ),
                    gapMs = 14
                )
            }
        }
        vibrate(durationMs = 45L, amplitude = 130)
    }

    fun playSnakeSlide() {
        if (soundEnabled) {
            scope.launch {
                playBurstTones(
                    listOf(
                        ToneSpec(660.0, 65, 0.30),
                        ToneSpec(493.88, 70, 0.30),
                        ToneSpec(369.99, 80, 0.28),
                        ToneSpec(246.94, 130, 0.26)
                    ),
                    gapMs = 12
                )
            }
        }
        vibrate(durationMs = 70L, amplitude = 175)
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        if (!vibrationEnabled) return
        try {
            val vibrator = cachedVibrator ?: return
            if (vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255))
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(durationMs)
                }
            }
        } catch (_: Throwable) {
            // Safe fallback on devices/tests without vibrator access
        }
    }

    private data class ToneSpec(val freqHz: Double, val durationMs: Int, val volume: Double)

    private suspend fun playSingleTone(freqHz: Double, durationMs: Int, volume: Double) {
        playBurstTones(listOf(ToneSpec(freqHz, durationMs, volume)), gapMs = 0)
    }

    private suspend fun playBurstTones(tones: List<ToneSpec>, gapMs: Int) {
        if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return
        // Avoid queuing excessive overlapping sound effects during rapid moves
        if (!trackPermits.tryAcquire()) return
        var track: AudioTrack? = null
        try {
            val sampleRate = 22050
            val gapSamples = (sampleRate * gapMs) / 1000
            val totalSamples = tones.sumOf { (sampleRate * it.durationMs) / 1000 } +
                gapSamples * (tones.size - 1).coerceAtLeast(0)
            if (totalSamples <= 0) return

            val pcm = ShortArray(totalSamples)
            var cursor = 0
            tones.forEachIndexed { idx, spec ->
                val count = (sampleRate * spec.durationMs) / 1000
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val env = exp(-4.0 * i / count.coerceAtLeast(1))
                    val wave = sin(2.0 * PI * spec.freqHz * t)
                    pcm[cursor++] = (wave * env * spec.volume * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                if (idx < tones.lastIndex) {
                    cursor += gapSamples
                }
            }

            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) return
            val bufferBytes = maxOf(minBuf, pcm.size * 2)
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
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            val waitMs = (totalSamples * 1000L / sampleRate) + 40L
            delay(waitMs)
        } catch (_: Throwable) {
            // Safe no-op in headless/test environments without audio mixer
        } finally {
            try {
                track?.stop()
            } catch (_: Throwable) {
            }
            try {
                track?.release()
            } catch (_: Throwable) {
            }
            trackPermits.release()
        }
    }
}
