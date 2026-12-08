package com.musicstyleai.app.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

class ReferenceBandExporterTest {
    @Test fun writesValidMonoPcmWavHeader() {
        val samples = FloatArray(11025) { 0.25f }
        val wav = ReferenceBandExporter.exportWav(samples, 11025, ReferenceBandExporter.Band.LOW)
        assertEquals(44 + samples.size * 2, wav.size)
        assertEquals("RIFF", String(wav.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals("WAVE", String(wav.copyOfRange(8, 12), Charsets.US_ASCII))
        assertEquals("data", String(wav.copyOfRange(36, 40), Charsets.US_ASCII))
    }

    @Test fun exportsThreeDifferentFrequencyBands() {
        val rate = 11025
        val samples = FloatArray(rate) { i ->
            (0.3 * sin(2.0 * Math.PI * 90 * i / rate) +
             0.3 * sin(2.0 * Math.PI * 900 * i / rate) +
             0.3 * sin(2.0 * Math.PI * 3500 * i / rate)).toFloat()
        }
        val low = ReferenceBandExporter.exportWav(samples, rate, ReferenceBandExporter.Band.LOW)
        val mid = ReferenceBandExporter.exportWav(samples, rate, ReferenceBandExporter.Band.MID)
        val high = ReferenceBandExporter.exportWav(samples, rate, ReferenceBandExporter.Band.HIGH)
        assertTrue(low.contentEquals(mid).not())
        assertTrue(mid.contentEquals(high).not())
        assertEquals(low.size, mid.size)
        assertEquals(mid.size, high.size)
    }

    @Test fun rejectsEmptySamples() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            ReferenceBandExporter.exportWav(floatArrayOf(), 11025, ReferenceBandExporter.Band.LOW)
        }
    }
}
