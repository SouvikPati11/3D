package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight, 100% offline synthesized ambient board-game music loop.
 * Produces soft pentatonic harp/marimba chimes with zero bundled audio files or network calls.
 */
class BackgroundMusicPlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var musicEnabled: Boolean = false
        set(value) {
            field = value
            syncPlaybackState()
        }

    @Volatile
    private var appInForeground: Boolean = false

    private var loopJob: Job? = null
    private var activeTrack: AudioTrack? = null

    private val cachedLoopPcm: ShortArray by lazy { buildAmbientLoopPcm() }

    fun onForeground() {
        appInForeground = true
        syncPlaybackState()
    }

    fun onBackground() {
        appInForeground = false
        stopTrack()
    }

    fun release() {
        appInForeground = false
        stopTrack()
    }

    private fun syncPlaybackState() {
        if (musicEnabled && appInForeground) {
            startTrackIfNeeded()
        } else {
            stopTrack()
        }
    }

    @Synchronized
    private fun startTrackIfNeeded() {
        if (loopJob?.isActive == true) return
        loopJob = scope.launch {
            try {
                val sampleRate = 22050
                val pcm = cachedLoopPcm
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBuf <= 0) return@launch

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf * 2, sampleRate))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                activeTrack = track
                track.play()

                val chunkSize = 2048
                var offset = 0
                while (isActive && musicEnabled && appInForeground) {
                    val count = minOf(chunkSize, pcm.size - offset)
                    val written = track.write(pcm, offset, count)
                    if (written < 0) break
                    offset += count
                    if (offset >= pcm.size) {
                        offset = 0
                    }
                    delay(40L)
                }
            } catch (_: Throwable) {
                // Safe fallback on headless/Robolectric test environments
            } finally {
                cleanupTrack()
            }
        }
    }

    @Synchronized
    private fun stopTrack() {
        loopJob?.cancel()
        loopJob = null
        cleanupTrack()
    }

    @Synchronized
    private fun cleanupTrack() {
        val track = activeTrack ?: return
        activeTrack = null
        try {
            track.pause()
            track.flush()
            track.stop()
        } catch (_: Throwable) {
        }
        try {
            track.release()
        } catch (_: Throwable) {
        }
    }

    private fun buildAmbientLoopPcm(): ShortArray {
        val sampleRate = 22050
        // Gentle C-major pentatonic arpeggio notes over 4.8 seconds (8 beats x 600ms)
        val notesHz = doubleArrayOf(
            261.63, 329.63, 392.00, 523.25,
            293.66, 392.00, 440.00, 587.33
        )
        val noteDurationSamples = (sampleRate * 600) / 1000
        val totalSamples = notesHz.size * noteDurationSamples
        val pcm = ShortArray(totalSamples)

        notesHz.forEachIndexed { idx, freq ->
            val start = idx * noteDurationSamples
            for (i in 0 until noteDurationSamples) {
                val t = i.toDouble() / sampleRate
                val attack = (i / (sampleRate * 0.035)).coerceAtMost(1.0)
                val decay = exp(-3.4 * i / noteDurationSamples)
                val fundamental = sin(2.0 * PI * freq * t)
                val fifthOver = sin(2.0 * PI * (freq * 1.5) * t) * 0.16
                val sample = (fundamental + fifthOver) * attack * decay * 0.075 * Short.MAX_VALUE
                pcm[start + i] = sample.toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
        }
        return pcm
    }
}
