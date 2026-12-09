package com.musicstyleai.app.multitrack

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.AudioAttributes
import java.io.File
import java.io.RandomAccessFile
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread
import kotlin.math.max
import com.musicstyleai.app.audio.DspSettings
import com.musicstyleai.app.audio.StereoDspProcessor

/** Grabador/reproductor PCM para sesiones multipista locales. Cada pista se graba como WAV mono 16-bit/44.1 kHz. */
class MultiTrackEngine(private val directory: File) {
    companion object { const val SAMPLE_RATE = 44100; private const val CHANNELS = 1; private const val BYTES_PER_SAMPLE = 2 }
    data class Track(val id: Int, val name: String, val file: File?, val volume: Float = .85f, val pan: Float = 0f, val muted: Boolean = false, val solo: Boolean = false, val dsp: DspSettings = DspSettings(), val automation: List<AutomationLane> = emptyList(), val regions: List<AudioRegion> = emptyList())
    private var recorder: AudioRecord? = null
    private var recordThread: Thread? = null
    private var player: AudioTrack? = null
    private var playThread: Thread? = null
    private val recording = AtomicBoolean(false)
    private val playing = AtomicBoolean(false)

    fun record(trackId: Int, onFinished: (File?) -> Unit) {
        check(!recording.get() && !playing.get()) { "Detén la reproducción o grabación actual primero." }
        directory.mkdirs()
        val min = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        require(min > 0) { "El dispositivo no admite grabación PCM." }
        val input = AudioRecord(MediaRecorder.AudioSource.MIC, SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, max(min * 2, 8192))
        check(input.state == AudioRecord.STATE_INITIALIZED) { "No se pudo iniciar el micrófono." }
        val output = File(directory, "track_${trackId}_${System.currentTimeMillis()}.wav")
        recorder = input
        recording.set(true)
        input.startRecording()
        recordThread = thread(name = "MSAI-Record-$trackId") {
            var result: File? = null
            try {
                RandomAccessFile(output, "rw").use { wav ->
                    writeWavHeader(wav, 0)
                    val buffer = ShortArray(4096)
                    var bytes = 0L
                    while (recording.get()) {
                        val count = input.read(buffer, 0, buffer.size, AudioRecord.READ_BLOCKING)
                        if (count > 0) {
                            val raw = ByteArray(count * 2)
                            for (i in 0 until count) { raw[i * 2] = (buffer[i].toInt() and 0xff).toByte(); raw[i * 2 + 1] = (buffer[i].toInt() shr 8).toByte() }
                            wav.write(raw); bytes += raw.size
                        }
                    }
                    wav.seek(0); writeWavHeader(wav, bytes)
                    if (bytes > 0) result = output else output.delete()
                }
            } catch (_: Throwable) { output.delete() }
            finally { runCatching { input.stop() }; input.release(); recorder = null; recording.set(false); onFinished(result) }
        }
    }

    fun stopRecording() { recording.set(false) }

    /** Importa WAV PCM 16-bit mono/estéreo a 44.1 kHz y lo normaliza a WAV mono interno. */
    fun importWav(source: File, trackId: Int): File {
        require(source.isFile && source.length() >= 44) { "Selecciona un archivo WAV válido." }
        val bytes = source.readBytes()
        require(String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF" && String(bytes, 8, 4, Charsets.US_ASCII) == "WAVE") { "El archivo no es WAV/RIFF." }
        var offset = 12
        var channels = 0
        var sampleRate = 0
        var bits = 0
        var encoding = 0
        var dataOffset = -1
        var dataSize = 0
        while (offset + 8 <= bytes.size) {
            val id = String(bytes, offset, 4, Charsets.US_ASCII)
            val size = leInt(bytes, offset + 4).coerceAtLeast(0)
            val body = offset + 8
            if (body + size > bytes.size) break
            when (id) {
                "fmt " -> if (size >= 16) {
                    encoding = leShort(bytes, body); channels = leShort(bytes, body + 2)
                    sampleRate = leInt(bytes, body + 4); bits = leShort(bytes, body + 14)
                }
                "data" -> { dataOffset = body; dataSize = size; break }
            }
            offset = body + size + (size and 1)
        }
        require(encoding == 1 && bits == 16 && channels in 1..2) { "Solo se admiten WAV PCM de 16 bits mono o estéreo." }
        require(sampleRate == SAMPLE_RATE) { "El WAV debe estar a 44.1 kHz. Convierte el archivo antes de importarlo." }
        require(dataOffset >= 0 && dataSize >= 2 * channels) { "El WAV no contiene audio." }
        val frameCount = dataSize / (2 * channels)
        val mono = ShortArray(frameCount)
        for (i in 0 until frameCount) {
            val at = dataOffset + i * channels * 2
            val left = leShort(bytes, at).toShort().toInt()
            val value = if (channels == 2) (left + leShort(bytes, at + 2).toShort().toInt()) / 2 else left
            mono[i] = value.coerceIn(-32768, 32767).toShort()
        }
        directory.mkdirs()
        val target = File(directory, "track_${trackId}_import_${System.currentTimeMillis()}.wav")
        RandomAccessFile(target, "rw").use { wav ->
            writeWavHeader(wav, mono.size.toLong() * 2)
            val buffer = ByteArray(8192)
            var index = 0
            while (index < mono.size) {
                val count = minOf(buffer.size / 2, mono.size - index)
                for (i in 0 until count) {
                    val v = mono[index + i].toInt()
                    buffer[i * 2] = (v and 0xff).toByte(); buffer[i * 2 + 1] = (v shr 8).toByte()
                }
                wav.write(buffer, 0, count * 2); index += count
            }
        }
        return target
    }

    /** Exporta la mezcla actual a WAV estéreo PCM 16-bit/44.1 kHz. */
    fun exportMix(tracks: List<Track>, destination: File): File {
        val active = tracks.filter { it.file?.isFile == true }
        require(active.isNotEmpty()) { "No hay pistas grabadas o importadas para exportar." }
        val hasSolo = active.any { it.solo }
        val sources = active.filter { !it.muted && (!hasSolo || it.solo) }.map { track -> track to processTrackDsp(track, renderRegions(track)) }
        require(sources.isNotEmpty()) { "Todas las pistas están silenciadas." }
        val frames = sources.maxOf { it.second.size }
        destination.parentFile?.mkdirs()
        RandomAccessFile(destination, "rw").use { wav ->
            wav.setLength(0); writeStereoWavHeader(wav, frames.toLong() * 4)
            val chunk = 4096
            var pos = 0
            while (pos < frames) {
                val n = minOf(chunk, frames - pos)
                val pcm = ByteArray(n * 4)
                for (i in 0 until n) {
                    var left = 0.0; var right = 0.0
                    for ((track, samples) in sources) {
                        val sample = if (pos + i < samples.size) samples[pos + i].toInt().toDouble() else 0.0
                        val frame = (pos + i).toLong()
                        val volume = track.automation.firstOrNull { it.parameter == AutomationParameter.VOLUME }
                            ?.valueAt(frame, track.volume) ?: track.volume
                        val pan = track.automation.firstOrNull { it.parameter == AutomationParameter.PAN }
                            ?.valueAt(frame, track.pan) ?: track.pan
                        val v = volume.coerceIn(0f, 1f).toDouble()
                        val p = pan.coerceIn(-1f, 1f).toDouble()
                        left += sample * v * if (p > 0) 1.0 - p else 1.0
                        right += sample * v * if (p < 0) 1.0 + p else 1.0
                    }
                    val l = left.toInt().coerceIn(-32768, 32767); val r = right.toInt().coerceIn(-32768, 32767)
                    val at = i * 4
                    pcm[at] = (l and 255).toByte(); pcm[at + 1] = (l shr 8).toByte()
                    pcm[at + 2] = (r and 255).toByte(); pcm[at + 3] = (r shr 8).toByte()
                }
                wav.write(pcm); pos += n
            }
            wav.seek(4); writeIntLE(wav, (36L + frames.toLong() * 4).coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
            wav.seek(40); writeIntLE(wav, (frames.toLong() * 4).coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
        }
        return destination
    }

    /** Render a track's non-destructive regions into its timeline; empty region list means whole source. */
    private fun renderRegions(track: Track): ShortArray {
        val source = readWav(track.file ?: error("Pista sin archivo"))
        if (track.regions.isEmpty()) return source
        val valid = track.regions.filter { it.sourcePath == track.file?.absolutePath }
        if (valid.isEmpty()) return ShortArray(0)
        val total = valid.maxOf { it.endFrames }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val output = ShortArray(total)
        for (region in valid) {
            val start = region.sourceOffsetFrames.coerceAtMost(source.size.toLong()).toInt()
            val count = minOf(region.lengthFrames, (source.size - start).toLong()).coerceAtLeast(0).toInt()
            for (i in 0 until count) {
                val gain = RegionEditor.fadeGain(region, i.toLong()) * region.gain
                val dest = region.timelineStartFrames + i
                if (dest in 0 until output.size.toLong()) {
                    val mixed = output[dest.toInt()].toInt() + (source[start + i] * gain).toInt()
                    output[dest.toInt()] = mixed.coerceIn(-32768, 32767).toShort()
                }
            }
        }
        return output
    }

    /** Applies the same track DSP to a mono source rendered as dual-mono stereo. */
    private fun processTrackDsp(track: Track, samples: ShortArray): ShortArray {
        if (samples.isEmpty()) return samples
        val hasDspAutomation = track.automation.any {
            it.parameter in setOf(
                AutomationParameter.EQ_LOW, AutomationParameter.EQ_MID, AutomationParameter.EQ_HIGH,
                AutomationParameter.REVERB_SEND, AutomationParameter.DELAY_SEND
            )
        }
        if (track.dsp == DspSettings() && !hasDspAutomation) return samples
        val processor = StereoDspProcessor(SAMPLE_RATE, track.dsp)
        val chunkFrames = 1024
        val output = ShortArray(samples.size)
        var offset = 0
        while (offset < samples.size) {
            val count = minOf(chunkFrames, samples.size - offset)
            val frame = offset.toLong() + count / 2L
            fun automated(parameter: AutomationParameter, default: Float): Float =
                track.automation.firstOrNull { it.parameter == parameter }?.valueAt(frame, default) ?: default
            processor.settings = track.dsp.copy(
                eqLowDb = automated(AutomationParameter.EQ_LOW, track.dsp.eqLowDb),
                eqMidDb = automated(AutomationParameter.EQ_MID, track.dsp.eqMidDb),
                eqHighDb = automated(AutomationParameter.EQ_HIGH, track.dsp.eqHighDb),
                reverbMix = automated(AutomationParameter.REVERB_SEND, track.dsp.reverbMix),
                delayMix = automated(AutomationParameter.DELAY_SEND, track.dsp.delayMix)
            )
            val block = FloatArray(count * 2)
            for (i in 0 until count) {
                val value = samples[offset + i] / 32768f
                block[i * 2] = value
                block[i * 2 + 1] = value
            }
            processor.process(block, count)
            for (i in 0 until count) {
                // Preserve mono track representation; stereo DSP output is downmixed safely.
                val value = ((block[i * 2] + block[i * 2 + 1]) * 0.5f * 32767f)
                    .toInt().coerceIn(-32768, 32767)
                output[offset + i] = value.toShort()
            }
            offset += count
        }
        return output
    }

    private fun writeStereoWavHeader(file: RandomAccessFile, dataBytes: Long) {
        file.writeBytes("RIFF"); writeIntLE(file, (36 + dataBytes).toInt()); file.writeBytes("WAVEfmt "); writeIntLE(file, 16)
        writeShortLE(file, 1); writeShortLE(file, 2); writeIntLE(file, SAMPLE_RATE); writeIntLE(file, SAMPLE_RATE * 4)
        writeShortLE(file, 4); writeShortLE(file, 16); file.writeBytes("data"); writeIntLE(file, dataBytes.toInt())
    }
    private fun leShort(b: ByteArray, at: Int) = (b[at].toInt() and 255) or ((b[at + 1].toInt() and 255) shl 8)
    private fun leInt(b: ByteArray, at: Int) = leShort(b, at) or (leShort(b, at + 2) shl 16)

    fun play(tracks: List<Track>, onFinished: () -> Unit) {
        check(!recording.get()) { "Detén la grabación antes de reproducir." }
        stopPlayback()
        val active = tracks.filter { it.file?.isFile == true }
        require(active.isNotEmpty()) { "Graba al menos una pista antes de reproducir." }
        val hasSolo = active.any { it.solo }
        val sources = active.filter { !it.muted && (!hasSolo || it.solo) }.map { track -> track to processTrackDsp(track, renderRegions(track)) }
        val frames = sources.maxOfOrNull { it.second.size } ?: 0
        if (frames == 0) { onFinished(); return }
        val min = AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT)
        val out = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(SAMPLE_RATE).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
            .setBufferSizeInBytes(max(min, 8192)).setTransferMode(AudioTrack.MODE_STREAM).build()
        check(out.state == AudioTrack.STATE_INITIALIZED) { out.release(); "No se pudo iniciar la salida de audio." }
        player = out; playing.set(true); out.play()
        playThread = thread(name = "MSAI-Multitrack-Playback") {
            try {
                var pos = 0
                val chunkFrames = 2048
                while (playing.get() && pos < frames) {
                    val n = minOf(chunkFrames, frames - pos)
                    val pcm = ShortArray(n * 2)
                    for ((track, samples) in sources) {
                        for (i in 0 until n) {
                            val frame = (pos + i).toLong()
                            val vol = (track.automation.firstOrNull { it.parameter == AutomationParameter.VOLUME }
                                ?.valueAt(frame, track.volume) ?: track.volume).coerceIn(0f, 1f)
                            val pan = (track.automation.firstOrNull { it.parameter == AutomationParameter.PAN }
                                ?.valueAt(frame, track.pan) ?: track.pan).coerceIn(-1f, 1f)
                            val leftGain = vol * if (pan > 0) 1f - pan else 1f
                            val rightGain = vol * if (pan < 0) 1f + pan else 1f
                            val s = if (pos + i < samples.size) samples[pos + i].toInt() else 0
                            val li = (pcm[i * 2].toInt() + s * leftGain).toInt().coerceIn(-32768, 32767)
                            val ri = (pcm[i * 2 + 1].toInt() + s * rightGain).toInt().coerceIn(-32768, 32767)
                            pcm[i * 2] = li.toShort(); pcm[i * 2 + 1] = ri.toShort()
                        }
                    }
                    val bytes = ByteArray(pcm.size * 2)
                    for (i in pcm.indices) { bytes[i * 2] = (pcm[i].toInt() and 0xff).toByte(); bytes[i * 2 + 1] = (pcm[i].toInt() shr 8).toByte() }
                    var offset = 0
                    while (offset < bytes.size && playing.get()) { val written = out.write(bytes, offset, bytes.size - offset, AudioTrack.WRITE_BLOCKING); if (written <= 0) break; offset += written }
                    pos += n
                }
            } finally { runCatching { out.stop() }; out.release(); player = null; playing.set(false); onFinished() }
        }
    }

    fun stopPlayback() { playing.set(false); runCatching { player?.pause(); player?.flush() } }
    fun isRecording() = recording.get()
    fun isPlaying() = playing.get()

    private fun readWav(file: File): ShortArray {
        RandomAccessFile(file, "r").use { f ->
            require(f.length() >= 44) { "Archivo WAV inválido: ${file.name}" }
            f.seek(40); val size = Integer.reverseBytes(f.readInt()).coerceAtLeast(0).toLong().coerceAtMost(f.length() - 44)
            f.seek(44); val result = ShortArray((size / 2).toInt())
            for (i in result.indices) result[i] = java.lang.Short.reverseBytes(f.readShort())
            return result
        }
    }
    private fun writeWavHeader(file: RandomAccessFile, dataBytes: Long) {
        file.writeBytes("RIFF"); writeIntLE(file, (36 + dataBytes).toInt()); file.writeBytes("WAVEfmt "); writeIntLE(file, 16); writeShortLE(file, 1); writeShortLE(file, CHANNELS); writeIntLE(file, SAMPLE_RATE); writeIntLE(file, SAMPLE_RATE * CHANNELS * BYTES_PER_SAMPLE); writeShortLE(file, CHANNELS * BYTES_PER_SAMPLE); writeShortLE(file, 16); file.writeBytes("data"); writeIntLE(file, dataBytes.toInt())
    }
    private fun writeIntLE(f: RandomAccessFile, v: Int) { f.write(v and 255); f.write(v shr 8 and 255); f.write(v shr 16 and 255); f.write(v shr 24 and 255) }
    private fun writeShortLE(f: RandomAccessFile, v: Int) { f.write(v and 255); f.write(v shr 8 and 255) }
}
