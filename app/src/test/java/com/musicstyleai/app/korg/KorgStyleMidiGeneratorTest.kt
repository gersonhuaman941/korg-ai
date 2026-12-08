package com.musicstyleai.app.korg

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KorgStyleMidiGeneratorTest {
    @Test fun createsStandardMidiTypeZeroWithOneTrack() {
        val bytes = KorgStyleMidiGenerator.generate(KorgStyleProject(KorgStyleSettings()))
        assertEquals("MThd", String(bytes.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals(0, ((bytes[8].toInt() and 0xff) shl 8) or (bytes[9].toInt() and 0xff))
        assertEquals(1, ((bytes[10].toInt() and 0xff) shl 8) or (bytes[11].toInt() and 0xff))
        assertEquals("MTrk", String(bytes.copyOfRange(14, 18), Charsets.US_ASCII))
    }

    @Test fun includesAllFortySixChordVariationMarkers() {
        val bytes = KorgStyleMidiGenerator.generate(KorgStyleProject(KorgStyleSettings()))
        val text = bytes.toString(Charsets.ISO_8859_1)
        val markers = Regex("(?:i[1-3]|v[1-4]|f[1-4]|br|e[1-3])cv[1-6]")
            .findAll(text).map { it.value }.toList()
        assertEquals(46, markers.size)
        assertTrue(markers.contains("v4cv6"))
        assertTrue(markers.contains("i3cv2"))
        assertTrue(markers.contains("e3cv2"))
    }

    @Test fun rejectsTempoOutsideSupportedRange() {
        try {
            KorgStyleMidiGenerator.generate(KorgStyleProject(KorgStyleSettings(tempoBpm = 300)))
            throw AssertionError("Expected tempo validation to fail")
        } catch (_: IllegalArgumentException) { }
    }
}
