package com.musicstyleai.app.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import kotlin.math.sin

class StemPatternAnalyzerTest {
    @Test fun detectsActiveAndQuietSixteenthNoteWindows() {
        val rate = 44_100
        val durationSeconds = 4.0 // 2 bars at 120 BPM
        val drum = File.createTempFile("drum-pattern", ".wav")
        val bass = File.createTempFile("bass-pattern", ".wav")
        try {
            val frames = (rate * durationSeconds).toInt()
            val drumSamples = FloatArray(frames * 2)
            val bassSamples = FloatArray(frames * 2)
            val stepFrames = rate / 8 // 120 BPM: sixteenth = 0.125 s
            for (frame in 0 until frames) {
                val step = frame / stepFrames
                val active = step % 4 == 0
                val sample = if (active) (0.7 * sin(2.0 * Math.PI * 90 * frame / rate)).toFloat() else 0f
                drumSamples[frame * 2] = sample
                drumSamples[frame * 2 + 1] = sample
                val bassSample = if (step % 8 == 0) (0.35 * sin(2.0 * Math.PI * 60 * frame / rate)).toFloat() else 0f
                bassSamples[frame * 2] = bassSample
                bassSamples[frame * 2 + 1] = bassSample
            }
            drum.writeBytes(wav(drumSamples, rate))
            bass.writeBytes(wav(bassSamples, rate))
            val result = StemPatternAnalyzer.analyze(drum, bass, 120, 2)
            assertEquals(2, result.barsAnalyzed)
            assertEquals(32, result.steps.size)
            assertTrue(result.steps.first().drumActive)
            assertTrue(result.steps.first().bassActive)
        } finally {
            drum.delete(); bass.delete()
        }
    }

    @Test fun rejectsUnsupportedTempo() {
        val f = File.createTempFile("invalid", ".wav")
        try {
            f.writeBytes(wav(FloatArray(400) { 0f }, 44_100))
            org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
                StemPatternAnalyzer.analyze(f, f, 300)
            }
        } finally { f.delete() }
    }

    private fun wav(samples: FloatArray, rate: Int): ByteArray {
        val pcm = ByteArrayOutputStream()
        for (sample in samples) {
            val v = (sample.coerceIn(-1f, 1f) * 32767).toInt()
            pcm.write(v and 255); pcm.write((v shr 8) and 255)
        }
        val data = pcm.toByteArray()
        val out = ByteArrayOutputStream()
        val d = DataOutputStream(out)
        fun le16(v: Int) { d.writeByte(v); d.writeByte(v shr 8) }
        fun le32(v: Int) { d.writeByte(v); d.writeByte(v shr 8); d.writeByte(v shr 16); d.writeByte(v shr 24) }
        d.writeBytes("RIFF"); le32(36 + data.size); d.writeBytes("WAVE")
        d.writeBytes("fmt "); le32(16); le16(1); le16(2); le32(rate); le32(rate * 4); le16(4); le16(16)
        d.writeBytes("data"); le32(data.size); d.write(data)
        return out.toByteArray()
    }
}
