package com.musicstyleai.app.midi

/** Patrón de batería de 1 a 16 compases en 4/4, con 16 pasos por compás. */
data class DrumPattern(
    val tempoBpm: Int = 100,
    val kick: List<Boolean> = List(16) { it in listOf(0, 8) },
    val snare: List<Boolean> = List(16) { it in listOf(4, 12) },
    val closedHat: List<Boolean> = List(16) { it % 2 == 0 }
) {
    init {
        require(tempoBpm in 40..240) { "El tempo debe estar entre 40 y 240 BPM." }
        require(kick.isNotEmpty() && kick.size % 16 == 0 && kick.size <= 256 && snare.size == kick.size && closedHat.size == kick.size) {
            "Cada instrumento debe tener el mismo número de pasos, entre 1 y 16 compases."
        }
    }

    fun withStep(instrument: DrumInstrument, step: Int, enabled: Boolean): DrumPattern {
        require(step in kick.indices)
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
