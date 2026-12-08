package com.musicstyleai.app.audio

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class HarmonicAnalyzerTest {
    @Test fun detectsHarmonicContentFromSyntheticMajorChord() {
        val sampleRate = 11_025
        val seconds = 12
        val samples = FloatArray(sampleRate * seconds) { index ->
            val t = index.toDouble() / sampleRate
            (0.32 * sin(2.0 * PI * 261.63 * t) +
                0.28 * sin(2.0 * PI * 329.63 * t) +
                0.25 * sin(2.0 * PI * 392.00 * t)).toFloat()
        }
        val result = HarmonicAnalyzer.analyze(samples)
        assertNotNull(result.key)
        assertFalse(result.chords.isEmpty())
    }
}
