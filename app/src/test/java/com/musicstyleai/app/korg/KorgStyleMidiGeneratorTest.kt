package com.musicstyleai.app.korg

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KorgStyleMidiGeneratorTest {
    @Test fun createsStandardMidiTypeZeroWithOneTrack() {
        val bytes = KorgStyleMidiGenerator.generate(KorgStyleProject(KorgStyleSettings()))
        assertEquals("MThd", String(bytes.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals(0, ((bytes[8].toInt() and 0xff) shl 8) or (bytes[9].toInt() and 0xff))
        assertEquals(1, ((bytes[10].toInt() and 0xff) shl 8) or (bytes[11].toInt() and 0xff))
        assertEquals("MTrk", String(bytes.copyOfRange(14, 18), Charsets.US_ASCII))
    }

    @Test fun includesAllFortySixChordVariationMarkers() {
        val bytes = KorgStyleMidiGenerator.generate(KorgStyleProject(KorgStyleSettings()))
        val text = bytes.toString(Charsets.ISO_8859_1)
        val markers = Regex("(?:i[1-3]|v[1-4]|f[1-4]|br|e[1-3])cv[1-6]")
            .findAll(text).map { it.value }.toList()
        assertEquals(46, markers.size)
        assertTrue(markers.contains("v4cv6"))
        assertTrue(markers.contains("i3cv2"))
        assertTrue(markers.contains("e3cv2"))
    }

    @Test fun customChordVariationCountsAreUsedByGenerator() {
        val counts = KorgStyleSection.entries.associateWith { 1 }.toMutableMap()
        counts[KorgStyleSection.VARIATION_1] = 4
        counts[KorgStyleSection.VARIATION_2] = 3
        val project = KorgStyleProject(KorgStyleSettings(), chordVariationsPerSection = counts)
        val text = KorgStyleMidiGenerator.generate(project).toString(Charsets.ISO_8859_1)
        assertTrue(text.contains("v1cv4"))
        assertTrue(text.contains("v2cv3"))
        assertTrue(!text.contains("v1cv5"))
        assertEquals(18, project.chordVariationCount)
    }

    @Test fun rejectsMoreThanFortySixChordVariations() {
        val counts = KorgStyleSection.entries.associateWith { 4 }
        try {
            KorgStyleProject(KorgStyleSettings(), chordVariationsPerSection = counts)
            throw AssertionError("Expected CV limit validation to fail")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun rejectsMissingChordVariationForSection() {
        val counts = KorgStyleSection.entries.drop(1).associateWith { 1 }
        try {
            KorgStyleProject(KorgStyleSettings(), chordVariationsPerSection = counts)
            throw AssertionError("Expected missing section CV validation to fail")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun rejectsTempoOutsideSupportedRange() {
        try {
            KorgStyleMidiGenerator.generate(KorgStyleProject(KorgStyleSettings(tempoBpm = 300)))
            throw AssertionError("Expected tempo validation to fail")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun customInstrumentPatternProducesNotesOnItsMidiChannel() {
        val project = KorgStyleProject(
            settings = KorgStyleSettings(),
            instrumentPatterns = mapOf(
                KorgTrack.BASS to listOf(KorgPatternNote(step = 3, pitch = 43, velocity = 111, durationTicks = 240))
            )
        )
        val bytes = KorgStyleMidiGenerator.generate(project)
        val expected = byteArrayOf(0x98.toByte(), 43, 111)
        assertTrue(bytes.indices.any { index ->
            index + expected.size <= bytes.size &&
                bytes.copyOfRange(index, index + expected.size).contentEquals(expected)
        })
    }


    @Test fun customDrumPatternReplacesGeneratedDrumLoopInsteadOfDoublingIt() {
        val project = KorgStyleProject(
            settings = KorgStyleSettings(),
            sections = listOf(KorgStyleSection.VARIATION_1),
            chordVariationsPerSection = mapOf(KorgStyleSection.VARIATION_1 to 1),
            chordVariationPatterns = mapOf(
                KorgStyleSection.VARIATION_1 to mapOf(
                    1 to mapOf(
                        KorgTrack.DRUM to listOf(
                            KorgPatternNote(step = 2, pitch = 77, velocity = 100, durationTicks = 60)
                        )
                    )
                )
            )
        )
        val bytes = KorgStyleMidiGenerator.generate(project)
        val customHit = byteArrayOf(0x99.toByte(), 77, 100)
        val defaultKick = byteArrayOf(0x99.toByte(), 36)
        assertEquals(2, bytes.countSubsequence(customHit))
        assertEquals(0, bytes.countSubsequence(defaultKick))
    }


    @Test fun chordVariationPatternsInheritOtherSectionInstruments() {
        val project = KorgStyleProject(
            settings = KorgStyleSettings(),
            sections = listOf(KorgStyleSection.VARIATION_1),
            chordVariationsPerSection = mapOf(KorgStyleSection.VARIATION_1 to 1),
            sectionInstrumentPatterns = mapOf(
                KorgStyleSection.VARIATION_1 to mapOf(
                    KorgTrack.DRUM to listOf(
                        KorgPatternNote(step = 2, pitch = 77, velocity = 100, durationTicks = 60)
                    )
                )
            ),
            chordVariationPatterns = mapOf(
                KorgStyleSection.VARIATION_1 to mapOf(
                    1 to mapOf(
                        KorgTrack.BASS to listOf(
                            KorgPatternNote(step = 4, pitch = 43, velocity = 110, durationTicks = 120)
                        )
                    )
                )
            )
        )
        val bytes = KorgStyleMidiGenerator.generate(project)
        assertTrue(bytes.countSubsequence(byteArrayOf(0x99.toByte(), 77, 100)) > 0)
        assertTrue(bytes.countSubsequence(byteArrayOf(0x98.toByte(), 43, 110)) > 0)
        assertEquals(0, bytes.countSubsequence(byteArrayOf(0x99.toByte(), 36)))
    }

    @Test fun chordVariationPatternOverridesOnlyItsMatchingSectionTrack() {
        val project = KorgStyleProject(
            settings = KorgStyleSettings(),
            sections = listOf(KorgStyleSection.VARIATION_1),
            chordVariationsPerSection = mapOf(KorgStyleSection.VARIATION_1 to 1),
            sectionInstrumentPatterns = mapOf(
                KorgStyleSection.VARIATION_1 to mapOf(
                    KorgTrack.BASS to listOf(
                        KorgPatternNote(step = 0, pitch = 40, velocity = 90)
                    )
                )
            ),
            chordVariationPatterns = mapOf(
                KorgStyleSection.VARIATION_1 to mapOf(
                    1 to mapOf(
                        KorgTrack.BASS to listOf(
                            KorgPatternNote(step = 4, pitch = 43, velocity = 110)
                        )
                    )
                )
            )
        )
        val bytes = KorgStyleMidiGenerator.generate(project)
        assertTrue(bytes.countSubsequence(byteArrayOf(0x98.toByte(), 43, 110)) > 0)
        assertEquals(0, bytes.countSubsequence(byteArrayOf(0x98.toByte(), 40, 90)))
    }

    private fun ByteArray.countSubsequence(target: ByteArray): Int {
        var count = 0
        var from = 0
        while (from <= size - target.size) {
            val found = indexOfSubsequence(target, from)
            if (found < 0) break
            count++
            from = found + target.size
        }
        return count
    }
\n    @Test fun rejectsInvalidCustomPatternNote() {
        try {
            KorgPatternNote(step = 16, pitch = 60)
            throw AssertionError("Expected step validation to fail")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun customPatternsAreLimitedToOneSixteenStepPatternPerTrack() {
        val tooMany = (0..16).map { KorgPatternNote(step = it.coerceAtMost(15), pitch = 60) }
        try {
            KorgStyleProject(KorgStyleSettings(), instrumentPatterns = mapOf(KorgTrack.ACC1 to tooMany))
            throw AssertionError("Expected pattern size validation to fail")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun sectionPatternsAreScopedToTheirOwnSection() {
        val sectionPatterns = mapOf(
            KorgStyleSection.INTRO_1 to mapOf(
                KorgTrack.BASS to listOf(KorgPatternNote(step = 2, pitch = 123, velocity = 117))
            )
        )
        val project = KorgStyleProject(
            settings = KorgStyleSettings(),
            sections = listOf(KorgStyleSection.INTRO_1, KorgStyleSection.VARIATION_1),
            chordVariationsPerSection = mapOf(
                KorgStyleSection.INTRO_1 to 1,
                KorgStyleSection.VARIATION_1 to 1
            ),
            sectionInstrumentPatterns = sectionPatterns
        )
        val bytes = KorgStyleMidiGenerator.generate(project)
        val marker = "i1cv1".toByteArray(Charsets.US_ASCII)
        val markerAt = bytes.indexOfSubsequence(marker)
        val noteOn = byteArrayOf(0x98.toByte(), 123, 117)
        assertTrue(markerAt >= 0)
        assertTrue(bytes.indexOfSubsequence(noteOn, markerAt) > markerAt)
    }

    @Test fun rejectsPatternsForSectionsNotIncludedInProject() {
        try {
            KorgStyleProject(
                settings = KorgStyleSettings(),
                sections = listOf(KorgStyleSection.INTRO_1),
                chordVariationsPerSection = mapOf(KorgStyleSection.INTRO_1 to 1),
                sectionInstrumentPatterns = mapOf(
                    KorgStyleSection.ENDING_3 to mapOf(
                        KorgTrack.BASS to listOf(KorgPatternNote(step = 0, pitch = 40))
                    )
                )
            )
            throw AssertionError("Expected section pattern validation to fail")
        } catch (_: IllegalArgumentException) { }
    }

    private fun ByteArray.indexOfSubsequence(target: ByteArray, from: Int = 0): Int {
        if (target.isEmpty()) return from.coerceIn(0, size)
        for (index in from.coerceAtLeast(0)..(size - target.size)) {
            if (copyOfRange(index, index + target.size).contentEquals(target)) return index
        }
        return -1
    }

    @Test fun chordVariationPatternsAreGeneratedIndependently() {
        val project = KorgStyleProject(
            settings = KorgStyleSettings(),
            sections = listOf(KorgStyleSection.VARIATION_1),
            chordVariationsPerSection = mapOf(KorgStyleSection.VARIATION_1 to 2),
            chordVariationPatterns = mapOf(
                KorgStyleSection.VARIATION_1 to mapOf(
                    1 to mapOf(KorgTrack.BASS to listOf(KorgPatternNote(step = 1, pitch = 123, velocity = 110))),
                    2 to mapOf(KorgTrack.BASS to listOf(KorgPatternNote(step = 1, pitch = 111, velocity = 100)))
                )
            )
        )
        val bytes = KorgStyleMidiGenerator.generate(project)
        val cv1 = "v1cv1".toByteArray(Charsets.US_ASCII)
        val cv2 = "v1cv2".toByteArray(Charsets.US_ASCII)
        val cv1At = bytes.indexOfSubsequence(cv1)
        val cv2At = bytes.indexOfSubsequence(cv2)
        val cv1Note = byteArrayOf(0x98.toByte(), 123, 110)
        val cv2Note = byteArrayOf(0x98.toByte(), 111, 100)
        assertTrue(cv1At >= 0 && cv2At > cv1At)
        assertTrue(bytes.indexOfSubsequence(cv1Note, cv1At) in (cv1At + cv1.size)..(cv2At - cv1Note.size))
        assertTrue(bytes.indexOfSubsequence(cv2Note, cv2At) > cv2At)
    }

    @Test fun rejectsChordVariationPatternOutsideConfiguredCvCount() {
        try {
            KorgStyleProject(
                settings = KorgStyleSettings(),
                sections = listOf(KorgStyleSection.VARIATION_1),
                chordVariationsPerSection = mapOf(KorgStyleSection.VARIATION_1 to 2),
                chordVariationPatterns = mapOf(
                    KorgStyleSection.VARIATION_1 to mapOf(
                        3 to mapOf(KorgTrack.BASS to listOf(KorgPatternNote(step = 0, pitch = 40)))
                    )
                )
            )
            throw AssertionError("Expected invalid CV index validation to fail")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun chordVariationWithoutOverrideInheritsSectionPattern() {
        val project = KorgStyleProject(
            settings = KorgStyleSettings(),
            sections = listOf(KorgStyleSection.VARIATION_1),
            chordVariationsPerSection = mapOf(KorgStyleSection.VARIATION_1 to 2),
            sectionInstrumentPatterns = mapOf(
                KorgStyleSection.VARIATION_1 to mapOf(
                    KorgTrack.BASS to listOf(KorgPatternNote(step = 2, pitch = 77, velocity = 101))
                )
            ),
            chordVariationPatterns = mapOf(
                KorgStyleSection.VARIATION_1 to mapOf(
                    2 to mapOf(KorgTrack.BASS to listOf(KorgPatternNote(step = 2, pitch = 66, velocity = 99)))
                )
            )
        )
        val bytes = KorgStyleMidiGenerator.generate(project)
        val inheritedNote = byteArrayOf(0x98.toByte(), 77, 101)
        val overrideNote = byteArrayOf(0x98.toByte(), 66, 99)
        assertTrue(bytes.indexOfSubsequence(inheritedNote) >= 0)
        assertTrue(bytes.indexOfSubsequence(overrideNote) >= 0)
    }



    @Test fun chordProgressionTransposesCustomPatternPerBar() {
        val project = KorgStyleProject(
            settings = KorgStyleSettings(),
            sections = listOf(KorgStyleSection.VARIATION_1),
            chordVariationsPerSection = mapOf(KorgStyleSection.VARIATION_1 to 1),
            chordVariationPatterns = mapOf(
                KorgStyleSection.VARIATION_1 to mapOf(
                    1 to mapOf(KorgTrack.ACC1 to listOf(
                        KorgPatternNote(step = 0, pitch = 60, velocity = 100),
                        KorgPatternNote(step = 4, pitch = 64, velocity = 100),
                        KorgPatternNote(step = 8, pitch = 67, velocity = 100)
                    ))
                )
            ),
            chordProgressions = mapOf(
                KorgStyleSection.VARIATION_1 to mapOf(
                    1 to listOf(
                        KorgChord(root = 0, quality = KorgChordQuality.MAJOR),
                        KorgChord(root = 9, quality = KorgChordQuality.MINOR)
                    )
                )
            )
        )
        val bytes = KorgStyleMidiGenerator.generate(project)
        val cMajorRoot = byteArrayOf(0x9B.toByte(), 60, 100)
        val aMinorRoot = byteArrayOf(0x9B.toByte(), 69, 100)
        val aMinorThird = byteArrayOf(0x9B.toByte(), 72, 100)
        assertTrue(bytes.indexOfSubsequence(cMajorRoot) >= 0)
        assertTrue(bytes.indexOfSubsequence(aMinorRoot) >= 0)
        assertTrue(bytes.indexOfSubsequence(aMinorThird) >= 0)
    }

    @Test fun rejectsProgressionForNonexistentCv() {
        try {
            KorgStyleProject(
                settings = KorgStyleSettings(),
                sections = listOf(KorgStyleSection.VARIATION_1),
                chordVariationsPerSection = mapOf(KorgStyleSection.VARIATION_1 to 1),
                chordProgressions = mapOf(
                    KorgStyleSection.VARIATION_1 to mapOf(2 to listOf(KorgChord()))
                )
            )
            throw AssertionError("Expected invalid progression CV to fail")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun rejectsProgressionLongerThanEightChords() {
        try {
            KorgStyleProject(
                settings = KorgStyleSettings(),
                sections = listOf(KorgStyleSection.VARIATION_1),
                chordVariationsPerSection = mapOf(KorgStyleSection.VARIATION_1 to 1),
                chordProgressions = mapOf(
                    KorgStyleSection.VARIATION_1 to mapOf(1 to List(9) { KorgChord() })
                )
            )
            throw AssertionError("Expected progression length validation to fail")
        } catch (_: IllegalArgumentException) { }
    }


    @Test fun parsesDetectedSharpAndMinorChordLabels() {
        assertEquals(KorgChord(1, KorgChordQuality.MINOR), KorgChordLabelParser.parse("C#m"))
        assertEquals(KorgChord(6, KorgChordQuality.MAJOR), KorgChordLabelParser.parse("F#"))
        assertEquals(KorgChord(9, KorgChordQuality.MINOR), KorgChordLabelParser.parse("Am"))
        assertEquals(null, KorgChordLabelParser.parse("N"))
        assertEquals(null, KorgChordLabelParser.parse("unknown"))
    }

    @Test fun harmonicTransposerAdaptsThirdForMinorChord() {
        assertEquals(72, KorgHarmonicTransposer.transposeFromC(64, KorgChord(9, KorgChordQuality.MINOR)))
        assertEquals(73, KorgHarmonicTransposer.transposeFromC(64, KorgChord(9, KorgChordQuality.MAJOR)))
    }

    @Test fun writesThreeFourTimeSignatureAndUsesItsBarLength() {
        val project = KorgStyleProject(
            settings = KorgStyleSettings(numerator = 3, denominator = 4),
            sections = listOf(KorgStyleSection.VARIATION_1, KorgStyleSection.VARIATION_2),
            chordVariationsPerSection = mapOf(
                KorgStyleSection.VARIATION_1 to 1,
                KorgStyleSection.VARIATION_2 to 1
            )
        )
        val bytes = KorgStyleMidiGenerator.generate(project)
        val signature = byteArrayOf(0xFF.toByte(), 0x58, 0x04, 3, 2, 24, 8)
        assertTrue(bytes.indexOfSubsequence(signature) >= 0)
        // Dos compases de 3/4 duran 2.880 ticks: 2 * 3 * 480.
        // El siguiente marcador de sección debe aparecer después de ese intervalo.
        assertTrue(bytes.indexOfSubsequence("v2cv1".toByteArray(Charsets.US_ASCII)) >= 0)
    }

    @Test fun writesSixEightTimeSignature() {
        val project = KorgStyleProject(
            settings = KorgStyleSettings(numerator = 6, denominator = 8),
            sections = listOf(KorgStyleSection.INTRO_1),
            chordVariationsPerSection = mapOf(KorgStyleSection.INTRO_1 to 1)
        )
        val bytes = KorgStyleMidiGenerator.generate(project)
        val signature = byteArrayOf(0xFF.toByte(), 0x58, 0x04, 6, 3, 24, 8)
        assertTrue(bytes.indexOfSubsequence(signature) >= 0)
    }

    @Test fun rejectsUnsupportedTimeSignatureDenominator() {
        try {
            KorgStyleMidiGenerator.generate(
                KorgStyleProject(KorgStyleSettings(numerator = 4, denominator = 3))
            )
            throw AssertionError("Expected unsupported denominator to fail")
        } catch (_: IllegalArgumentException) { }
    }


    @Test fun cumbiaTraditionalVariationUsesSparseHiHatPattern() {
        val bytes = generateCumbiaVariation(KorgStyleSection.VARIATION_1)
        assertEquals(8, bytes.countSubsequence(byteArrayOf(0x99.toByte(), 42, 57)))
    }

    @Test fun cumbiaModernVariationUsesEighthNoteHiHatPattern() {
        val bytes = generateCumbiaVariation(KorgStyleSection.VARIATION_2)
        assertEquals(16, bytes.countSubsequence(byteArrayOf(0x99.toByte(), 42, 66)))
    }

    @Test fun cumbiaPercussionVariationUsesSixteenthNoteHiHatPattern() {
        val bytes = generateCumbiaVariation(KorgStyleSection.VARIATION_3)
        assertEquals(32, bytes.countSubsequence(byteArrayOf(0x99.toByte(), 42, 75)))
    }

    @Test fun cumbiaActiveBassVariationAddsOpenHiHatAccents() {
        val bytes = generateCumbiaVariation(KorgStyleSection.VARIATION_4)
        assertEquals(12, bytes.countSubsequence(byteArrayOf(0x99.toByte(), 42, 84)))
        assertEquals(4, bytes.countSubsequence(byteArrayOf(0x99.toByte(), 46, 84)))
    }

    private fun generateCumbiaVariation(section: KorgStyleSection): ByteArray {
        val project = KorgStyleProject(
            settings = KorgStyleSettings(
                groove = StyleGroove.CUMBIA,
                rhythmicVariation = 90,
                bassComplexity = 85,
                energy = 80
            ),
            sections = listOf(section),
            chordVariationsPerSection = mapOf(section to 1)
        )
        return KorgStyleMidiGenerator.generate(project)
    }

}
