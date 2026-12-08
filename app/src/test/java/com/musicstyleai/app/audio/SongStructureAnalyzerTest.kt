package com.musicstyleai.app.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

class SongStructureAnalyzerTest {
    @Test fun dividesAudioIntoFourBarBlocksUsingTempo() {
        val bpm = 120
        val seconds = 32.0 // 16 bars in 4/4 at 120 BPM
        val envelope = List((seconds * 100).toInt()) { i ->
            0.3 + 0.05 * sin(i * 0.07)
        }
        val result = SongStructureAnalyzer.analyze(envelope, bpm)
        assertEquals("4/4", result.assumedTimeSignature)
        assertEquals(16, result.estimatedBarCount)
        assertEquals(4, result.blocks.size)
        assertEquals(1, result.blocks.first().startBar)
        assertEquals(13, result.blocks.last().startBar)
    }

    @Test fun marksHigherEnergyBlocksDifferently() {
        val envelope = buildList {
            repeat(1600) { add(0.1) }
            repeat(1600) { add(0.8) }
            repeat(1600) { add(0.3) }
            repeat(1600) { add(0.9) }
        }
        val result = SongStructureAnalyzer.analyze(envelope, 120)
        assertEquals(4, result.blocks.size)
        assertTrue(result.blocks[1].relativeEnergy > result.blocks[0].relativeEnergy)
    }

    @Test fun rejectsInvalidTempoAndAllowsEmptyAudio() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            SongStructureAnalyzer.analyze(listOf(0.1), 300)
        }
        val empty = SongStructureAnalyzer.analyze(emptyList(), 100)
        assertTrue(empty.blocks.isEmpty())
    }
}
