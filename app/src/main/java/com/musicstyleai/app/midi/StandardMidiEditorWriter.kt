package com.musicstyleai.app.midi

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

/** Escritor SMF tipo 1: pista global de tempo y una pista MIDI por cada pista editada. */
object StandardMidiEditorWriter {
    fun write(
        tracks: List<MidiTrackInfo>,
        tempoBpm: Double,
        ticksPerQuarter: Int
    ): ByteArray {
        require(tempoBpm in 20.0..300.0) { "El tempo debe estar entre 20 y 300 BPM." }
        require(ticksPerQuarter in 24..9600) { "Resolución PPQ no válida." }
        require(tracks.isNotEmpty()) { "No hay pistas para exportar." }

        val chunks = mutableListOf<ByteArray>()
        chunks += makeTempoTrack(tempoBpm)
        tracks.forEachIndexed { index, track ->
            chunks += makeNoteTrack(track, index)
        }

        val output = ByteArrayOutputStream()
        DataOutputStream(output).use { data ->
            data.writeBytes("MThd")
            data.writeInt(6)
            data.writeShort(1)
            data.writeShort(chunks.size)
            data.writeShort(ticksPerQuarter)
            chunks.forEach { chunk ->
                data.writeBytes("MTrk")
                data.writeInt(chunk.size)
                data.write(chunk)
            }
        }
        return output.toByteArray()
    }

    private fun makeTempoTrack(tempoBpm: Double): ByteArray {
        val micros = (60_000_000.0 / tempoBpm).toInt().coerceIn(1, 0xFFFFFF)
        val out = ByteArrayOutputStream()
        writeVlq(out, 0)
        out.write(byteArrayOf(
            0xFF.toByte(), 0x03, 0x05, 'T'.code.toByte(), 'e'.code.toByte(),
            'm'.code.toByte(), 'p'.code.toByte(), 'o'.code.toByte()
        ))
        writeVlq(out, 0)
        out.write(byteArrayOf(
            0xFF.toByte(), 0x51, 0x03,
            ((micros shr 16) and 255).toByte(),
            ((micros shr 8) and 255).toByte(),
            (micros and 255).toByte()
        ))
        writeVlq(out, 0)
        out.write(byteArrayOf(0xFF.toByte(), 0x58, 0x04, 0x04, 0x02, 0x18, 0x08))
        writeVlq(out, 0)
        out.write(byteArrayOf(0xFF.toByte(), 0x2F, 0x00))
        return out.toByteArray()
    }

    private data class Event(val tick: Long, val order: Int, val bytes: ByteArray)

    private fun makeNoteTrack(track: MidiTrackInfo, index: Int): ByteArray {
        val events = mutableListOf<Event>()
        val safeName = track.name.ifBlank { "Pista ${index + 1}" }.toByteArray(Charsets.UTF_8)
        events += Event(0, 0, byteArrayOf(0xFF.toByte(), 0x03, safeName.size.coerceAtMost(127).toByte()) + safeName.take(127).toByteArray())
        track.notes.forEach { note ->
            require(note.pitch in 0..127 && note.velocity in 1..127 && note.channel in 0..15) {
                "Una nota contiene valores MIDI fuera de rango."
            }
            val start = note.startTick.coerceAtLeast(0)
            val end = start + note.durationTicks.coerceAtLeast(1)
            events += Event(start, 2, byteArrayOf((0x90 or note.channel).toByte(), note.pitch.toByte(), note.velocity.toByte()))
            events += Event(end, 1, byteArrayOf((0x80 or note.channel).toByte(), note.pitch.toByte(), 0))
        }
        track.otherEvents.forEach { raw ->
            require(raw.tick >= 0 && raw.data.isNotEmpty()) { "Evento MIDI adicional no válido." }
            events += Event(raw.tick, 1, raw.data)
        }
        events.sortWith(compareBy<Event> { it.tick }.thenBy { it.order })
        val out = ByteArrayOutputStream()
        var previous = 0L
        events.forEach { event ->
            val delta = (event.tick - previous).coerceAtLeast(0)
            require(delta <= 0x0FFFFFFF) { "El intervalo supera el máximo permitido por MIDI estándar." }
            writeVlq(out, delta.toInt())
            out.write(event.bytes)
            previous = event.tick
        }
        writeVlq(out, 0)
        out.write(byteArrayOf(0xFF.toByte(), 0x2F, 0x00))
        return out.toByteArray()
    }

    private fun writeVlq(out: ByteArrayOutputStream, value: Int) {
        require(value in 0..0x0FFFFFFF) { "Valor variable MIDI fuera de rango." }
        var buffer = value and 0x7F
        var rest = value ushr 7
        while (rest > 0) {
            buffer = (buffer shl 8) or ((rest and 0x7F) or 0x80)
            rest = rest ushr 7
        }
        while (true) {
            out.write(buffer and 255)
            if (buffer and 0x80 != 0) buffer = buffer ushr 8 else break
        }
    }
}
