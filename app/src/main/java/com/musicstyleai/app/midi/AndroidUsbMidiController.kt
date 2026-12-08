package com.musicstyleai.app.midi

import android.content.Context
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiInputPort
import android.media.midi.MidiManager
import android.media.midi.MidiOutputPort
import android.media.midi.MidiReceiver
import android.os.Handler
import android.os.Looper

/** Comunicación MIDI estándar bidireccional con dispositivos USB reconocidos por Android. */
class AndroidUsbMidiController(context: Context) {
    private val manager = context.getSystemService(Context.MIDI_SERVICE) as MidiManager
    private var device: MidiDevice? = null
    private var sendPort: MidiInputPort? = null
    private var receivePort: MidiOutputPort? = null
    private var midiReceiver: MidiReceiver? = null

    fun listUsbInputDevices(): List<MidiDeviceInfo> =
        manager.devices.filter { info ->
            info.type == MidiDeviceInfo.TYPE_USB &&
                info.ports.any {
                    it.type == MidiDeviceInfo.PortInfo.TYPE_INPUT ||
                        it.type == MidiDeviceInfo.PortInfo.TYPE_OUTPUT
                }
        }

    fun connect(
        info: MidiDeviceInfo,
        onIncoming: (ByteArray, Long) -> Unit = { _, _ -> },
        callback: (Boolean, String) -> Unit
    ) {
        close()
        manager.openDevice(info, { opened ->
            if (opened == null) {
                callback(false, "Android no pudo abrir el dispositivo MIDI.")
                return@openDevice
            }
            val outputToKeyboard = opened.info.ports.firstOrNull {
                it.type == MidiDeviceInfo.PortInfo.TYPE_INPUT
            }?.let { opened.openInputPort(it.portNumber) }
            val inputFromKeyboard = opened.info.ports.firstOrNull {
                it.type == MidiDeviceInfo.PortInfo.TYPE_OUTPUT
            }?.let { opened.openOutputPort(it.portNumber) }

            if (outputToKeyboard == null && inputFromKeyboard == null) {
                opened.close()
                callback(false, "El dispositivo no ofrece puertos MIDI utilizables.")
                return@openDevice
            }

            device = opened
            sendPort = outputToKeyboard
            receivePort = inputFromKeyboard
            val receiver = object : MidiReceiver() {
                override fun onSend(data: ByteArray, offset: Int, count: Int, timestamp: Long) {
                    onIncoming(data.copyOfRange(offset, offset + count), timestamp)
                }
            }
            if (inputFromKeyboard != null) {
                midiReceiver = receiver
                inputFromKeyboard.connect(receiver)
            }

            val directions = buildList {
                if (outputToKeyboard != null) add("envío al teclado")
                if (inputFromKeyboard != null) add("recepción desde teclado")
            }.joinToString(" y ")
            val name = info.properties.getString(MidiDeviceInfo.PROPERTY_NAME) ?: "Dispositivo MIDI USB"
            callback(true, "Conectado: $name ($directions)")
        }, Handler(Looper.getMainLooper()))
    }

    fun sendNoteOn(channel: Int, pitch: Int, velocity: Int): Boolean {
        if (channel !in 0..15 || pitch !in 0..127 || velocity !in 1..127) return false
        return send(byteArrayOf((0x90 or channel).toByte(), pitch.toByte(), velocity.toByte()))
    }

    fun sendNoteOff(channel: Int, pitch: Int): Boolean {
        if (channel !in 0..15 || pitch !in 0..127) return false
        return send(byteArrayOf((0x80 or channel).toByte(), pitch.toByte(), 0))
    }

    fun sendAllNotesOff(channel: Int = 0): Boolean {
        if (channel !in 0..15) return false
        return send(byteArrayOf((0xB0 or channel).toByte(), 123, 0))
    }

    private fun send(message: ByteArray): Boolean {
        val port = sendPort ?: return false
        return try {
            port.send(message, 0, message.size, System.nanoTime())
            true
        } catch (_: Exception) {
            false
        }
    }

    fun close() {
        try { for (channel in 0..15) sendAllNotesOff(channel) } catch (_: Exception) {}
        try { midiReceiver?.let { receiver -> receivePort?.disconnect(receiver) } } catch (_: Exception) {}
        try { receivePort?.close() } catch (_: Exception) {}
        try { sendPort?.close() } catch (_: Exception) {}
        try { device?.close() } catch (_: Exception) {}
        receivePort = null
        midiReceiver = null
        sendPort = null
        device = null
    }
}
