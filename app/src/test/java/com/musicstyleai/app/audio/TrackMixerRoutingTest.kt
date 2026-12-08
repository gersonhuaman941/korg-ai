package com.musicstyleai.app.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackMixerRoutingTest {
    @Test fun soloMutesOtherTracksAndMuteOverridesSolo() {
        val settings = mapOf(
            0 to TrackMixerSettings(volume = 0.7f),
            1 to TrackMixerSettings(volume = 0.5f, solo = true),
            2 to TrackMixerSettings(volume = 1f, muted = true, solo = true)
        )
        assertEquals(0f, TrackMixerRouting.effectiveVolume(0, settings), 0.0001f)
        assertEquals(0.5f, TrackMixerRouting.effectiveVolume(1, settings), 0.0001f)
        assertEquals(0f, TrackMixerRouting.effectiveVolume(2, settings), 0.0001f)
    }

    @Test fun withoutSoloUsesTrackVolume() {
        val settings = mapOf(0 to TrackMixerSettings(volume = 0.33f))
        assertEquals(0.33f, TrackMixerRouting.effectiveVolume(0, settings), 0.0001f)
    }
}
