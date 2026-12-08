package com.musicstyleai.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import com.musicstyleai.app.midi.MidiTrackInfo
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
import kotlin.math.max

/**
 * Motor SoundFont real condicionado a que libfluidsynth.so esté incluida para la ABI del teléfono.
 * No sustituye FluidSynth por tonos: informa claramente si la biblioteca nativa falta.
 */
class FluidSynthAudioEngine(
    private val sampleRate: Int = 44100,
    private val gain: Float = 0.7f
) : AutoCloseable {
    private val native = FluidSynthNative()
    private var handle = 0L
    private var audioTrack: AudioTrack? = null
    private var renderThread: Thread? = null
    private var sequenceThread: Thread? = null
    private val rendering = AtomicBoolean(false)
    private val closed = AtomicBoolean(false)
    @Volatile private var soundFontLoaded = false
    @Volatile var status: String = "Motor FluidSynth no inicializado"
        private set

    val isReady: Boolean get() = handle != 0L && soundFontLoaded && rendering.get()

    @Synchronized
    fun loadSoundFont(file: File): Boolean {
        check(!closed.get()) { "El motor ya está cerrado." }
        require(file.isFile && file.canRead()) { "No se puede leer el SoundFont seleccionado." }
        stopAudio()
        if (!FluidSynthNative.available) {
            status = "No se pudo cargar la biblioteca JNI: ${FluidSynthNative.loadError ?: "error desconocido"}"
            return false
        }
        if (handle == 0L) {
            handle = native.nativeCreate(sampleRate, gain)
            if (handle == 0L) {
                status = "No se pudo crear FluidSynth."
                return false
            }
            val nativeError = native.nativeLastError(handle)
            if (nativeError.isNotBlank()) {
                status = nativeError
                return false
            }
        }
        val id = native.nativeLoadSoundFont(handle, file.absolutePath)
        if (id < 0) {
            status = native.nativeLastError(handle)
            return false
        }
        for (channel in 0..15) native.nativeProgramSelect(handle, channel, 0, 0)
        soundFontLoaded = true
        status = "SoundFont cargado: ${file.name}"
        startAudio()
        return true
    }

    @Synchronized
    fun startAudio(): Boolean {
        if (!soundFontLoaded || handle == 0L) {
            status = "Primero carga un SoundFont SF2 compatible."
            return false
        }
        if (rendering.get()) return true
        val minBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_FLOAT
        )
        val bufferBytes = max(minBytes, 4096 * 2 * 4)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .build()
            )
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        if (track.state != AudioTrack.STATE_INITIALIZED) {
            track.release()
            status = "Android no pudo inicializar la salida de audio PCM flotante."
            return false
        }
        audioTrack = track
        rendering.set(true)
        track.play()
        renderThread = thread(name = "MusicStyle-SF2-Audio", priority = Thread.MAX_PRIORITY) {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            while (rendering.get()) {
                val pcm = try { native.nativeRender(handle, 512) } catch (_: Throwable) { null }
                if (pcm == null) {
                    rendering.set(false)
                    break
                }
                val written = track.write(pcm, 0, pcm.size, AudioTrack.WRITE_BLOCKING)
                if (written < 0) {
                    status = "Error escribiendo audio: $written"
                    rendering.set(false)
                    break
                }
            }
        }
        status = "Motor SoundFont reproduciendo a ${sampleRate} Hz"
        return true
    }

    fun program(channel: Int, bank: Int, program: Int): Boolean =
        soundFontLoaded && channel in 0..15 && bank >= 0 && program in 0..127 &&
            native.nativeProgramSelect(handle, channel, bank, program) == 0

    fun noteOn(channel: Int, pitch: Int, velocity: Int): Boolean =
        soundFontLoaded && channel in 0..15 && pitch in 0..127 && velocity in 1..127 &&
            native.nativeNoteOn(handle, channel, pitch, velocity) == 0

    fun noteOff(channel: Int, pitch: Int): Boolean =
        soundFontLoaded && channel in 0..15 && pitch in 0..127 &&
            native.nativeNoteOff(handle, channel, pitch) == 0

    fun setChannelMix(channel: Int, volume: Float, pan: Float, muted: Boolean = false): Boolean {
        if (!soundFontLoaded || channel !in 0..15) return false
        val midiVolume = if (muted) 0 else (volume.coerceIn(0f, 1f) * 127).toInt()
        val midiPan = ((pan.coerceIn(-1f, 1f) + 1f) * 63.5f).toInt().coerceIn(0, 127)
        return native.nativeControlChange(handle, channel, 7, midiVolume) == 0 &&
            native.nativeControlChange(handle, channel, 10, midiPan) == 0
    }


    /** Prueba audible de un preset GM. El canal 9 se reserva para batería GM. */
    fun auditionPreset(
        bank: Int,
        program: Int,
        channel: Int,
        pitch: Int,
        velocity: Int = 100,
        durationMs: Long = 650
    ): Boolean {
        if (!soundFontLoaded || !startAudio()) return false
        if (!program(channel, bank, program)) return false
        if (!noteOn(channel, pitch, velocity)) return false
        thread(name = "MusicStyle-SF2-TestNote") {
            try {
                Thread.sleep(durationMs.coerceIn(80L, 5000L))
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            } finally {
                noteOff(channel, pitch)
            }
        }
        return true
    }

    fun playMidi(tracks: List<MidiTrackInfo>, bpm: Double, ppq: Int): Boolean {
        if (!soundFontLoaded || !startAudio() || bpm !in 20.0..300.0 || ppq <= 0) return false
        sequenceThread?.interrupt()
        val events = tracks.flatMap { track ->
            track.notes.flatMap { note ->
                listOf(
                    ScheduledNote((note.startTick * 60_000_000_000.0 / (bpm * ppq)).toLong(), true, note.channel, note.pitch, note.velocity),
                    ScheduledNote(((note.startTick + note.durationTicks) * 60_000_000_000.0 / (bpm * ppq)).toLong(), false, note.channel, note.pitch, 0)
                )
            }
        }.sortedBy { it.atNanos }
        sequenceThread = thread(name = "MusicStyle-SF2-Sequence") {
            val origin = System.nanoTime()
            for (event in events) {
                if (Thread.currentThread().isInterrupted) break
                val target = origin + event.atNanos
                while (!Thread.currentThread().isInterrupted) {
                    val remaining = target - System.nanoTime()
                    if (remaining <= 0) break
                    if (remaining > 2_000_000) Thread.sleep((remaining / 1_000_000 - 1).coerceAtLeast(1))
                    else Thread.yield()
                }
                if (Thread.currentThread().isInterrupted) break
                if (event.on) noteOn(event.channel, event.pitch, event.velocity)
                else noteOff(event.channel, event.pitch)
            }
        }
        return true
    }

    /** Reproduce un patrón de batería usando muestras reales del SoundFont GM cargado. */
    fun playDrumPattern(pattern: com.musicstyleai.app.midi.DrumPattern, bars: Int = 4): Boolean {
        if (!soundFontLoaded || !startAudio()) {
            status = "Importa y carga primero un SoundFont SF2 para escuchar la batería."
            return false
        }
        if (!program(channel = 9, bank = 128, program = 0)) {
            status = "El SoundFont no ofrece un kit de batería GM en el banco 128."
            return false
        }
        require(bars in 1..16)
        sequenceThread?.interrupt()
        val stepNanos = 60_000_000_000.0 / pattern.tempoBpm / 4.0
        val events = buildList {
            repeat(bars) { bar ->
                for (step in 0 until 16) {
                    val at = ((bar * 16 + step) * stepNanos).toLong()
                    val hits = listOf(
                        pattern.kick[bar * 16 + step] to 36,
                        pattern.snare[bar * 16 + step] to 38,
                        pattern.closedHat[bar * 16 + step] to 42
                    )
                    hits.filter { it.first }.forEach { (_, pitch) ->
                        add(ScheduledNote(at, true, 9, pitch, 100))
                        add(ScheduledNote(at + 90_000_000L, false, 9, pitch, 0))
                    }
                }
            }
        }.sortedBy { it.atNanos }
        sequenceThread = thread(name = "MusicStyle-Drum-Pattern") {
            val origin = System.nanoTime()
            for (event in events) {
                if (Thread.currentThread().isInterrupted) break
                val target = origin + event.atNanos
                while (!Thread.currentThread().isInterrupted) {
                    val remaining = target - System.nanoTime()
                    if (remaining <= 0) break
                    if (remaining > 2_000_000) Thread.sleep((remaining / 1_000_000 - 1).coerceAtLeast(1))
                    else Thread.yield()
                }
                if (Thread.currentThread().isInterrupted) break
                if (event.on) noteOn(event.channel, event.pitch, event.velocity)
                else noteOff(event.channel, event.pitch)
            }
            if (soundFontLoaded) native.nativeControlChange(handle, 9, 123, 0)
        }
        status = "Reproduciendo patrón de batería · ${pattern.tempoBpm} BPM"
        return true
    }

    fun stopSequence() {
        sequenceThread?.interrupt()
        sequenceThread = null
        if (soundFontLoaded) for (channel in 0..15) native.nativeControlChange(handle, channel, 123, 0)
    }

    @Synchronized
    fun stopAudio() {
        stopSequence()
        rendering.set(false)
        try { renderThread?.join(500) } catch (_: InterruptedException) { Thread.currentThread().interrupt() }
        renderThread = null
        try { audioTrack?.pause(); audioTrack?.flush(); audioTrack?.stop() } catch (_: Exception) {}
        audioTrack?.release()
        audioTrack = null
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        stopAudio()
        if (handle != 0L) native.nativeDestroy(handle)
        handle = 0L
        soundFontLoaded = false
        status = "Motor cerrado"
    }

    private data class ScheduledNote(
        val atNanos: Long,
        val on: Boolean,
        val channel: Int,
        val pitch: Int,
        val velocity: Int
    )
}
