package com.musicstyleai.app.audio

import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Exporta bandas de frecuencia mono de referencia.
 *
 * IMPORTANTE: low/mid/high NO son stems de instrumentos. Bajo, bombo, guitarra,
 * voz y piano comparten frecuencias; la separación instrumental real requiere
 * un modelo de source separation. Estas bandas sirven para inspección preliminar.
 */
object ReferenceBandExporter {
    enum class Band(val fileSuffix: String, val label: String) {
        LOW("banda_baja", "Banda baja"),
        MID("banda_media", "Banda media"),
        HIGH("banda_alta", "Banda alta")
    }

    fun exportWav(samples: FloatArray, sampleRate: Int, band: Band): ByteArray {
        require(sampleRate in 8_000..192_000) { "Frecuencia de muestreo no válida." }
        require(samples.isNotEmpty()) { "No hay audio de referencia para exportar." }
        val lowCut = 180.0
        val highCut = 2_500.0
        val alphaLow = 1.0 - exp(-2.0 * PI * lowCut / sampleRate)
        val alphaHigh = 1.0 - exp(-2.0 * PI * highCut / sampleRate)
        var lowState = 0.0
        var highState = 0.0
        val pcm = ByteArray(samples.size * 2)
        var out = 0
        for (sample in samples) {
            val x = sample.toDouble().coerceIn(-1.0, 1.0)
            lowState += alphaLow * (x - lowState)
            highState += alphaHigh * (x - highState)
            val value = when (band) {
                Band.LOW -> lowState
                Band.MID -> highState - lowState
                Band.HIGH -> x - highState
            }.coerceIn(-1.0, 1.0)
            val short = (value * 32767.0).roundToInt().coerceIn(-32768, 32767).toShort()
            pcm[out++] = (short.toInt() and 0xff).toByte()
            pcm[out++] = ((short.toInt() shr 8) and 0xff).toByte()
        }
        return wavHeader(pcm.size, sampleRate) + pcm
    }

    private fun wavHeader(dataSize: Int, sampleRate: Int): ByteArray {
        val channels = 1
        val bits = 16
        val byteRate = sampleRate * channels * bits / 8
        val blockAlign = channels * bits / 8
        val out = ByteArrayOutputStream(44)
        fun ascii(value: String) = out.write(value.toByteArray(Charsets.US_ASCII))
        fun le16(value: Int) { out.write(value and 0xff); out.write((value shr 8) and 0xff) }
        fun le32(value: Int) {
            out.write(value and 0xff); out.write((value shr 8) and 0xff)
            out.write((value shr 16) and 0xff); out.write((value shr 24) and 0xff)
        }
        ascii("RIFF"); le32(36 + dataSize); ascii("WAVE")
        ascii("fmt "); le32(16); le16(1); le16(channels)
        le32(sampleRate); le32(byteRate); le16(blockAlign); le16(bits)
        ascii("data"); le32(dataSize)
        return out.toByteArray()
    }
}
