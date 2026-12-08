package com.musicstyleai.app.korg

/** Inspección segura inicial de un archivo de estilo Korg. No pretende decodificar aún todos sus bloques propietarios. */
data class KorgStyleReport(
    val fileSize: Int,
    val signature: String?,
    val signatureOffset: Int?,
    val printableLabels: List<String>,
    val headerHex: String,
    val headerObservations: List<String>,
    val isRecognizedContainer: Boolean,
    val warnings: List<String>
)

object KorgStyleInspector {
    fun inspect(bytes: ByteArray): KorgStyleReport {
        val marker = byteArrayOf(0x4B, 0x4F, 0x52, 0x46) // ASCII KORF observado en la referencia recibida
        val offset = bytes.indexOfSequence(marker)
        val signature = if (offset >= 0) "KORF" else null
        val labels = Regex("[\\x20-\\x7E]{4,}")
            .findAll(bytes.toString(Charsets.ISO_8859_1))
            .map { it.value.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(80)
            .toList()
        val observations = buildList {
            if (bytes.size >= 8) {
                val value = readU32(bytes, 4)
                add("Offset 4–7: 0x%08X (%d); coincide con tamaño del archivo − 8: ${value == bytes.size.toLong() - 8}".format(value, value))
            }
            if (bytes.size >= 36) {
                val value = readU32(bytes, 32)
                add("Offset 32–35: 0x%08X (%d); campo observado, significado todavía desconocido".format(value, value))
            }
            if (bytes.size >= 56) {
                add("Offset 52–55: ${bytes.copyOfRange(52, 56).joinToString(" ") { "%02X".format(it.toInt() and 255) }}")
            }
        }
        val warnings = buildList {
            if (offset < 0) add("No se encontró la firma KORF en este archivo.")
            add("Los campos numéricos se muestran como observaciones; no se les asigna significado sin más muestras.")
            add("La exportación .STY no se habilita hasta implementar y validar el decodificador y codificador de bloques.")
        }
        return KorgStyleReport(
            fileSize = bytes.size,
            signature = signature,
            signatureOffset = offset.takeIf { it >= 0 },
            printableLabels = labels,
            headerHex = bytes.take(64).joinToString(" ") { "%02X".format(it.toInt() and 255) },
            headerObservations = observations,
            isRecognizedContainer = offset >= 0,
            warnings = warnings
        )
    }

    private fun readU32(bytes: ByteArray, offset: Int): Long {
        return ((bytes[offset].toLong() and 255) shl 24) or
            ((bytes[offset + 1].toLong() and 255) shl 16) or
            ((bytes[offset + 2].toLong() and 255) shl 8) or
            (bytes[offset + 3].toLong() and 255)
    }

    private fun ByteArray.indexOfSequence(sequence: ByteArray): Int {
        if (sequence.isEmpty() || size < sequence.size) return -1
        for (i in 0..size - sequence.size) {
            var match = true
            for (j in sequence.indices) if (this[i + j] != sequence[j]) { match = false; break }
            if (match) return i
        }
        return -1
    }
}
