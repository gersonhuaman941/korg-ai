package com.musicstyleai.app.midi

import java.nio.ByteBuffer
import java.nio.ByteOrder

data class MidiNote(
    val channel: Int,
    val pitch: Int,
    val velocity: Int,
    val startTick: Long,
    val durationTicks: Long
)

data class MidiTrackInfo(
    val index: Int,
    val name: String,
    val noteCount: Int,
    val channels: Set<Int>,
    val notes: List<MidiNote>,
    val otherEvents: List<MidiRawEvent> = emptyList()
)

data class MidiRawEvent(
    val tick: Long,
    val data: ByteArray,
    val description: String
)

data class MidiFileInfo(
    val format: Int,
    val ticksPerQuarter: Int,
    val trackCount: Int,
    val tempoBpm: Double?,
    val tracks: List<MidiTrackInfo>
)

/** Lector SMF real para archivos MIDI tipo 0 y 1. No interpreta archivos propietarios de estilos. */
object StandardMidiReader {
    fun read(bytes: ByteArray): MidiFileInfo {
        require(bytes.size >= 14) { "El archivo es demasiado pequeño para ser MIDI." }
        val input = Cursor(bytes)
        require(input.ascii(4) == "MThd") { "No se encontró la cabecera MIDI MThd." }
        val headerLength = input.u32().toInt()
        require(headerLength >= 6 && headerLength <= bytes.size - 8) { "Cabecera MIDI no válida." }
        val format = input.u16()
        val declaredTracks = input.u16()
        val division = input.u16()
        require(format in 0..1) { "Formato MIDI no compatible: $format. Se admiten formatos 0 y 1." }
        require(division and 0x8000 == 0 && division > 0) { "División SMPTE no compatible en esta versión." }
        if (headerLength > 6) input.skip(headerLength - 6)

        val tracks = mutableListOf<MidiTrackInfo>()
        var globalTempo: Double? = null
        while (input.remaining() >= 8 && tracks.size < declaredTracks) {
            val chunkId = input.ascii(4)
            val chunkLength = input.u32().toInt()
            require(chunkLength >= 0 && chunkLength <= input.remaining()) { "Bloque MIDI truncado." }
            val chunk = input.slice(chunkLength)
            if (chunkId != "MTrk") continue
            val parsed = parseTrack(tracks.size, chunk)
            if (globalTempo == null) globalTempo = parsed.tempoBpm
            tracks += parsed.track
        }
        require(tracks.isNotEmpty()) { "El archivo no contiene pistas MIDI." }
        return MidiFileInfo(format, division, tracks.size, globalTempo, tracks)
    }

    private data class ParsedTrack(val track: MidiTrackInfo, val tempoBpm: Double?)

    private fun parseTrack(index: Int, c: Cursor): ParsedTrack {
        var tick = 0L
        var runningStatus = 0
        var name = "Pista ${index + 1}"
        var tempo: Double? = null
        val openNotes = mutableMapOf<Pair<Int, Int>, ArrayDeque<OpenNote>>()
        val notes = mutableListOf<MidiNote>()
        val otherEvents = mutableListOf<MidiRawEvent>()
        val channels = mutableSetOf<Int>()

        while (c.remaining() > 0) {
            tick += c.variableLength().toLong()
            var status = c.peekU8()
            if (status < 0x80) {
                require(runningStatus in 0x80..0xEF) { "Estado MIDI continuo inválido." }
                status = runningStatus
            } else {
                c.u8()
                if (status in 0x80..0xEF) runningStatus = status
            }

            when {
                status == 0xFF -> {
                    val type = c.u8()
                    val length = c.variableLength()
                    val data = c.bytes(length)
                    when (type) {
                        0x03 -> name = data.toString(Charsets.UTF_8).ifBlank { name }
                        0x51 -> if (data.size == 3) {
                            val micros = ((data[0].toInt() and 255) shl 16) or
                                ((data[1].toInt() and 255) shl 8) or (data[2].toInt() and 255)
                            if (micros > 0) tempo = 60_000_000.0 / micros
                        }
                        0x2F -> break
                        else -> otherEvents += MidiRawEvent(
                            tick,
                            byteArrayOf(0xFF.toByte(), type.toByte()) + encodeVlq(data.size) + data,
                            "Meta 0x${type.toString(16)}"
                        )
                    }
                    runningStatus = 0
                }
                status == 0xF0 || status == 0xF7 -> {
                    val length = c.variableLength()
                    val data = c.bytes(length)
                    otherEvents += MidiRawEvent(tick, byteArrayOf(status.toByte()) + encodeVlq(length) + data, "SysEx")
                    runningStatus = 0
                }
                status in 0x80..0xEF -> {
                    val command = status and 0xF0
                    val channel = status and 0x0F
                    channels += channel
                    val d1 = c.dataByte()
                    val d2 = if (command == 0xC0 || command == 0xD0) 0 else c.dataByte()
                    when {
                        command == 0x90 && d2 > 0 -> {
                            val key = channel to d1
                            openNotes.getOrPut(key) { ArrayDeque() }.addLast(OpenNote(tick, d2))
                        }
                        command == 0x80 || (command == 0x90 && d2 == 0) -> {
                            val queue = openNotes[channel to d1]
                            if (queue != null && queue.isNotEmpty()) {
                                val opened = queue.removeFirst()
                                notes += MidiNote(channel, d1, opened.velocity, opened.tick, (tick - opened.tick).coerceAtLeast(0))
                            }
                        }
                        else -> {
                            val message = if (command == 0xC0 || command == 0xD0) {
                                byteArrayOf(status.toByte(), d1.toByte())
                            } else {
                                byteArrayOf(status.toByte(), d1.toByte(), d2.toByte())
                            }
                            otherEvents += MidiRawEvent(tick, message, "Canal MIDI 0x${command.toString(16)}")
                        }
                    }
                }
                else -> throw IllegalArgumentException("Evento MIDI no reconocido: 0x${status.toString(16)}")
            }
        }
        val noteTotal = notes.size + openNotes.values.sumOf { it.size }
        return ParsedTrack(MidiTrackInfo(index, name, noteTotal, channels, notes, otherEvents), tempo)
    }

    private fun encodeVlq(value: Int): ByteArray {
        var v = value
        var buffer = v and 0x7F
        val out = ArrayList<Byte>()
        while ((v ushr 7) > 0) {
            v = v ushr 7
            buffer = (buffer shl 8) or ((v and 0x7F) or 0x80)
        }
        while (true) {
            out += (buffer and 255).toByte()
            if (buffer and 0x80 != 0) buffer = buffer ushr 8 else break
        }
        return out.toByteArray()
    }

    private data class OpenNote(val tick: Long, val velocity: Int)

    private class Cursor(private val data: ByteArray, private var pos: Int = 0) {
        fun remaining() = data.size - pos
        fun peekU8(): Int { require(remaining() > 0) { "Archivo MIDI truncado." }; return data[pos].toInt() and 255 }
        fun u8(): Int = peekU8().also { pos++ }
        fun dataByte(): Int {
            val value = u8()
            require(value < 0x80) { "Byte de datos MIDI inválido." }
            return value
        }
        fun u16(): Int = (u8() shl 8) or u8()
        fun u32(): Long = ((u8().toLong() shl 24) or (u8().toLong() shl 16) or (u8().toLong() shl 8) or u8().toLong())
        fun ascii(n: Int) = bytes(n).toString(Charsets.US_ASCII)
        fun bytes(n: Int): ByteArray { require(n >= 0 && n <= remaining()) { "Archivo MIDI truncado." }; return data.copyOfRange(pos, pos + n).also { pos += n } }
        fun skip(n: Int) { require(n >= 0 && n <= remaining()) { "Archivo MIDI truncado." }; pos += n }
        fun slice(n: Int): Cursor = Cursor(bytes(n))
        fun variableLength(): Int {
            var value = 0
            repeat(4) {
                val b = u8()
                value = (value shl 7) or (b and 0x7F)
                if (b and 0x80 == 0) return value
            }
            throw IllegalArgumentException("Cantidad MIDI variable demasiado larga.")
        }
    }
}
