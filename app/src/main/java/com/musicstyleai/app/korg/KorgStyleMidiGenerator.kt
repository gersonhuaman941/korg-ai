package com.musicstyleai.app.korg

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import kotlin.math.max
import kotlin.math.min

/** Generador determinista de un borrador SMF tipo 0. No sustituye todavía el escritor nativo .STY. */
object KorgStyleMidiGenerator {
    private const val PPQ = 480
    private const val TICKS_PER_BEAT = PPQ
    private const val TICKS_PER_BAR = PPQ * 4

    private data class Event(val tick: Long, val order: Int, val bytes: ByteArray)

    fun generate(project: KorgStyleProject): ByteArray {
        require(project.settings.tempoBpm in 40..240) { "El tempo debe estar entre 40 y 240 BPM." }
        val events = mutableListOf<Event>()
        val usPerQuarter = 60_000_000 / project.settings.tempoBpm
        events += Event(0, 0, byteArrayOf(0xFF.toByte(), 0x51, 0x03,
            (usPerQuarter shr 16).toByte(), (usPerQuarter shr 8).toByte(), usPerQuarter.toByte()))
        val denominatorPow = when (project.settings.denominator) { 2 -> 1; 4 -> 2; 8 -> 3; 16 -> 4; else -> 2 }
        events += Event(0, 1, byteArrayOf(0xFF.toByte(), 0x58, 0x04,
            project.settings.numerator.toByte(), denominatorPow.toByte(), 24, 8))
        events += Event(0, 2, metaText(0x03, "MUSIC STYLE AI - ${project.settings.name}"))

        var cursor = 0L
        project.sections.forEach { section ->
            val cvCount = project.chordVariationsPerSection[section] ?: 2
            repeat(cvCount) { cvIndex ->
                val cv = cvIndex + 1
                events += Event(cursor, 3, marker("${section.markerPrefix}cv$cv"))
                addSectionEvents(events, project.settings, section, cv, cursor)
                cursor += section.bars * TICKS_PER_BAR
            }
        }
        events += Event(cursor, 99, byteArrayOf(0xFF.toByte(), 0x2F, 0x00))
        return writeTypeZero(events)
    }

    private fun addSectionEvents(events: MutableList<Event>, settings: KorgStyleSettings, section: KorgStyleSection, cv: Int, base: Long) {
        val variationLevel = when (section) {
            KorgStyleSection.VARIATION_1 -> 1; KorgStyleSection.VARIATION_2 -> 2
            KorgStyleSection.VARIATION_3 -> 3; KorgStyleSection.VARIATION_4 -> 4
            KorgStyleSection.FILL_1 -> 1; KorgStyleSection.FILL_2 -> 2
            KorgStyleSection.FILL_3 -> 3; KorgStyleSection.FILL_4 -> 4
            KorgStyleSection.INTRO_1, KorgStyleSection.ENDING_1 -> 1
            KorgStyleSection.INTRO_2, KorgStyleSection.ENDING_2 -> 2
            else -> 4
        }
        val bars = section.bars
        val grooveFactor = when (settings.groove) {
            StyleGroove.CUMBIA -> 0; StyleGroove.SALSA -> 1; StyleGroove.MERENGUE -> 2
            StyleGroove.HUAYNO -> 3; StyleGroove.POP -> 4; StyleGroove.CUSTOM -> 0
        }
        val density = settings.rhythmicVariation / 100.0
        val energy = settings.energy / 100.0
        val bassComplexity = settings.bassComplexity / 100.0
        val ornament = settings.ornamentation / 100.0
        val beatTicks = TICKS_PER_BEAT.toLong()
        val stepsPerBar = 16
        val stepTicks = TICKS_PER_BAR / stepsPerBar
        val totalSteps = bars * stepsPerBar

        // Programas y volúmenes por canal. Los sonidos son GM de referencia y se pueden reasignar en el PA300.
        KorgTrack.entries.filter { it != KorgTrack.DRUM && it != KorgTrack.PERCUSSION }.forEach { track ->
            events += Event(base, 4, channelMessage(0xC0, track.midiChannel, track.program))
            events += Event(base, 5, channelMessage(0xB0, track.midiChannel, 7, when (track) {
                KorgTrack.BASS -> 104; KorgTrack.ACC1 -> 82; else -> 70
            }))
        }

        if (section == KorgStyleSection.BREAK) {
            addDrumHit(events, base, KorgTrack.DRUM.midiChannel, 49, 112)
            return
        }

        for (step in 0 until totalSteps) {
            val barStep = step % stepsPerBar
            val tick = base + step * stepTicks
            val sixteenth = barStep % 4
            val kick = when (grooveFactor) {
                1 -> barStep == 0 || barStep == 6 || barStep == 8 || (variationLevel >= 3 && barStep == 14)
                2 -> barStep == 0 || barStep == 4 || barStep == 8 || barStep == 12
                3 -> barStep == 0 || barStep == 8
                4 -> barStep == 0 || barStep == 8
                else -> barStep == 0 || (variationLevel >= 2 && barStep == 8) || (variationLevel >= 4 && barStep == 14)
            }
            val snare = when (grooveFactor) {
                1 -> barStep == 4 || barStep == 12
                2 -> barStep == 4 || barStep == 12
                else -> barStep == 4 || barStep == 12
            }
            val hatEvery = if (variationLevel >= 3) 1 else if (variationLevel == 2) 2 else 4
            val hat = barStep % hatEvery == 0 && (density > 0.25 || barStep % 4 == 0)
            if (kick) addDrumHit(events, tick, 9, 36, (92 + energy * 28).toInt())
            if (snare && (variationLevel >= 1)) addDrumHit(events, tick, 9, if (grooveFactor == 1) 38 else 40, 82 + variationLevel * 6)
            if (hat) addDrumHit(events, tick, 9, if (variationLevel >= 4 && barStep % 4 == 2) 46 else 42, 48 + variationLevel * 9)
            if (grooveFactor == 0 && barStep in listOf(3, 7, 11, 15) && variationLevel >= 2)
                addDrumHit(events, tick, 10, 60, 60 + variationLevel * 7)
            if (grooveFactor == 1 && barStep % 4 == 2 && variationLevel >= 2)
                addDrumHit(events, tick, 10, 63, 66 + variationLevel * 5)

            // Bajo: patrón distinto por nivel, con notas de paso controladas por complejidad.
            val bassOn = when (variationLevel) {
                1 -> barStep == 0 || barStep == 8
                2 -> barStep == 0 || barStep == 6 || barStep == 8 || barStep == 14
                3 -> barStep % 4 == 0 || (bassComplexity > 0.55 && barStep % 4 == 2)
                else -> barStep % 2 == 0 || (bassComplexity > 0.7 && sixteenth == 3)
            }
            if (bassOn && section !in listOf(KorgStyleSection.FILL_1, KorgStyleSection.FILL_2, KorgStyleSection.FILL_3, KorgStyleSection.FILL_4)) {
                val root = 36
                val note = root + if (barStep % 8 == 4 && variationLevel >= 3) 7 else 0
                addNote(events, tick, max(35, min(55, note)), 88 + variationLevel * 3, beatTicks / if (variationLevel >= 3) 2 else 1, 8)
            }

            // Acompañamientos armónicos: CV1..6 representan familias de acordes de referencia.
            val chordIntervals = when (cv) { 2 -> listOf(0, 3, 7); 3 -> listOf(0, 4, 7, 10); 4 -> listOf(0, 3, 7, 10); 5 -> listOf(0, 4, 7, 11); 6 -> listOf(0, 5, 7); else -> listOf(0, 4, 7) }
            val accOn = when (variationLevel) {
                1 -> barStep == 0 || barStep == 8
                2 -> barStep == 0 || barStep == 4 || barStep == 8 || barStep == 12
                3 -> barStep % 4 == 0
                else -> barStep % 2 == 0
            }
            if (accOn && section !in listOf(KorgStyleSection.FILL_1, KorgStyleSection.FILL_2, KorgStyleSection.FILL_3, KorgStyleSection.FILL_4)) {
                val chordRoot = 60
                val duration = if (variationLevel >= 3) beatTicks / 2 else beatTicks
                chordIntervals.forEachIndexed { index, interval ->
                    val velocity = (55 + variationLevel * 7 + ornament * 8).toInt().coerceIn(1, 120)
                    addNote(events, tick, chordRoot + interval + (if (index == 2 && variationLevel >= 4) 12 else 0), velocity, duration, 11)
                }
            }

            // Frases cortas y adornos en las variaciones altas y las intros/finales.
            if ((variationLevel >= 3 || section.name.startsWith("INTRO") || section.name.startsWith("ENDING")) && ornament > 0.35 && barStep in listOf(12, 14)) {
                val leadNote = 72 + ((barStep + cv + grooveFactor) % 7)
                addNote(events, tick, leadNote, (55 + ornament * 40).toInt(), stepTicks.toLong(), if (variationLevel >= 4) 14 else 13)
            }
        }

        // Los fills son transiciones breves: redobles y golpes de cierre, con intensidad creciente.
        if (section.name.startsWith("FILL")) {
            val fillIntensity = section.name.last().digitToIntOrNull() ?: 1
            val lastBeat = base + TICKS_PER_BAR - PPQ
            val hitCount = 4 + fillIntensity * 2
            repeat(hitCount) { index ->
                val tick = lastBeat + index * (PPQ / hitCount)
                addDrumHit(events, tick, 9, if (index % 2 == 0)  snareNote(grooveFactor) else 38, 70 + fillIntensity * 10)
            }
            if (fillIntensity >= 3) addDrumHit(events, base + TICKS_PER_BAR - 1, 9, 49, 110)
        }
        if (section.name.startsWith("ENDING")) {
            val endTick = base + bars * TICKS_PER_BAR - PPQ / 4
            addDrumHit(events, endTick, 9, 49, 115)
        }
    }

    private fun snareNote(groove: Int) = if (groove == 1) 38 else 40
    private fun addDrumHit(events: MutableList<Event>, tick: Long, channel: Int, note: Int, velocity: Int) {
        events += Event(tick, 20, channelMessage(0x90, channel, note, velocity.coerceIn(1, 127)))
        events += Event(tick + 72, 10, channelMessage(0x80, channel, note, 0))
    }
    private fun addNote(events: MutableList<Event>, tick: Long, note: Int, velocity: Int, duration: Long, channel: Int) {
        events += Event(tick, 30, channelMessage(0x90, channel, note.coerceIn(0, 127), velocity.coerceIn(1, 127)))
        events += Event(tick + max(48, duration), 9, channelMessage(0x80, channel, note.coerceIn(0, 127), 0))
    }
    private fun channelMessage(status: Int, channel: Int, data1: Int, data2: Int? = null): ByteArray =
        if (data2 == null) byteArrayOf((status or channel).toByte(), data1.toByte())
        else byteArrayOf((status or channel).toByte(), data1.toByte(), data2.toByte())
    private fun marker(value: String) = byteArrayOf(0xFF.toByte(), 0x06, value.length.toByte()) + value.toByteArray(Charsets.US_ASCII)
    private fun metaText(type: Int, value: String) = byteArrayOf(0xFF.toByte(), type.toByte(), value.toByteArray().size.toByte()) + value.toByteArray()

    private fun writeTypeZero(events: List<Event>): ByteArray {
        val track = ByteArrayOutputStream()
        var previous = 0L
        events.sortedWith(compareBy<Event> { it.tick }.thenBy { it.order }).forEach { event ->
            writeVlq(track, (event.tick - previous).coerceAtLeast(0).toInt())
            track.write(event.bytes)
            previous = event.tick
        }
        val trackBytes = track.toByteArray()
        val out = ByteArrayOutputStream()
        DataOutputStream(out).use { data ->
            data.writeBytes("MThd"); data.writeInt(6); data.writeShort(0); data.writeShort(1); data.writeShort(PPQ)
            data.writeBytes("MTrk"); data.writeInt(trackBytes.size); data.write(trackBytes)
        }
        return out.toByteArray()
    }
    private fun writeVlq(out: ByteArrayOutputStream, value: Int) {
        var buffer = value and 0x7F
        var rest = value ushr 7
        while (rest > 0) { buffer = (buffer shl 8) or ((rest and 0x7F) or 0x80); rest = rest ushr 7 }
        while (true) { out.write(buffer and 0xFF); if (buffer and 0x80 != 0) buffer = buffer ushr 8 else break }
    }
}
