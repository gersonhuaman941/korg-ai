
package com.musicstyleai.app.audio

import java.io.RandomAccessFile
import kotlin.math.sqrt

/**
 * Lee WAV PCM16 estéreo y resume energía por semicorchea.
 * No inventa notas ni identifica kick/snare individualmente:
 * entrega actividad rítmica.
 */
object StemPatternAnalyzer {

    data class PatternStep(
        val step: Int,
        val drumEnergy: Double,
        val bassEnergy: Double,
        val drumActive: Boolean,
        val bassActive: Boolean
    )

    data class PatternResult(
        val tempoBpm: Int,
        val barsAnalyzed: Int,
        val drumThreshold: Double,
        val bassThreshold: Double,
        val steps: List<PatternStep>,
        val notes: List<String>
    )

    private data class WavInfo(
        val dataOffset: Long,
        val dataBytes: Long,
        val sampleRate: Int,
        val channels: Int,
        val bits: Int
    )

    fun analyze(
        drumWav: java.io.File,
        bassWav: java.io.File,
        tempoBpm: Int,
        maxBars: Int = 4
    ): PatternResult {

        require(tempoBpm in 40..240) {
            "El tempo debe estar entre 40 y 240 BPM."
        }

        require(maxBars in 1..16) {
            "El análisis admite entre 1 y 16 compases."
        }

        val drum = readWavInfo(drumWav)
        val bass = readWavInfo(bassWav)

        require(
            drum.sampleRate == bass.sampleRate &&
            drum.channels == bass.channels &&
            drum.bits == bass.bits
        ) {
            "Las pistas de batería y bajo no tienen el mismo formato."
        }

        require(drum.bits == 16 && drum.channels in 1..2) {
            "Se requiere WAV PCM de 16 bits mono o estéreo."
        }

        val framesPerStep =
            drum.sampleRate.toDouble() * 60.0 / tempoBpm / 4.0

        val totalSteps = maxBars * 16
        val values = ArrayList<Pair<Double, Double>>(totalSteps)

        RandomAccessFile(drumWav, "r").use { drumFile ->
            RandomAccessFile(bassWav, "r").use { bassFile ->

                val bytesPerFrame = drum.channels * 2

                val availableFrames =
                    minOf(drum.dataBytes, bass.dataBytes) /
                    bytesPerFrame.toLong()

                for (step in 0 until totalSteps) {

                    val start = (step * framesPerStep).toLong()

                    if (start >= availableFrames) break

                    val end = minOf(
                        (start + framesPerStep).toLong(),
                        availableFrames
                    )

                    values += Pair(
                        rms(
                            drumFile,
                            drum.dataOffset,
                            start,
                            end,
                            drum.channels
                        ),
                        rms(
                            bassFile,
                            bass.dataOffset,
                            start,
                            end,
                            bass.channels
                        )
                    )
                }
            }
        }

        require(values.isNotEmpty()) {
            "Los WAV no contienen audio suficiente."
        }

        val drumPeak =
            values.maxOf { it.first }.coerceAtLeast(0.0001)

        val bassPeak =
            values.maxOf { it.second }.coerceAtLeast(0.0001)

        val drumThreshold = maxOf(0.012, drumPeak * 0.22)
        val bassThreshold = maxOf(0.008, bassPeak * 0.20)

        val steps = values.mapIndexed { index, pair ->

            PatternStep(
                index % 16,
                pair.first,
                pair.second,
                pair.first >= drumThreshold,
                pair.second >= bassThreshold
            )
        }

        val notes = buildList {

            if (values.size < 16) {
                add("El audio es menor que un compás completo; el patrón es parcial.")
            }

            if (drumPeak < 0.015) {
                add("La pista de batería tiene energía baja; revisa la separación o el volumen.")
            }

            if (bassPeak < 0.012) {
                add("La pista de bajo tiene energía baja; revisa la separación o el volumen.")
            }

            add(
                "La detección representa actividad por semicorcheas, " +
                "no identifica todavía bombo, caja, charles ni alturas de notas."
            )
        }

        return PatternResult(
            tempoBpm,
            (steps.size + 15) / 16,
            drumThreshold,
            bassThreshold,
            steps,
            notes
        )
    }

    private fun rms(
        file: RandomAccessFile,
        dataOffset: Long,
        startFrame: Long,
        endFrame: Long,
        channels: Int
    ): Double {

        val frames = (endFrame - startFrame).coerceAtLeast(0)

        if (frames == 0L) return 0.0

        file.seek(dataOffset + startFrame * channels * 2)

        var sum = 0.0
        val buffer = ByteArray(8192)

        var remainingSamples = frames * channels
        var count = 0L

        while (remainingSamples > 0) {

            val samplesNow = minOf(
                remainingSamples,
                (buffer.size / 2).toLong()
            ).toInt()

            val bytesNow = samplesNow * 2

            file.readFully(buffer, 0, bytesNow)

            var i = 0

            while (i < bytesNow) {

                val value = (
                    (buffer[i + 1].toInt() shl 8) or
                    (buffer[i].toInt() and 0xff)
                ).toShort().toDouble() / 32768.0

                sum += value * value
                count++
                i += 2
            }

            remainingSamples -= samplesNow
        }

        return sqrt(sum / count.coerceAtLeast(1))
    }

    private fun readWavInfo(file: java.io.File): WavInfo {

        require(file.isFile && file.length() >= 44) {
            "Archivo WAV inválido: ${file.name}"
        }

        RandomAccessFile(file, "r").use { raf ->

            require(readAscii(raf, 4) == "RIFF") {
                "No es un archivo RIFF."
            }

            raf.skipBytes(4)

            require(readAscii(raf, 4) == "WAVE") {
                "No es WAV."
            }

            var sampleRate = 0
            var channels = 0
            var bits = 0
            var dataOffset = -1L
            var dataBytes = 0L

            while (raf.filePointer + 8 <= raf.length()) {

                val id = readAscii(raf, 4)

                // Tamaño del bloque WAV como Long sin signo.
                val size = readLe32(raf).toLong() and 0xffffffffL

                val start = raf.filePointer

                when (id) {

                    "fmt " -> {

                        val format = readLe16(raf)
                        channels = readLe16(raf)
                        sampleRate = readLe32(raf)

                        raf.skipBytes(6)

                        bits = readLe16(raf)

                        require(format == 1) {
                            "Solo se admite WAV PCM sin compresión."
                        }
                    }

                    "data" -> {
                        dataOffset = start
                        dataBytes = size
                    }
                }

                val next = start + size + (size and 1L)

                if (next <= raf.length()) {
                    raf.seek(next)
                } else {
                    break
                }

                if (dataOffset >= 0 && sampleRate > 0) break
            }

            require(
                dataOffset >= 0 &&
                sampleRate > 0 &&
                channels > 0
            ) {
                "El WAV no contiene cabecera PCM completa."
            }

            return WavInfo(
                dataOffset,
                dataBytes,
                sampleRate,
                channels,
                bits
            )
        }
    }

    private fun readAscii(
        raf: RandomAccessFile,
        count: Int
    ): String =
        ByteArray(count)
            .also(raf::readFully)
            .toString(Charsets.US_ASCII)

    private fun readLe16(raf: RandomAccessFile): Int =
        raf.readUnsignedByte() or
        (raf.readUnsignedByte() shl 8)

    private fun readLe32(raf: RandomAccessFile): Int =
        raf.readUnsignedByte() or
        (raf.readUnsignedByte() shl 8) or
        (raf.readUnsignedByte() shl 16) or
        (raf.readUnsignedByte() shl 24)
}
