package com.musicstyleai.app.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Exploratory harmonic analysis from mono PCM at 11,025 Hz.
 * Uses windowed FFT chroma and major/minor triad templates. Results are suggestions,
 * not a certified transcription; bass-heavy mixes, inversions and extensions can confuse it.
 */
object HarmonicAnalyzer {
    private const val SAMPLE_RATE = 11_025
    private const val FFT_SIZE = 4096
    private const val HOP = 11_025 // one estimate per second
    private val pitchNames = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    private val majorProfile = doubleArrayOf(6.35, 2.23, 3.48, 2.33, 4.38, 4.09, 2.52, 5.19, 2.39, 3.66, 2.29, 2.88)
    private val minorProfile = doubleArrayOf(6.33, 2.68, 3.52, 5.38, 2.60, 3.53, 2.54, 4.75, 3.98, 2.69, 3.34, 3.17)

    data class ChordPoint(val timeSeconds: Double, val chord: String, val confidence: Double)
    data class Result(val key: String?, val keyConfidence: Double, val chords: List<ChordPoint>)

    fun analyze(samples: FloatArray): Result {
        if (samples.size < SAMPLE_RATE * 8) return Result(null, 0.0, emptyList())
        val chromaFrames = mutableListOf<DoubleArray>()
        var start = 0
        while (start + FFT_SIZE <= samples.size) {
            val re = DoubleArray(FFT_SIZE)
            val im = DoubleArray(FFT_SIZE)
            for (i in 0 until FFT_SIZE) {
                val window = 0.5 - 0.5 * cos(2.0 * PI * i / (FFT_SIZE - 1))
                re[i] = samples[start + i].toDouble() * window
            }
            fft(re, im)
            val chroma = DoubleArray(12)
            for (bin in 2 until FFT_SIZE / 2) {
                val hz = bin.toDouble() * SAMPLE_RATE / FFT_SIZE
                if (hz !in 65.0..1_400.0) continue
                val midi = (69.0 + 12.0 * ln(hz / 440.0) / ln(2.0)).roundToInt()
                val pitchClass = ((midi % 12) + 12) % 12
                val magnitude = sqrt(re[bin] * re[bin] + im[bin] * im[bin])
                // Mildly reduce dominance of very high partials.
                chroma[pitchClass] += magnitude / sqrt(hz)
            }
            val norm = chroma.sum().coerceAtLeast(1e-12)
            for (i in chroma.indices) chroma[i] /= norm
            chromaFrames += chroma
            start += HOP
        }
        if (chromaFrames.isEmpty()) return Result(null, 0.0, emptyList())

        val average = DoubleArray(12)
        chromaFrames.forEach { frame -> for (i in 0..11) average[i] += frame[i] }
        for (i in 0..11) average[i] = average[i] / chromaFrames.size.toDouble()
        val keyScores = mutableListOf<Triple<Double, String, String>>()
        for (mode in listOf("major", "minor")) {
            val profile = if (mode == "major") majorProfile else minorProfile
            for (root in 0..11) {
                val rotated = DoubleArray(12) { profile[(it - root + 12) % 12] }
                keyScores += Triple(correlation(average, rotated), pitchNames[root], mode)
            }
        }
        val rankedKeys = keyScores.sortedByDescending { it.first }
        val bestKey = rankedKeys.first()
        val keyConfidence = ((bestKey.first - rankedKeys.getOrNull(1)!!.first).coerceAtLeast(0.0) * 2.0).coerceIn(0.0, 1.0)

        val chords = chromaFrames.mapIndexed { index, frame ->
            var bestScore = Double.NEGATIVE_INFINITY
            var bestName = "N"
            for (root in 0..11) {
                for (minor in listOf(false, true)) {
                    val template = DoubleArray(12)
                    template[root] = 1.0
                    template[(root + if (minor) 3 else 4) % 12] = 0.85
                    template[(root + 7) % 12] = 0.9
                    val score = correlation(frame, template)
                    if (score > bestScore) {
                        bestScore = score
                        bestName = pitchNames[root] + if (minor) "m" else ""
                    }
                }
            }
            ChordPoint(index.toDouble(), bestName, bestScore.coerceIn(0.0, 1.0))
        }
        return Result("${bestKey.second} ${if (bestKey.third == "major") "mayor" else "menor"}", keyConfidence, smoothChords(chords))
    }

    private fun smoothChords(points: List<ChordPoint>): List<ChordPoint> {
        if (points.isEmpty()) return points
        val result = mutableListOf<ChordPoint>()
        var current = points.first()
        var count = 1
        for (i in 1 until points.size) {
            val p = points[i]
            if (p.chord == current.chord) count++ else {
                if (count >= 2 || result.isEmpty()) result += current
                current = p
                count = 1
            }
        }
        if (count >= 2 || result.isEmpty()) result += current
        return result
    }

    private fun correlation(a: DoubleArray, b: DoubleArray): Double {
        val am = a.average(); val bm = b.average()
        var xy = 0.0; var xx = 0.0; var yy = 0.0
        for (i in a.indices) {
            val x = a[i] - am; val y = b[i] - bm
            xy += x * y; xx += x * x; yy += y * y
        }
        return xy / sqrt(max(xx * yy, 1e-15))
    }

    private fun fft(real: DoubleArray, imag: DoubleArray) {
        val n = real.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
            j = j xor bit
            if (i < j) {
                val tr = real[i]; real[i] = real[j]; real[j] = tr
                val ti = imag[i]; imag[i] = imag[j]; imag[j] = ti
            }
        }
        var length = 2
        while (length <= n) {
            val angle = -2.0 * PI / length
            val wLenR = cos(angle); val wLenI = sin(angle)
            var base = 0
            while (base < n) {
                var wr = 1.0; var wi = 0.0
                for (k in 0 until length / 2) {
                    val even = base + k; val odd = even + length / 2
                    val tr = wr * real[odd] - wi * imag[odd]
                    val ti = wr * imag[odd] + wi * real[odd]
                    real[odd] = real[even] - tr; imag[odd] = imag[even] - ti
                    real[even] += tr; imag[even] += ti
                    val nextWr = wr * wLenR - wi * wLenI
                    wi = wr * wLenI + wi * wLenR; wr = nextWr
                }
                base += length
            }
            length = length shl 1
        }
    }
}
