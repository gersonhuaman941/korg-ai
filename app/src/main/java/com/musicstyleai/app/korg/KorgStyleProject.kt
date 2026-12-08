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
    ACC5("Acc 5 - Pad", 15, 88);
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

data class KorgStyleProject(
    val settings: KorgStyleSettings,
    val sections: List<KorgStyleSection> = KorgStyleSection.entries,
    val chordVariationsPerSection: Map<KorgStyleSection, Int> = KorgStyleSection.entries.associateWith {
        if (it.name.startsWith("VARIATION")) 6 else 2
    }
) {
    val chordVariationCount: Int get() = chordVariationsPerSection.values.sum()
}
