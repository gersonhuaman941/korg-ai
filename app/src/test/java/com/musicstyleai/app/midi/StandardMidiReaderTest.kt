package com.musicstyleai.app.midi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StandardMidiReaderTest {
    @Test fun readsDrumMidiCreatedByProjectWriter() {
        val bytes = StandardMidiWriter.writeDrumPattern(DrumPattern())
        val result = StandardMidiReader.read(bytes)
        assertEquals(0, result.format)
        assertEquals(480, result.ticksPerQuarter)
        assertEquals(1, result.trackCount)
        assertEquals(100.0, result.tempoBpm!!, 0.2)
        assertTrue(result.tracks.first().noteCount > 0)
        assertTrue(9 in result.tracks.first().channels)
    }

    @Test fun rejectsNonMidiFile() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            StandardMidiReader.read("NOPE".toByteArray())
        }
    }
}
