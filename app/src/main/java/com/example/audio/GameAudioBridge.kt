package com.example.audio

import android.content.Context

/**
 * Shared audio controller holder so Ludo, Snakes & Ladders, and Menu screens
 * share one SoundEffectsPlayer and BackgroundMusicPlayer without duplicate AudioTracks.
 */
object GameAudioBridge {
    @Volatile
    private var sfxInstance: SoundEffectsPlayer? = null

    private val musicInstance: BackgroundMusicPlayer by lazy { BackgroundMusicPlayer() }

    fun soundPlayer(context: Context): SoundEffectsPlayer {
        return sfxInstance ?: synchronized(this) {
            sfxInstance ?: SoundEffectsPlayer(context.applicationContext).also {
                sfxInstance = it
            }
        }
    }

    fun musicPlayer(): BackgroundMusicPlayer = musicInstance
}
