package com.musicstyleai.app.korg

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Paquete de intercambio MUSIC STYLE AI.
 * Incluye SMF tipo 0 y manifiesto editable; NO es un archivo nativo .STY.
 */
object KorgStyleInterchangeExporter {
    fun export(project: KorgStyleProject): ByteArray {
        val midi = KorgStyleMidiGenerator.generate(project)
        val settings = project.settings
        val manifest = buildString {
            append("{\n")
            append("  \"format\": \"MUSIC_STYLE_AI_INTERCHANGE\",\n")
            append("  \"formatVersion\": 1,\n")
            append("  \"nativeKorgSty\": false,\n")
            append("  \"name\": \"${escape(settings.name)}\",\n")
            append("  \"tempoBpm\": ${settings.tempoBpm},\n")
            append("  \"timeSignature\": {\"numerator\": ${settings.numerator}, \"denominator\": ${settings.denominator}},\n")
            append("  \"groove\": \"${settings.groove.name}\",\n")
            append("  \"sections\": [")
            append(project.sections.joinToString(", ") { "\"${it.name}\"" })
            append("],\n")
            append("  \"chordVariationsPerSection\": {")
            append(project.sections.joinToString(", ") { section ->
                "\"${section.name}\": ${project.chordVariationsPerSection[section] ?: 0}"
            })
            append("},\n")
            append("  \"instrumentPatternCounts\": {")
            append(KorgTrack.entries.joinToString(", ") { track ->
                "\"${track.name}\": ${project.instrumentPatterns[track]?.size ?: 0}"
            })
            append("}\n")
            append("}\n")
        }

        val readme = """
            MUSIC STYLE AI — PAQUETE DE INTERCAMBIO

            Contenido:
            - style.mid: borrador MIDI Standard File tipo 0 generado desde el proyecto.
            - manifest.json: configuración, secciones y recuento de patrones.

            IMPORTANTE:
            Este paquete NO es un archivo nativo Korg .STY.
            El MIDI puede servir para revisión y conversión manual, pero no conserva
            necesariamente todos los metadatos propietarios, tablas CV, mapeos internos,
            parámetros ni estructuras del PA300.
            No cambies la extensión del archivo ZIP o MIDI a .STY.
        """.trimIndent()

        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry("style.mid"))
            zip.write(midi)
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(manifest.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("LEEME.txt"))
            zip.write(readme.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        return output.toByteArray()
    }

    private fun escape(value: String): String = buildString(value.length) {
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) append("\\u%04x".format(ch.code)) else append(ch)
            }
        }
    }
}
