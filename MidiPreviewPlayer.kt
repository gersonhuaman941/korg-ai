package com.musicstyleai.app.midi

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Vista previa offline de notas MIDI con síntesis monofónica por osciladores senoidales polifónicos.
 * No es un sintetizador General MIDI ni reproduce timbres originales de instrumentos.
 */
class MidiPreviewPlayer {
    @Volatile private var cancelled = false
    @Volatile private var currentTrack: AudioTrack? = null
    private var worker: Thread? = null

    @Synchronized
    fun play(notes: List<MidiNote>, tempoBpm: Double, ppq: Int, volume: Float) {
        stop()
        require(tempoBpm in 20.0..300.0)
        require(ppq > 0)
        if (notes.isEmpty()) return
        cancelled = false
        val safeNotes = notes.filter { it.pitch in 0..127 && it.durationTicks > 0 }
        if (safeNotes.isEmpty()) return

        worker = Thread({
            val sampleRate = 44_100
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuffer <= 0) return@Thread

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
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .build()
                )
                .setBufferSizeInBytes(max(minBuffer, 8192))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            currentTrack = track

            try {
                val framesPerTick = sampleRate * 60.0 / (tempoBpm * ppq)
                data class Voice(val start: Long, val end: Long, val frequency: Double, val amplitude: Double)
                val voices = safeNotes.map { note ->
                    val start = (note.startTick * framesPerTick).toLong().coerceAtLeast(0)
                    val end = ((note.startTick + note.durationTicks) * framesPerTick).toLong().coerceAtLeast(start + 1)
                    val frequency = 440.0 * Math.pow(2.0, (note.pitch - 69) / 12.0)
                    Voice(start, end, frequency, (note.velocity / 127.0) * volume.coerceIn(0f, 1f) * 0.18)
                }
                val totalFrames = (voices.maxOf { it.end } + sampleRate / 5).coerceAtMost(sampleRate * 60L * 10L)
                val sortedVoices = voices.sortedBy { it.start }
                val activeVoices = mutableListOf<Voice>()
                var nextVoice = 0
                val chunkFrames = 512
                val pcm = ShortArray(chunkFrames)
                track.play()
                var frame = 0L
                while (frame < totalFrames && !cancelled) {
                    val count = min(chunkFrames.toLong(), totalFrames - frame).toInt()
                    for (i in 0 until count) {
                        val absolute = frame + i
                        while (nextVoice < sortedVoices.size && sortedVoices[nextVoice].start <= absolute) {
                            activeVoices += sortedVoices[nextVoice]
                            nextVoice++
                        }
                        activeVoices.removeAll { absolute >= it.end }
                        var sample = 0.0
                        activeVoices.forEach { voice ->
                            val local = absolute - voice.start
                            val length = voice.end - voice.start
                            val fadeIn = min(1.0, local / (sampleRate * 0.008))
                            val fadeOut = min(1.0, (length - local) / (sampleRate * 0.012))
                            val envelope = min(fadeIn, fadeOut)
                            sample += sin(2.0 * PI * voice.frequency * local / sampleRate) * voice.amplitude * envelope
                        }
                        pcm[i] = (sample.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
                    }
                    val written = track.write(pcm, 0, count, AudioTrack.WRITE_BLOCKING)
                    if (written < 0) break
                    frame += written
                }
            } catch (_: Exception) {
                // La UI informa que esta vista previa es básica; errores del dispositivo no bloquean la app.
            } finally {
                try { track.stop() } catch (_: Exception) {}
                track.release()
                if (currentTrack === track) currentTrack = null
            }
        }, "MusicStyleAI-MIDI-Preview").apply { isDaemon = true; start() }
    }

    @Synchronized
    fun stop() {
        cancelled = true
        val track = currentTrack
        try {
            track?.pause()
            track?.flush()
        } catch (_: Exception) {}
        worker?.interrupt()
        worker = null
    }
}
