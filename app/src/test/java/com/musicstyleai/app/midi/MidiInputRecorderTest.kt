package com.musicstyleai.app.midi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MidiInputRecorderTest {
    @Test fun recordsNotesAndControllersFromIncomingMidiMessages() {
        val recorder = MidiInputRecorder(ppq = 480, tempoBpm = 120.0)
        recorder.start()
        val start = 1_000_000_000L
        val noteOn = byteArrayOf(0x92.toByte(), 60, 100)
        recorder.onSend(noteOn, 0, noteOn.size, start)
        val cc = byteArrayOf(0xB2.toByte(), 7, 96)
        recorder.onSend(cc, 0, cc.size, start + 250_000_000L)
        val noteOff = byteArrayOf(0x82.toByte(), 60, 0)
        recorder.onSend(noteOff, 0, noteOff.size, start + 500_000_000L)

        val track = recorder.stop()
        assertEquals(1, track.notes.size)
        assertEquals(2, track.notes.first().channel)
        assertEquals(60, track.notes.first().pitch)
        assertEquals(100, track.notes.first().velocity)
        assertEquals(480L, track.notes.first().durationTicks)
        assertTrue(track.otherEvents.any { it.description == "Control Change" })
    }
}
