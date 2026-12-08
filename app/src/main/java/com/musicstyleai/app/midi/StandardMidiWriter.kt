package com.musicstyleai.app.midi

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

/** Escribe un archivo Standard MIDI File tipo 0 con batería General MIDI en canal 10. */
object StandardMidiWriter {
    private const val PPQ = 480
    private const val TICKS_PER_SIXTEENTH = PPQ / 4

    fun writeDrumPattern(pattern: DrumPattern): ByteArray {
        val track = ByteArrayOutputStream()
        val events = mutableListOf<MidiEvent>()

        val microsPerQuarter = 60_000_000 / pattern.tempoBpm
        events += MidiEvent(0, 0, byteArrayOf(
            0xFF.toByte(), 0x51, 0x03,
            ((microsPerQuarter shr 16) and 0xFF).toByte(),
            ((microsPerQuarter shr 8) and 0xFF).toByte(),
            (microsPerQuarter and 0xFF).toByte()
        ))
        events += MidiEvent(0, 1, byteArrayOf(0xFF.toByte(), 0x58, 0x04, 0x04, 0x02, 0x18, 0x08))

        fun addNotes(instrument: DrumInstrument, steps: List<Boolean>) {
            steps.forEachIndexed { index, active ->
                if (active) {
                    val start = index * TICKS_PER_SIXTEENTH
                    val end = start + 72
                    // Canal MIDI 10 (índice 9), notas General MIDI de percusión.
                    events += MidiEvent(start.toLong(), 3, byteArrayOf(0x99.toByte(), instrument.midiNote.toByte(), 100))
                    events += MidiEvent(end.toLong(), 2, byteArrayOf(0x89.toByte(), instrument.midiNote.toByte(), 0))
                }
            }
        }
        addNotes(DrumInstrument.KICK, pattern.kick)
        addNotes(DrumInstrument.SNARE, pattern.snare)
        addNotes(DrumInstrument.CLOSED_HAT, pattern.closedHat)
        events += MidiEvent(pattern.kick.size / 16 * PPQ * 4L, 9, byteArrayOf(0xFF.toByte(), 0x2F, 0x00))

        val sorted = events.sortedWith(compareBy<MidiEvent> { it.tick }.thenBy { it.order })
        var previousTick = 0L
        sorted.forEach { event ->
            val delta = (event.tick - previousTick).toInt()
            writeVariableLength(track, delta)
            track.write(event.data)
            previousTick = event.tick
        }

        val trackBytes = track.toByteArray()
        val output = ByteArrayOutputStream()
        DataOutputStream(output).use { data ->
            data.writeBytes("MThd")
            data.writeInt(6)
            data.writeShort(0) // formato 0: una sola pista
            data.writeShort(1)
            data.writeShort(PPQ)
            data.writeBytes("MTrk")
            data.writeInt(trackBytes.size)
            data.write(trackBytes)
        }
        return output.toByteArray()
    }

    private fun writeVariableLength(output: ByteArrayOutputStream, value: Int) {
        require(value >= 0)
        var buffer = value and 0x7F
        var remaining = value ushr 7
        while (remaining > 0) {
            buffer = (buffer shl 8) or ((remaining and 0x7F) or 0x80)
            remaining = remaining ushr 7
        }
        while (true) {
            output.write(buffer and 0xFF)
            if ((buffer and 0x80) != 0) buffer = buffer ushr 8 else break
        }
    }

    private data class MidiEvent(val tick: Long, val order: Int, val data: ByteArray)
}
