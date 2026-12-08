package com.musicstyleai.app.audio

import kotlin.math.sqrt

/** Estimador autocorrelativo para una envolvente de energía muestreada a 100 Hz. */
object TempoEstimator {
    fun estimate(energy: List<Double>): Pair<Int?, Double> {
        if (energy.size < 800) return null to 0.0
        val novelty = DoubleArray(energy.size) { i ->
            if (i == 0) 0.0 else (energy[i] - energy[i - 1]).coerceAtLeast(0.0)
        }
        val mean = novelty.average()
        for (i in novelty.indices) novelty[i] -= mean
        val scores = (33..100).map { lag ->
            var xy = 0.0
            var xx = 0.0
            var yy = 0.0
            for (i in lag until novelty.size) {
                val a = novelty[i]
                val b = novelty[i - lag]
                xy += a * b
                xx += a * a
                yy += b * b
            }
            lag to (xy / sqrt((xx * yy).coerceAtLeast(1e-12)))
        }.sortedByDescending { it.second }
        val best = scores.firstOrNull() ?: return null to 0.0
        val bpm = (6000.0 / best.first).toInt().coerceIn(60, 181)
        return bpm to best.second.coerceIn(0.0, 1.0)
    }
}
