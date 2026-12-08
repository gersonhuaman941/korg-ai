package com.musicstyleai.app.midi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StandardMidiWriterTest {
    @Test fun writesStandardMidiHeaderAndTrack() {
        val bytes = StandardMidiWriter.writeDrumPattern(DrumPattern())
        assertEquals("MThd", String(bytes.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals("MTrk", String(bytes.copyOfRange(14, 18), Charsets.US_ASCII))
        assertTrue(bytes.size > 30)
    }

    @Test fun rejectsTempoOutsideSupportedRange() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            DrumPattern(tempoBpm = 300)
        }
    }
}
