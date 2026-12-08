package com.musicstyleai.app.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.abs

/**
 * Decodifica un archivo de audio usando los códecs del dispositivo y estima el pulso
 * a partir de la envolvente de energía. Es un análisis inicial de tempo, no separación
 * de instrumentos ni transcripción de acordes.
 */
data class Mp3AnalysisResult(
    val displayName: String,
    val durationSeconds: Double,
    val sampleRate: Int,
    val channels: Int,
    val estimatedTempoBpm: Int?,
    val tempoConfidence: Double,
    val decodedFrames: Long,
    val estimatedKey: String? = null,
    val keyConfidence: Double = 0.0,
    val chordTimeline: List<HarmonicAnalyzer.ChordPoint> = emptyList(),
    val songStructure: SongStructureAnalyzer.Result? = null,
    val referencePcmMono: FloatArray = floatArrayOf(),
    val referenceSampleRate: Int = 11_025,
    val notes: List<String> = emptyList()
)

object Mp3AudioAnalyzer {
    suspend fun analyze(context: Context, uri: Uri): Mp3AnalysisResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val displayName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            ?: "Audio importado"

        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            resolver.openFileDescriptor(uri, "r")?.use { descriptor ->
                extractor.setDataSource(descriptor.fileDescriptor)
                val trackIndex = (0 until extractor.trackCount).firstOrNull { index ->
                    extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
                } ?: error("No se encontró una pista de audio en el archivo.")
                extractor.selectTrack(trackIndex)
                val inputFormat = extractor.getTrackFormat(trackIndex)
                val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: error("Formato de audio desconocido.")
                codec = MediaCodec.createDecoderByType(mime)
                codec!!.configure(inputFormat, null, null, 0)
                codec!!.start()

                val envelope = ArrayList<Double>(30_000)
                val harmonicSamples = FloatAccumulator((inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE) * 280L / 10_000L).toInt().coerceAtLeast(32_768))
                var resamplePhase = 0L
                val harmonicTargetRate = 11_025L
                var sampleRate = inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                var channels = inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                var pcmEncoding = 2 // AudioFormat.ENCODING_PCM_16BIT
                val samplesPerEnvelopeFrame = (sampleRate / 100).coerceAtLeast(1)
                var sampleAccumulator = 0.0
                var sampleCount = 0
                var inputEos = false
                var outputEos = false
                val info = MediaCodec.BufferInfo()
                var safetyCounter = 0

                while (!outputEos && safetyCounter++ < 200_000) {
                    if (!inputEos) {
                        val inputIndex = codec!!.dequeueInputBuffer(10_000)
                        if (inputIndex >= 0) {
                            val inputBuffer = codec!!.getInputBuffer(inputIndex)!!
                            val size = extractor.readSampleData(inputBuffer, 0)
                            if (size < 0) {
                                codec!!.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputEos = true
                            } else {
                                codec!!.queueInputBuffer(inputIndex, 0, size, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }

                    when (val outputIndex = codec!!.dequeueOutputBuffer(info, 10_000)) {
                        MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val format = codec!!.outputFormat
                            if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                            if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) pcmEncoding = format.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        }
                        MediaCodec.INFO_TRY_AGAIN_LATER -> Unit
                        else -> if (outputIndex >= 0) {
                            val buffer = codec!!.getOutputBuffer(outputIndex)
                            if (buffer != null && info.size > 0) {
                                buffer.position(info.offset)
                                buffer.limit(info.offset + info.size)
                                val pcm = buffer.slice().order(ByteOrder.LITTLE_ENDIAN)
                                val bytesPerSample = when (pcmEncoding) { 3 -> 1; 4 -> 4; else -> 2 }
                                val totalSamples = pcm.remaining() / bytesPerSample
                                var index = 0
                                while (index + channels <= totalSamples) {
                                    var frameAbs = 0.0
                                    var frameMono = 0.0
                                    repeat(channels) {
                                        val value = when (pcmEncoding) {
                                            3 -> ((pcm.get(index++) .toInt() and 0xff) - 128) / 128.0
                                            4 -> pcm.getFloat(index++ * 4).toDouble()
                                            else -> pcm.getShort(index++ * 2).toDouble() / 32768.0
                                        }
                                        frameAbs += abs(value)
                                        frameMono += value
                                    }
                                    val mono = frameMono / channels
                                    resamplePhase += harmonicTargetRate
                                    if (resamplePhase >= sampleRate) {
                                        harmonicSamples.add(mono.toFloat())
                                        resamplePhase -= sampleRate.toLong()
                                    }
                                    sampleAccumulator += frameAbs / channels
                                    sampleCount++
                                    if (sampleCount >= samplesPerEnvelopeFrame) {
                                        envelope += sampleAccumulator / sampleCount
                                        sampleAccumulator = 0.0
                                        sampleCount = 0
                                    }
                                }
                            }
                            outputEos = (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                            codec!!.releaseOutputBuffer(outputIndex, false)
                        }
                    }
                }
                if (safetyCounter >= 200_000) error("El decodificador tardó demasiado en procesar el audio.")
                if (sampleCount > 0) envelope += sampleAccumulator / sampleCount
                val tempo = TempoEstimator.estimate(envelope)
                val duration = envelope.size / 100.0
                val harmonic = HarmonicAnalyzer.analyze(harmonicSamples.toArray())
                val structure = tempo.first?.let { SongStructureAnalyzer.analyze(envelope, it) }
                Mp3AnalysisResult(
                    displayName = displayName,
                    durationSeconds = duration,
                    sampleRate = sampleRate,
                    channels = channels,
                    estimatedTempoBpm = tempo.first,
                    tempoConfidence = tempo.second,
                    decodedFrames = envelope.size.toLong(),
                    estimatedKey = harmonic.key,
                    keyConfidence = harmonic.keyConfidence,
                    chordTimeline = harmonic.chords,
                    songStructure = structure,
                    referencePcmMono = harmonicSamples.toArray(),
                    referenceSampleRate = harmonicTargetRate.toInt(),
                    notes = buildList {
                        if (duration < 5.0) add("El audio es muy corto para estimar el pulso con fiabilidad.")
                        if (tempo.first == null) add("No se pudo estimar un tempo estable; se puede introducir manualmente.")
                        if (harmonic.key == null) add("No hubo suficiente audio para estimar tonalidad y acordes.")
                        else add("Tonalidad y acordes son estimaciones espectrales; deben revisarse antes de crear el estilo.")
                    }
                )
            } ?: error("Android no pudo abrir el archivo seleccionado.")
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            extractor.release()
        }
    }

}

/** Compact dynamic float buffer to avoid boxing millions of PCM samples. */
private class FloatAccumulator(initialCapacity: Int) {
    private var data = FloatArray(initialCapacity.coerceAtLeast(1024))
    private var size = 0
    fun add(value: Float) {
        if (size == data.size) data = data.copyOf(data.size * 2)
        data[size++] = value
    }
    fun toArray(): FloatArray = data.copyOf(size)
}
