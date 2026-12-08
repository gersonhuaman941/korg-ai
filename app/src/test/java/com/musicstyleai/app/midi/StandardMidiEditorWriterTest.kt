package com.musicstyleai.app.midi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StandardMidiEditorWriterTest {
    @Test fun writesEditableTracksAsMidiTypeOneAndCanReadBackNotes() {
        val source = listOf(
            MidiTrackInfo(
                index = 0,
                name = "Melodía",
                noteCount = 2,
                channels = setOf(0),
                notes = listOf(
                    MidiNote(channel = 0, pitch = 60, velocity = 100, startTick = 0, durationTicks = 240),
                    MidiNote(channel = 0, pitch = 64, velocity = 85, startTick = 480, durationTicks = 120)
                )
            ),
            MidiTrackInfo(
                index = 1,
                name = "Bajo",
                noteCount = 1,
                channels = setOf(1),
                notes = listOf(MidiNote(channel = 1, pitch = 36, velocity = 110, startTick = 0, durationTicks = 480))
            )
        )
        val bytes = StandardMidiEditorWriter.write(source, 120.0, 480)
        val parsed = StandardMidiReader.read(bytes)
        assertEquals(1, parsed.format)
        assertEquals(3, parsed.trackCount) // pista global de tempo + dos pistas musicales
        assertEquals(2, parsed.tracks[1].notes.size)
        assertEquals(60, parsed.tracks[1].notes[0].pitch)
        assertEquals(64, parsed.tracks[1].notes[1].pitch)
        assertEquals(1, parsed.tracks[2].notes.first().channel)
        assertEquals(120.0, parsed.tempoBpm!!, 0.2)
    }

    @Test fun writesNoteVelocityAndDuration() {
        val track = MidiTrackInfo(
            index = 0,
            name = "Prueba",
            noteCount = 1,
            channels = setOf(2),
            notes = listOf(MidiNote(2, 72, 73, 240, 360))
        )
        val parsed = StandardMidiReader.read(StandardMidiEditorWriter.write(listOf(track), 95.0, 960))
        val note = parsed.tracks[1].notes.single()
        assertEquals(72, note.pitch)
        assertEquals(73, note.velocity)
        assertEquals(240L, note.startTick)
        assertEquals(360L, note.durationTicks)
    }

    @Test fun preservesControlProgramPitchBendAndTimeSignatureEvents() {
        val track = MidiTrackInfo(
            index = 0,
            name = "Control",
            noteCount = 1,
            channels = setOf(0),
            notes = listOf(MidiNote(0, 60, 100, 0, 240)),
            otherEvents = listOf(
                MidiRawEvent(0, byteArrayOf(0xB0.toByte(), 7, 100), "Volumen CC7"),
                MidiRawEvent(0, byteArrayOf(0xC0.toByte(), 10), "Programa"),
                MidiRawEvent(120, byteArrayOf(0xE0.toByte(), 0, 64), "Pitch bend"),
                MidiRawEvent(0, byteArrayOf(0xFF.toByte(), 0x58, 0x04, 0x04, 0x02, 0x18, 0x08), "Compás")
            )
        )
        val parsed = StandardMidiReader.read(StandardMidiEditorWriter.write(listOf(track), 110.0, 480))
        val retained = parsed.tracks[1].otherEvents.map { it.data.map { byte -> byte.toInt() and 255 } }
        assertTrue(retained.any { it == listOf(0xB0, 7, 100) })
        assertTrue(retained.any { it == listOf(0xC0, 10) })
        assertTrue(retained.any { it == listOf(0xE0, 0, 64) })
        assertTrue(retained.any { it == listOf(0xFF, 0x58, 0x04, 0x04, 0x02, 0x18, 0x08) })
    }
}
