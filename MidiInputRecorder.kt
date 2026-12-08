package com.musicstyleai.app.midi

import android.media.midi.MidiReceiver
import java.io.ByteArrayOutputStream
import kotlin.math.roundToLong

data class CapturedMidiEvent(
    val timestampNanos: Long,
    val tick: Long,
    val data: ByteArray,
    val label: String
)

/**
 * Captura mensajes MIDI entrantes y reconstruye notas usando timestamps del dispositivo.
 * El reloj de grabación es monotónico y relativo al primer mensaje recibido.
 */
class MidiInputRecorder(
    private val ppq: Int = 480,
    private val tempoBpm: Double = 120.0,
    private val onEvent: (CapturedMidiEvent) -> Unit = {}
) : MidiReceiver() {
    private data class OpenNote(val tick: Long, val velocity: Int)

    private val openNotes = mutableMapOf<Pair<Int, Int>, ArrayDeque<OpenNote>>()
    private val notes = mutableListOf<MidiNote>()
    private val events = mutableListOf<CapturedMidiEvent>()
    private val channels = mutableSetOf<Int>()
    private var recording = false
    private var originNanos: Long? = null
    private var runningStatus = 0
    private var pendingStatus = 0
    private val pendingData = ArrayList<Int>(2)
    private var sysex: ByteArrayOutputStream? = null

    init {
        require(ppq > 0)
        require(tempoBpm in 20.0..300.0)
    }

    @Synchronized
    fun start() {
        notes.clear()
        events.clear()
        openNotes.clear()
        channels.clear()
        originNanos = null
        runningStatus = 0
        pendingStatus = 0
        pendingData.clear()
        sysex = null
        recording = true
    }

    @Synchronized
    fun stop(): MidiTrackInfo {
        recording = false
        val finalTick = events.maxOfOrNull { it.tick } ?: 0L
        openNotes.forEach { (key, queue) ->
            while (queue.isNotEmpty()) {
                val opened = queue.removeFirst()
                notes += MidiNote(key.first, key.second, opened.velocity, opened.tick, (finalTick - opened.tick).coerceAtLeast(1))
            }
        }
        openNotes.clear()
        return MidiTrackInfo(
            index = 0,
            name = "Grabación MIDI",
            noteCount = notes.size,
            channels = channels.toSet(),
            notes = notes.toList(),
            otherEvents = events.filterNot { it.label == "Note On" || it.label == "Note Off" }
                .map { MidiRawEvent(it.tick, it.data, it.label) }
        )
    }

    @Synchronized
    override fun onSend(data: ByteArray, offset: Int, count: Int, timestamp: Long) {
        if (!recording || count <= 0) return
        val firstTimestamp = originNanos ?: timestamp.also { originNanos = it }
        val tick = (((timestamp - firstTimestamp).coerceAtLeast(0) / 1_000_000_000.0) *
            (tempoBpm / 60.0) * ppq).roundToLong()

        for (index in offset until offset + count) {
            val value = data[index].toInt() and 0xFF
            if (value >= 0xF8) {
                // MIDI realtime clock/transport is not written to the Standard MIDI file in this recorder yet.
                continue
            }
            if (sysex != null) {
                sysex!!.write(value)
                if (value == 0xF7 || sysex!!.size() > 1_048_576) {
                    val payload = sysex!!.toByteArray()
                    capture(byteArrayOf(0xF0.toByte()) + encodeVlq(payload.size - 1) + payload.copyOfRange(1, payload.size), timestamp, tick, "SysEx")
                    sysex = null
                }
                continue
            }
            if (value >= 0x80) {
                if (value == 0xF0) {
                    sysex = ByteArrayOutputStream().apply { write(value) }
                    runningStatus = 0
                    pendingStatus = 0
                    pendingData.clear()
                    continue
                }
                if (value == 0xF7) {
                    capture(byteArrayOf(value.toByte()), timestamp, tick, "SysEx End")
                    continue
                }
                pendingStatus = value
                pendingData.clear()
                if (value in 0x80..0xEF) runningStatus = value else runningStatus = 0
                continue
            }

            if (pendingStatus == 0) {
                if (runningStatus == 0) continue
                pendingStatus = runningStatus
            }
            pendingData += value
            val command = pendingStatus and 0xF0
            val required = when (command) {
                0xC0, 0xD0 -> 1
                else -> 2
            }
            if (pendingData.size >= required) {
                val message = ByteArray(required + 1)
                message[0] = pendingStatus.toByte()
                for (i in 0 until required) message[i + 1] = pendingData[i].toByte()
                handleChannelMessage(message, timestamp, tick)
                pendingData.clear()
                pendingStatus = if (runningStatus != 0) runningStatus else 0
            }
        }
    }

    private fun handleChannelMessage(message: ByteArray, timestamp: Long, tick: Long) {
        val status = message[0].toInt() and 255
        val command = status and 0xF0
        val channel = status and 0x0F
        val data1 = message[1].toInt() and 255
        val data2 = if (message.size > 2) message[2].toInt() and 255 else 0
        channels += channel
        when {
            command == 0x90 && data2 > 0 -> {
                openNotes.getOrPut(channel to data1) { ArrayDeque() }.addLast(OpenNote(tick, data2))
                capture(message, timestamp, tick, "Note On")
            }
            command == 0x80 || (command == 0x90 && data2 == 0) -> {
                val queue = openNotes[channel to data1]
                if (queue != null && queue.isNotEmpty()) {
                    val opened = queue.removeFirst()
                    notes += MidiNote(channel, data1, opened.velocity, opened.tick, (tick - opened.tick).coerceAtLeast(1))
                }
                capture(message, timestamp, tick, "Note Off")
            }
            command == 0xB0 -> capture(message, timestamp, tick, "Control Change")
            command == 0xC0 -> capture(message, timestamp, tick, "Program Change")
            command == 0xE0 -> capture(message, timestamp, tick, "Pitch Bend")
            command == 0xA0 -> capture(message, timestamp, tick, "Poly Aftertouch")
            command == 0xD0 -> capture(message, timestamp, tick, "Channel Aftertouch")
            else -> capture(message, timestamp, tick, "MIDI 0x${command.toString(16)}")
        }
    }

    private fun encodeVlq(value: Int): ByteArray {
        var remaining = value
        val buffer = IntArray(4)
        var index = 3
        buffer[index] = remaining and 0x7F
        while ((remaining ushr 7) > 0 && index > 0) {
            remaining = remaining ushr 7
            index--
            buffer[index] = (remaining and 0x7F) or 0x80
        }
        return buffer.copyOfRange(index, 4).map { it.toByte() }.toByteArray()
    }

    private fun capture(message: ByteArray, timestamp: Long, tick: Long, label: String) {
        val event = CapturedMidiEvent(timestamp, tick, message.copyOf(), label)
        events += event
        onEvent(event)
    }

    @Synchronized
    fun capturedEventCount(): Int = events.size

    @Synchronized
    fun capturedNoteCount(): Int = notes.size

    @Synchronized
    fun isRecording(): Boolean = recording
}
