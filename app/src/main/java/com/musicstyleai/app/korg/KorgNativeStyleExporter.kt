package com.musicstyleai.app.korg

import java.io.File

/**
 * Safe boundary for native Korg PA-series style export.
 * The inspector currently recognizes the KORF container but does not decode/rebuild
 * its proprietary section tables, CV maps, track events and checksums.
 * This exporter deliberately refuses to emit a misleading MIDI-with-.STY-extension.
 */
object KorgNativeStyleExporter {
    data class Capability(val supported: Boolean, val reason: String)

    fun capability(): Capability = Capability(
        supported = false,
        reason = "El proyecto aún no implementa el codificador de bloques KORF/PA300 ni su validación en teclado."
    )

    fun export(project: KorgStyleProject, destination: File): Nothing {
        require(project.sections.isNotEmpty()) { "El estilo no contiene secciones." }
        throw UnsupportedOperationException(
            "Exportación STY nativa deshabilitada para evitar archivos incompatibles. " +
                "Se requiere decodificar y reconstruir los bloques KORF, CV y eventos del PA300."
        )
    }
}
