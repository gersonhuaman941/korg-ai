package com.musicstyleai.app.audio

import kotlin.math.max
import kotlin.math.sqrt

/**
 * Segmentación preliminar de una canción en bloques de compases.
 *
 * No pretende identificar verso/coro con certeza: usa BPM estimado, compás 4/4
 * supuesto y energía RMS de la envolvente de 10 ms. Los límites se pueden corregir
 * manualmente antes de alimentar el generador de estilos.
 */
object SongStructureAnalyzer {
    enum class EnergyLevel { LOW, MEDIUM, HIGH }

    data class Block(
        val index: Int,
        val startSeconds: Double,
        val endSeconds: Double,
        val startBar: Int,
        val endBar: Int,
        val averageEnergy: Double,
        val relativeEnergy: Double,
        val energyLevel: EnergyLevel
    )

    data class Result(
        val assumedTimeSignature: String,
        val bpmUsed: Int,
        val barsPerBlock: Int,
        val estimatedBarCount: Int,
        val blocks: List<Block>,
        val notes: List<String>
    )

    /**
     * @param envelope energía media por frame de 10 ms (100 frames/segundo).
     * @param bpm tempo confirmado o estimado. Se rechazan valores fuera de rango.
     */
    fun analyze(
        envelope: List<Double>,
        bpm: Int,
        barsPerBlock: Int = 4,
        beatsPerBar: Int = 4
    ): Result {
        require(bpm in 40..240) { "El BPM debe estar entre 40 y 240." }
        require(barsPerBlock in 1..16) { "Los bloques deben tener entre 1 y 16 compases." }
        require(beatsPerBar in 2..12) { "El numerador del compás no es válido." }
        if (envelope.isEmpty()) {
            return Result("4/$beatsPerBar", bpm, barsPerBlock, 0, emptyList(),
                listOf("No hay envolvente de audio para segmentar."))
        }

        val safe = envelope.map { if (it.isFinite()) it.coerceAtLeast(0.0) else 0.0 }
        val barSeconds = beatsPerBar * 60.0 / bpm
        val blockSeconds = barSeconds * barsPerBlock
        val duration = safe.size / 100.0
        val totalBars = (duration / barSeconds).toInt().coerceAtLeast(1)
        val totalBlocks = (duration / blockSeconds).toInt() +
            if (duration % blockSeconds > 0.001) 1 else 0

        val raw = (0 until totalBlocks).map { blockIndex ->
            val start = blockIndex * blockSeconds
            val end = minOf(duration, start + blockSeconds)
            val from = (start * 100).toInt().coerceIn(0, safe.size)
            val to = (end * 100).toInt().coerceIn(from, safe.size)
            val values = safe.subList(from, to)
            val rms = if (values.isEmpty()) 0.0 else sqrt(values.sumOf { it * it } / values.size)
            Triple(start, end, rms)
        }

        val maxEnergy = max(raw.maxOfOrNull { it.third } ?: 0.0, 1e-9)
        val normalized = raw.map { it.third / maxEnergy }
        val sorted = normalized.sorted()
        val lowCut = sorted.getOrNull((sorted.size * 0.33).toInt()) ?: 0.33
        val highCut = sorted.getOrNull((sorted.size * 0.67).toInt()) ?: 0.67

        val blocks = raw.mapIndexed { i, entry ->
            val relative = normalized[i]
            val level = when {
                relative <= lowCut -> EnergyLevel.LOW
                relative >= highCut -> EnergyLevel.HIGH
                else -> EnergyLevel.MEDIUM
            }
            val startBar = (entry.first / barSeconds).toInt() + 1
            val endBar = ((entry.second / barSeconds).toInt()).coerceAtLeast(startBar)
            Block(
                index = i + 1,
                startSeconds = entry.first,
                endSeconds = entry.second,
                startBar = startBar,
                endBar = endBar,
                averageEnergy = entry.third,
                relativeEnergy = relative,
                energyLevel = level
            )
        }

        return Result(
            assumedTimeSignature = "$beatsPerBar/4",
            bpmUsed = bpm,
            barsPerBlock = barsPerBlock,
            estimatedBarCount = totalBars,
            blocks = blocks,
            notes = buildList {
                add("Segmentación preliminar por energía en bloques de $barsPerBlock compases.")
                add("Se supone compás $beatsPerBar/4 y el BPM indicado; confirma el primer tiempo y los límites escuchando el audio.")
                add("Los niveles de energía no identifican por sí solos verso, coro, puente ni instrumentos.")
            }
        )
    }
}
