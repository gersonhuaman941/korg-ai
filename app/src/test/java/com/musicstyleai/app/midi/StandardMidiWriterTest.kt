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
    @Test fun exportsAllSixteenBarsWithoutTruncatingThePattern() {
        val oneBar = DrumPattern()
        val sixteenBars = DrumPattern(
            tempoBpm = 110,
            kick = List(256) { it % 16 == 0 },
            snare = List(256) { it % 16 == 4 || it % 16 == 12 },
            closedHat = List(256) { it % 2 == 0 }
        )
        val shortMidi = StandardMidiWriter.writeDrumPattern(oneBar)
        val longMidi = StandardMidiWriter.writeDrumPattern(sixteenBars)
        assertTrue("El MIDI de 16 compases debe contener más eventos que el de uno.", longMidi.size > shortMidi.size)
        assertEquals("MThd", String(longMidi.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals("MTrk", String(longMidi.copyOfRange(14, 18), Charsets.US_ASCII))
    }

    @Test fun rejectsMismatchedMultiBarInstrumentLengths() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            DrumPattern(
                kick = List(32) { false },
                snare = List(16) { false },
                closedHat = List(32) { false }
            )
        }
    }

}
