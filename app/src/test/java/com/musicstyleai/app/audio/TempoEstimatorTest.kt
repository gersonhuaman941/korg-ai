package com.musicstyleai.app.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TempoEstimatorTest {
    @Test fun detectsSynthetic120BpmPulse() {
        val energy = MutableList(2_000) { 0.02 }
        for (i in energy.indices step 50) energy[i] = 1.0
        val (bpm, confidence) = TempoEstimator.estimate(energy)
        assertNotNull(bpm)
        assertEquals(120, bpm)
        assertTrue(confidence > 0.8)
    }

    @Test fun refusesAudioTooShortForReliableEstimate() {
        val (bpm, confidence) = TempoEstimator.estimate(List(300) { 0.1 })
        assertEquals(null, bpm)
        assertEquals(0.0, confidence, 0.0)
    }
}
