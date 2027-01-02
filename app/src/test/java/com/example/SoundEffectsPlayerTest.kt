package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.audio.SoundEffectsPlayer
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SoundEffectsPlayerTest {

    @Test
    fun buttonClickDebouncesRapidAndDuplicateTapsToPreventOverlap() {
        var fakeTimeMs = 1_000L
        var playCount = 0
        val player = SoundEffectsPlayer(
            context = ApplicationProvider.getApplicationContext(),
            timeMsProvider = { fakeTimeMs },
            clickPlaybackOverride = { playCount += 1 }
        )

        // First tap plays exactly once
        player.playButtonClick()
        assertEquals(1, playCount)

        // Immediate duplicate call (e.g., UI + ViewModel firing together) is ignored
        player.playButtonClick()
        assertEquals(1, playCount)

        // Rapid taps inside debounce window are ignored (no stacking / loudness increase)
        fakeTimeMs += 30L
        player.playButtonClick()
        fakeTimeMs += 30L
        player.playButtonClick()
        assertEquals(1, playCount)

        // After debounce window elapses, next deliberate tap plays once cleanly
        fakeTimeMs += SoundEffectsPlayer.BUTTON_CLICK_DEBOUNCE_MS
        player.playButtonClick()
        assertEquals(2, playCount)
    }

    @Test
    fun buttonClickRespectsSoundEnabledToggle() {
        var fakeTimeMs = 5_000L
        var playCount = 0
        val player = SoundEffectsPlayer(
            context = ApplicationProvider.getApplicationContext(),
            timeMsProvider = { fakeTimeMs },
            clickPlaybackOverride = { playCount += 1 }
        )

        player.soundEnabled = false
        player.playButtonClick()
        assertEquals(0, playCount)

        fakeTimeMs += SoundEffectsPlayer.BUTTON_CLICK_DEBOUNCE_MS + 10L
        player.soundEnabled = true
        player.playButtonClick()
        assertEquals(1, playCount)
    }
}
