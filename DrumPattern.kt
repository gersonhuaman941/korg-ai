package com.musicstyleai.app.midi

/** Patrón de batería de un compás en 4/4, dividido en 16 pasos. */
data class DrumPattern(
    val tempoBpm: Int = 100,
    val kick: List<Boolean> = List(16) { it in listOf(0, 8) },
    val snare: List<Boolean> = List(16) { it in listOf(4, 12) },
    val closedHat: List<Boolean> = List(16) { it % 2 == 0 }
) {
    init {
        require(tempoBpm in 40..240) { "El tempo debe estar entre 40 y 240 BPM." }
        require(kick.size == 16 && snare.size == 16 && closedHat.size == 16) {
            "Cada instrumento debe tener exactamente 16 pasos."
        }
    }

    fun withStep(instrument: DrumInstrument, step: Int, enabled: Boolean): DrumPattern {
        require(step in 0..15)
        return when (instrument) {
            DrumInstrument.KICK -> copy(kick = kick.toMutableList().also { it[step] = enabled })
            DrumInstrument.SNARE -> copy(snare = snare.toMutableList().also { it[step] = enabled })
            DrumInstrument.CLOSED_HAT -> copy(closedHat = closedHat.toMutableList().also { it[step] = enabled })
        }
    }
}

enum class DrumInstrument(val label: String, val midiNote: Int) {
    KICK("Bombo", 36),
    SNARE("Caja", 38),
    CLOSED_HAT("Charles cerrado", 42)
}
