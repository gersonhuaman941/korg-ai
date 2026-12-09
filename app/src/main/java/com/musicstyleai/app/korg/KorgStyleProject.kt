package com.musicstyleai.app.korg

/** Elementos de estilo del Korg PA300 que se construyen en MUSIC STYLE AI. */
enum class KorgStyleSection(val markerPrefix: String, val displayName: String, val bars: Int) {
    INTRO_1("i1", "Intro 1", 4), INTRO_2("i2", "Intro 2", 4), INTRO_3("i3", "Intro 3", 8),
    VARIATION_1("v1", "Variation 1", 2), VARIATION_2("v2", "Variation 2", 2),
    VARIATION_3("v3", "Variation 3", 2), VARIATION_4("v4", "Variation 4", 2),
    FILL_1("f1", "Fill 1", 1), FILL_2("f2", "Fill 2", 1), FILL_3("f3", "Fill 3", 1),
    FILL_4("f4", "Fill 4", 1), BREAK("br", "Break", 1),
    ENDING_1("e1", "Ending 1", 2), ENDING_2("e2", "Ending 2", 4), ENDING_3("e3", "Ending 3", 4)
}

enum class KorgTrack(val label: String, val midiChannel: Int, val program: Int) {
    BASS("Bass", 8, 33),
    DRUM("Drum", 9, 0),
    PERCUSSION("Percussion", 10, 0),
    ACC1("Acc 1 - Piano", 11, 0),
    ACC2("Acc 2 - Guitar", 12, 24),
    ACC3("Acc 3 - Strings", 13, 48),
    ACC4("Acc 4 - Brass", 14, 56),
    ACC5("Acc 5 - Pad", 15, 88)
}

enum class StyleGroove(val label: String) {
    CUMBIA("Cumbia"), SALSA("Salsa"), MERENGUE("Merengue"), HUAYNO("Huayno"), POP("Pop / Balada"), CUSTOM("Personalizado")
}

data class KorgStyleSettings(
    val name: String = "Nuevo estilo AI",
    val tempoBpm: Int = 96,
    val numerator: Int = 4,
    val denominator: Int = 4,
    val groove: StyleGroove = StyleGroove.CUMBIA,
    val energy: Int = 75,
    val rhythmicVariation: Int = 80,
    val bassComplexity: Int = 65,
    val ornamentation: Int = 70
)

/** Nota editable del patrón de un instrumento en una rejilla de 16 pasos por compás. */
data class KorgPatternNote(
    val step: Int,
    val pitch: Int,
    val velocity: Int = 96,
    val durationTicks: Int = 120
) {
    init {
        require(step in 0..15) { "El paso debe estar entre 1 y 16." }
        require(pitch in 0..127) { "La nota MIDI debe estar entre 0 y 127." }
        require(velocity in 1..127) { "La velocidad debe estar entre 1 y 127." }
        require(durationTicks in 1..1920) { "La duración MIDI no es válida." }
    }
}

enum class KorgChordQuality(val label: String) {
    MAJOR("Mayor"), MINOR("Menor"), DOMINANT_7("7"), MINOR_7("m7"), DIMINISHED("Disminuido"), SUS4("Sus4")
}

data class KorgChord(
    val root: Int = 0,
    val quality: KorgChordQuality = KorgChordQuality.MAJOR
) {
    init { require(root in 0..11) { "La raíz del acorde debe estar entre C y B." } }

    val intervals: List<Int> get() = when (quality) {
        KorgChordQuality.MAJOR -> listOf(0, 4, 7)
        KorgChordQuality.MINOR -> listOf(0, 3, 7)
        KorgChordQuality.DOMINANT_7 -> listOf(0, 4, 7, 10)
        KorgChordQuality.MINOR_7 -> listOf(0, 3, 7, 10)
        KorgChordQuality.DIMINISHED -> listOf(0, 3, 6)
        KorgChordQuality.SUS4 -> listOf(0, 5, 7)
    }

    val displayName: String get() {
        val names = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
        val suffix = when (quality) {
            KorgChordQuality.MAJOR -> ""
            KorgChordQuality.MINOR -> "m"
            KorgChordQuality.DOMINANT_7 -> "7"
            KorgChordQuality.MINOR_7 -> "m7"
            KorgChordQuality.DIMINISHED -> "dim"
            KorgChordQuality.SUS4 -> "sus4"
        }
        return names[root] + suffix
    }
}

object KorgChordLabelParser {
    fun parse(label: String): KorgChord? {
        val normalized = label.trim()
        if (normalized.isBlank() || normalized == "N") return null
        val roots = listOf("C#", "D#", "F#", "G#", "A#", "C", "D", "E", "F", "G", "A", "B")
        val rootName = roots.firstOrNull { normalized.startsWith(it) } ?: return null
        val root = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B").indexOf(rootName)
        val quality = when (normalized.drop(rootName.length)) {
            "" -> KorgChordQuality.MAJOR
            "m" -> KorgChordQuality.MINOR
            "7" -> KorgChordQuality.DOMINANT_7
            "m7" -> KorgChordQuality.MINOR_7
            "dim" -> KorgChordQuality.DIMINISHED
            "sus4" -> KorgChordQuality.SUS4
            else -> return null
        }
        return KorgChord(root, quality)
    }
}

object KorgHarmonicTransposer {
    /** Adapta notas de referencia C mayor al acorde activo. Excluir batería y percusión al invocarla. */
    fun transposeFromC(pitch: Int, chord: KorgChord): Int {
        require(pitch in 0..127)
        val relative = Math.floorMod(pitch - 60, 12)
        val mapped = when (relative) {
            0 -> 0
            2 -> 2
            4 -> chord.intervals.getOrElse(1) { 4 }
            5 -> 5
            7 -> chord.intervals.getOrElse(2) { 7 }
            9 -> 9
            10 -> chord.intervals.getOrElse(3) { 10 }
            11 -> chord.intervals.getOrElse(3) { 11 }
            else -> relative
        }
        val octave = Math.floorDiv(pitch - 60, 12)
        return (60 + chord.root + octave * 12 + mapped).coerceIn(0, 127)
    }
}

data class KorgStyleProject(
    val settings: KorgStyleSettings,
    val sections: List<KorgStyleSection> = KorgStyleSection.entries,
    val chordVariationsPerSection: Map<KorgStyleSection, Int> = KorgStyleSection.entries.associateWith {
        if (it.name.startsWith("VARIATION")) 6 else 2
    },
    /** Patrones heredados comunes a todas las secciones; se conservan por compatibilidad interna. */
    val instrumentPatterns: Map<KorgTrack, List<KorgPatternNote>> = emptyMap(),
    /** Patrones editables independientes por sección e instrumento. */
    val sectionInstrumentPatterns: Map<KorgStyleSection, Map<KorgTrack, List<KorgPatternNote>>> = emptyMap(),
    /** Patrones opcionales por sección, número de CV e instrumento; prevalecen sobre los de sección. */
    val chordVariationPatterns: Map<KorgStyleSection, Map<Int, Map<KorgTrack, List<KorgPatternNote>>>> = emptyMap(),
    /** Progresión de acordes por sección y CV; se repite si la sección tiene más compases. */
    val chordProgressions: Map<KorgStyleSection, Map<Int, List<KorgChord>>> = emptyMap()
) {
    init {
        require(sections.isNotEmpty()) { "El estilo debe tener al menos una sección." }
        require(sections.distinct().size == sections.size) { "Hay secciones duplicadas." }
        require(sections.all { (chordVariationsPerSection[it] ?: 0) in 1..6 }) {
            "Cada sección debe tener entre 1 y 6 Chord Variations."
        }
        require(chordVariationCount <= MAX_CHORD_VARIATIONS) {
            "Korg admite un máximo de $MAX_CHORD_VARIATIONS posiciones de Chord Variation; el proyecto tiene $chordVariationCount."
        }
        require(instrumentPatterns.values.all { it.size <= 16 }) {
            "Cada instrumento admite hasta 16 pasos por patrón en esta versión."
        }
        require(instrumentPatterns.values.all { notes -> notes.map { it.step }.distinct().size == notes.size }) {
            "No puede haber dos notas en el mismo paso de un instrumento."
        }
        instrumentPatterns.values.flatten().forEach { note ->
            require(note.step in 0..15 && note.pitch in 0..127 && note.velocity in 1..127)
        }
        require(sectionInstrumentPatterns.keys.all { it in sections }) {
            "Hay patrones asignados a secciones que no forman parte del estilo."
        }
        sectionInstrumentPatterns.values.forEach { tracks ->
            validatePatterns(tracks, "sección")
        }
        require(chordVariationPatterns.keys.all { it in sections }) {
            "Hay patrones CV asignados a secciones que no forman parte del estilo."
        }
        chordVariationPatterns.forEach { (section, cvPatterns) ->
            val cvCount = chordVariationsPerSection[section] ?: 0
            require(cvPatterns.keys.all { it in 1..cvCount }) {
                "Hay patrones asignados a una Chord Variation inexistente."
            }
            cvPatterns.values.forEach { tracks -> validatePatterns(tracks, "Chord Variation") }
        }
        require(chordProgressions.keys.all { it in sections }) {
            "Hay progresiones asignadas a secciones que no forman parte del estilo."
        }
        chordProgressions.forEach { (section, cvProgressions) ->
            val cvCount = chordVariationsPerSection[section] ?: 0
            require(cvProgressions.keys.all { it in 1..cvCount }) {
                "Hay progresiones asignadas a una Chord Variation inexistente."
            }
            cvProgressions.values.forEach { progression ->
                require(progression.size in 1..8) { "La progresión debe tener entre 1 y 8 acordes." }
            }
        }
    }

    private fun validatePatterns(tracks: Map<KorgTrack, List<KorgPatternNote>>, scope: String) {
        require(tracks.values.all { it.size <= 16 }) {
            "Cada instrumento admite hasta 16 pasos por $scope."
        }
        require(tracks.values.all { notes -> notes.map { it.step }.distinct().size == notes.size }) {
            "No puede haber dos notas en el mismo paso de una pista y $scope."
        }
        tracks.values.flatten().forEach { note ->
            require(note.step in 0..15 && note.pitch in 0..127 && note.velocity in 1..127)
        }
    }

    val chordVariationCount: Int get() = sections.sumOf { chordVariationsPerSection[it] ?: 0 }

    companion object {
        const val MAX_CHORD_VARIATIONS = 46
    }
}
