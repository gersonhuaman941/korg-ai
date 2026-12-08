package com.musicstyleai.app.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.floor

data class StereoPcmAudio(
    val samples: FloatArray, // interleaved L,R
    val sampleRate: Int,
    val frames: Int
)

object StereoAudioDecoder {
    suspend fun decode44k(context: Context, uri: Uri): StereoPcmAudio = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
                extractor.setDataSource(descriptor.fileDescriptor)
                val track = (0 until extractor.trackCount).firstOrNull {
                    extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
                } ?: error("No se encontró una pista de audio.")
                extractor.selectTrack(track)
                val inputFormat = extractor.getTrackFormat(track)
                val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: error("Códec desconocido.")
                codec = MediaCodec.createDecoderByType(mime)
                codec!!.configure(inputFormat, null, null, 0)
                codec!!.start()

                var rate = inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                var channels = inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                var pcmEncoding = 2
                val raw = FloatList()
                var inputEos = false
                var outputEos = false
                var loops = 0
                val info = MediaCodec.BufferInfo()
                while (!outputEos && loops++ < 300_000) {
                    if (!inputEos) {
                        val index = codec!!.dequeueInputBuffer(10_000)
                        if (index >= 0) {
                            val buffer = codec!!.getInputBuffer(index)!!
                            val size = extractor.readSampleData(buffer, 0)
                            if (size < 0) {
                                codec!!.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputEos = true
                            } else {
                                codec!!.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                    when (val outIndex = codec!!.dequeueOutputBuffer(info, 10_000)) {
                        MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val fmt = codec!!.outputFormat
                            if (fmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) rate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            if (fmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) channels = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                            if (fmt.containsKey(MediaFormat.KEY_PCM_ENCODING)) pcmEncoding = fmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        }
                        MediaCodec.INFO_TRY_AGAIN_LATER -> Unit
                        else -> if (outIndex >= 0) {
                            val buffer = codec!!.getOutputBuffer(outIndex)
                            if (buffer != null && info.size > 0) {
                                buffer.position(info.offset); buffer.limit(info.offset + info.size)
                                val pcm = buffer.slice().order(ByteOrder.LITTLE_ENDIAN)
                                val bps = when (pcmEncoding) { 3 -> 1; 4 -> 4; else -> 2 }
                                val total = pcm.remaining() / bps
                                var i = 0
                                while (i + channels <= total) {
                                    val frame = FloatArray(channels)
                                    repeat(channels) { c ->
                                        frame[c] = when (pcmEncoding) {
                                            3 -> (((pcm.get(i++).toInt() and 0xff) - 128) / 128f)
                                            4 -> pcm.getFloat(i++ * 4)
                                            else -> pcm.getShort(i++ * 2) / 32768f
                                        }.coerceIn(-1f, 1f)
                                    }
                                    val left = frame[0]
                                    val right = if (channels > 1) frame[1] else left
                                    raw.add(left); raw.add(right)
                                }
                            }
                            outputEos = (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                            codec!!.releaseOutputBuffer(outIndex, false)
                        }
                    }
                }
                check(loops < 300_000) { "El audio es demasiado largo o el decodificador no terminó." }
                check(raw.size >= 2) { "No se pudo decodificar audio PCM." }
                check(rate in 8_000..192_000) { "Frecuencia de audio no compatible: $rate Hz." }
                val input = raw.toArray()
                val inputFrames = input.size / 2
                val outFrames = (inputFrames.toDouble() * 44_100.0 / rate).toInt()
                check(outFrames <= 44_100 * 5 * 60) { "Por seguridad de memoria, esta primera versión admite canciones de hasta 5 minutos." }
                val output = FloatArray(outFrames * 2)
                val ratio = rate / 44_100.0
                for (frame in 0 until outFrames) {
                    val pos = frame * ratio
                    val i0 = floor(pos).toInt().coerceIn(0, inputFrames - 1)
                    val i1 = (i0 + 1).coerceAtMost(inputFrames - 1)
                    val frac = (pos - i0).toFloat()
                    output[frame * 2] = input[i0 * 2] * (1f - frac) + input[i1 * 2] * frac
                    output[frame * 2 + 1] = input[i0 * 2 + 1] * (1f - frac) + input[i1 * 2 + 1] * frac
                }
                StereoPcmAudio(output, 44_100, outFrames)
            } ?: error("Android no pudo abrir el archivo seleccionado.")
        } finally {
            runCatching { codec?.stop() }; runCatching { codec?.release() }; extractor.release()
        }
    }
}

private class FloatList {
    private var values = FloatArray(262_144)
    var size = 0; private set
    fun add(v: Float) { if (size == values.size) values = values.copyOf(values.size * 2); values[size++] = v }
    fun toArray() = values.copyOf(size)
}
