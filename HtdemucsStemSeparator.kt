package com.musicstyleai.app.audio

import android.app.ActivityManager
import android.content.Context
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.nio.FloatBuffer
import kotlin.coroutines.coroutineContext
import kotlin.math.min

/**
 * HT-Demucs ONNX: input [1,2,343980], output [1,4,2,343980].
 * Output order: drums, bass, other, vocals. Uses 25% overlap-add.
 */
object HtdemucsStemSeparator {
    private const val SAMPLE_RATE = StemChunkPlanner.SAMPLE_RATE
    private const val CHUNK = StemChunkPlanner.CHUNK_FRAMES
    private const val STRIDE = StemChunkPlanner.STRIDE_FRAMES
    private const val OVERLAP = StemChunkPlanner.OVERLAP_FRAMES
    private val stemNames = listOf("drums", "bass", "other", "vocals")

    data class Result(val files: Map<String, File>, val durationSeconds: Double)

    suspend fun separate(
        context: Context,
        modelFile: File,
        audio: StereoPcmAudio,
        outputDirectory: File,
        onProgress: (Float) -> Unit = {}
    ): Result = withContext(Dispatchers.Default) {
        require(audio.sampleRate == SAMPLE_RATE) { "El modelo requiere audio a 44,100 Hz." }
        require(audio.frames > 0 && audio.samples.size == audio.frames * 2) { "Audio estéreo inválido." }
        require(modelFile.isFile) { "No se encontró el modelo ONNX." }
        val estimatedWorkingBytes = audio.samples.size.toLong() * 4L +
            (CHUNK.toLong() * 4L * 2L * 4L) + (OVERLAP.toLong() * 4L * 2L * 4L)
        val maxHeap = Runtime.getRuntime().maxMemory()
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo)
        // The model's activation footprint is largely native; inspect available
        // system RAM as well as Java heap before starting a potentially heavy run.
        require(memoryInfo.availMem >= 1_500L * 1024L * 1024L) {
            "No hay suficiente RAM libre para ejecutar HT-Demucs con seguridad. Libera memoria o usa un modelo móvil más ligero."
        }
        require(estimatedWorkingBytes < maxHeap * 0.35) {
            "El audio es demasiado grande para la memoria disponible. Prueba una canción más corta."
        }

        outputDirectory.mkdirs()
        val files = stemNames.associateWith { File(outputDirectory, "${it}.wav") }
        val writers = stemNames.map { name -> Pcm16WavWriter(files.getValue(name), SAMPLE_RATE) }
        val environment = OrtEnvironment.getEnvironment()
        var session: OrtSession? = null
        try {
            OrtSession.SessionOptions().use { options ->
                options.setIntraOpNumThreads(2)
                options.setInterOpNumThreads(1)
                options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                session = environment.createSession(modelFile.absolutePath, options)
            }
            val activeSession = session ?: error("No se pudo abrir la sesión ONNX.")
            val inputName = activeSession.inputNames.firstOrNull() ?: error("El modelo no tiene entrada.")
            val outputName = activeSession.outputNames.firstOrNull() ?: error("El modelo no tiene salida.")
            val inputShape = activeSession.inputInfo[inputName]?.info
                ?.let { (it as? ai.onnxruntime.TensorInfo)?.shape }
            require(inputShape?.contentEquals(longArrayOf(1, 2, CHUNK.toLong())) == true) {
                "La entrada ONNX no coincide con [1,2,343980]: ${inputShape?.contentToString()}"
            }
            val outputShape = activeSession.outputInfo[outputName]?.info
                ?.let { (it as? ai.onnxruntime.TensorInfo)?.shape }
            require(outputShape?.contentEquals(longArrayOf(1, 4, 2, CHUNK.toLong())) == true) {
                "La salida ONNX no coincide con [1,4,2,343980]: ${outputShape?.contentToString()}"
            }

            val input = FloatArray(2 * CHUNK)
            val previousTail = Array(4) { Array(2) { FloatArray(OVERLAP) } }
            val chunks = StemChunkPlanner.plan(audio.frames)
            val totalChunks = chunks.size
            var writtenFrames = 0
            for (chunk in chunks) {
                coroutineContext.ensureActive()
                val chunkIndex = chunk.index
                java.util.Arrays.fill(input, 0f)
                val startFrame = chunk.startFrame
                val available = chunk.validInputFrames
                for (i in 0 until available) {
                    input[i] = audio.samples[(startFrame + i) * 2]
                    input[CHUNK + i] = audio.samples[(startFrame + i) * 2 + 1]
                }
                val tensor = OnnxTensor.createTensor(
                    environment, FloatBuffer.wrap(input), longArrayOf(1, 2, CHUNK.toLong())
                )
                try {
                    activeSession.run(mapOf(inputName to tensor)).use { result ->
                        val outputTensor = result[outputName] as? OnnxTensor
                            ?: error("La salida ONNX no es un tensor.")
                        val output = outputTensor.floatBuffer
                        output.rewind()
                        val expected = 4 * 2 * CHUNK
                        require(output.remaining() >= expected) { "El modelo devolvió menos muestras de las esperadas." }
                        val all = FloatArray(expected)
                        output.get(all)

                        if (chunkIndex == 0) {
                            val firstCount = if (totalChunks == 1) min(CHUNK, audio.frames) else min(STRIDE, audio.frames)
                            for (stem in 0 until 4) {
                                val leftOffset = stem * 2 * CHUNK
                                val rightOffset = leftOffset + CHUNK
                                writers[stem].writeInterleaved(all, leftOffset, rightOffset, 0, firstCount)
                                if (totalChunks > 1) {
                                    for (i in 0 until OVERLAP) {
                                        previousTail[stem][0][i] = all[leftOffset + STRIDE + i]
                                        previousTail[stem][1][i] = all[rightOffset + STRIDE + i]
                                    }
                                }
                            }
                            writtenFrames += firstCount
                        } else {
                            val blendCount = min(OVERLAP, (audio.frames - writtenFrames).coerceAtLeast(0))
                            val bodyCount = min(
                                STRIDE - OVERLAP,
                                (audio.frames - writtenFrames - blendCount).coerceAtLeast(0)
                            )
                            val tailCount = if (chunkIndex == totalChunks - 1) {
                                min(OVERLAP, (audio.frames - writtenFrames - blendCount - bodyCount).coerceAtLeast(0))
                            } else 0
                            for (stem in 0 until 4) {
                                val leftOffset = stem * 2 * CHUNK
                                val rightOffset = leftOffset + CHUNK
                                if (blendCount > 0) {
                                    writers[stem].writeCrossfade(
                                        previousTail[stem][0], previousTail[stem][1],
                                        all, leftOffset, rightOffset, blendCount
                                    )
                                }
                                if (bodyCount > 0) {
                                    writers[stem].writeInterleaved(all, leftOffset, rightOffset, OVERLAP, bodyCount)
                                }
                                if (tailCount > 0) {
                                    writers[stem].writeInterleaved(all, leftOffset, rightOffset, STRIDE, tailCount)
                                }
                                if (chunkIndex + 1 < totalChunks) {
                                    for (i in 0 until OVERLAP) {
                                        previousTail[stem][0][i] = all[leftOffset + STRIDE + i]
                                        previousTail[stem][1][i] = all[rightOffset + STRIDE + i]
                                    }
                                }
                            }
                            writtenFrames += blendCount + bodyCount + tailCount
                        }
                    }
                }
                // All four writers receive the same number of frames.
                onProgress((chunkIndex + 1f) / totalChunks)
            }
            writers.forEach { it.close() }
            Result(files, audio.frames.toDouble() / SAMPLE_RATE)
        } catch (t: Throwable) {
            writers.forEach { runCatching { it.abort() } }
            files.values.forEach { it.delete() }
            throw t
        } finally {
            session?.close()
        }
    }
}

private class Pcm16WavWriter(private val file: File, private val sampleRate: Int) {
    private val raf = RandomAccessFile(file, "rw")
    private var frames = 0
    private var closed = false

    init {
        file.parentFile?.mkdirs()
        raf.setLength(0)
        raf.write(ByteArray(44))
    }

    fun writeInterleaved(
        data: FloatArray, leftOffset: Int, rightOffset: Int, sourceStart: Int, count: Int
    ) {
        val bytes = ByteArray(count * 4)
        var p = 0
        for (i in sourceStart until sourceStart + count) {
            val l = toPcm(data[leftOffset + i])
            val r = toPcm(data[rightOffset + i])
            bytes[p++] = (l.toInt() and 0xff).toByte()
            bytes[p++] = ((l.toInt() shr 8) and 0xff).toByte()
            bytes[p++] = (r.toInt() and 0xff).toByte()
            bytes[p++] = ((r.toInt() shr 8) and 0xff).toByte()
        }
        raf.write(bytes)
        frames += count
    }

    fun writeCrossfade(
        previousLeft: FloatArray, previousRight: FloatArray,
        current: FloatArray, currentLeftOffset: Int, currentRightOffset: Int, count: Int
    ) {
        val bytes = ByteArray(count * 4)
        var p = 0
        for (i in 0 until count) {
            val alpha = (i + 1f) / (count + 1f)
            val l = toPcm(previousLeft[i] * (1f - alpha) + current[currentLeftOffset + i] * alpha)
            val r = toPcm(previousRight[i] * (1f - alpha) + current[currentRightOffset + i] * alpha)
            bytes[p++] = (l.toInt() and 0xff).toByte()
            bytes[p++] = ((l.toInt() shr 8) and 0xff).toByte()
            bytes[p++] = (r.toInt() and 0xff).toByte()
            bytes[p++] = ((r.toInt() shr 8) and 0xff).toByte()
        }
        raf.write(bytes)
        frames += count
    }

    fun close() {
        if (closed) return
        val dataSize = frames * 4
        raf.seek(0)
        raf.writeBytes("RIFF"); writeLe32(36 + dataSize); raf.writeBytes("WAVE")
        raf.writeBytes("fmt "); writeLe32(16); writeLe16(1); writeLe16(2)
        writeLe32(sampleRate); writeLe32(sampleRate * 4); writeLe16(4); writeLe16(16)
        raf.writeBytes("data"); writeLe32(dataSize)
        raf.fd.sync()
        raf.close()
        closed = true
    }

    fun abort() {
        if (!closed) { runCatching { raf.close() }; closed = true }
    }

    private fun writeLe16(v: Int) { raf.write(v and 255); raf.write((v shr 8) and 255) }
    private fun writeLe32(v: Int) {
        raf.write(v and 255); raf.write((v shr 8) and 255)
        raf.write((v shr 16) and 255); raf.write((v shr 24) and 255)
    }
    private fun toPcm(value: Float): Short =
        (value.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
}
