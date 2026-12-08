package com.musicstyleai.app.audio

data class SoundFontPreset(
    val name: String,
    val bank: Int,
    val program: Int
)

data class SoundFontReport(
    val fileSize: Int,
    val version: String?,
    val presets: List<SoundFontPreset>,
    val sampleDataBytes: Long,
    val hasInfo: Boolean,
    val hasSdta: Boolean,
    val hasPdta: Boolean,
    val warnings: List<String>
)

/** Lector RIFF/SF2 de solo lectura: valida contenedor y enumera presets del bloque phdr. */
object SoundFontInspector {
    fun inspect(bytes: ByteArray): SoundFontReport {
        require(bytes.size >= 12) { "El archivo es demasiado pequeño para ser SoundFont." }
        require(ascii(bytes, 0, 4) == "RIFF") { "No se encontró la firma RIFF." }
        val riffSize = u32le(bytes, 4)
        require(ascii(bytes, 8, 4) == "sfbk") { "El archivo RIFF no declara el tipo SoundFont sfbk." }
        require(riffSize >= 4 && riffSize + 8 <= bytes.size.toLong()) { "El tamaño RIFF declarado supera el archivo." }

        val chunks = mutableListOf<Chunk>()
        parseChunks(bytes, 12, (riffSize + 8).toInt(), chunks)
        val info = chunks.filter { it.listType == "INFO" }
        val sdta = chunks.filter { it.listType == "sdta" }
        val pdta = chunks.filter { it.listType == "pdta" }
        val ifil = info.firstOrNull { it.id == "ifil" }
        val version = if (ifil != null && ifil.size >= 4) {
            "${u16le(bytes, ifil.dataOffset)}.${u16le(bytes, ifil.dataOffset + 2)}"
        } else null
        val phdr = pdta.firstOrNull { it.id == "phdr" }
        val presets = mutableListOf<SoundFontPreset>()
        if (phdr != null) {
            require(phdr.size % 38 == 0) { "El bloque phdr tiene un tamaño no válido." }
            val entries = phdr.size / 38
            for (index in 0 until (entries - 1).coerceAtLeast(0)) {
                val offset = phdr.dataOffset + index * 38
                val name = ascii(bytes, offset, 20).trimEnd('\u0000', ' ')
                val program = u16le(bytes, offset + 20)
                val bank = u16le(bytes, offset + 22)
                presets += SoundFontPreset(name.ifBlank { "Preset ${index + 1}" }, bank, program)
            }
        }
        val sampleBytes = sdta.filter { it.id == "smpl" }.sumOf { it.size.toLong() }
        val warnings = buildList {
            if (info.isEmpty()) add("No se encontró LIST INFO.")
            if (sdta.isEmpty()) add("No se encontró LIST sdta.")
            if (pdta.isEmpty()) add("No se encontró LIST pdta.")
            if (phdr == null) add("No se encontró el bloque phdr; no se enumeraron presets.")
            if (presets.isEmpty()) add("No se detectaron presets utilizables.")
        }
        return SoundFontReport(
            fileSize = bytes.size,
            version = version,
            presets = presets,
            sampleDataBytes = sampleBytes,
            hasInfo = info.isNotEmpty(),
            hasSdta = sdta.isNotEmpty(),
            hasPdta = pdta.isNotEmpty(),
            warnings = warnings
        )
    }

    private data class Chunk(
        val id: String,
        val dataOffset: Int,
        val size: Int,
        val listType: String? = null
    )

    private fun parseChunks(bytes: ByteArray, start: Int, end: Int, output: MutableList<Chunk>, parentType: String? = null) {
        var offset = start
        while (offset + 8 <= end) {
            val id = ascii(bytes, offset, 4)
            val sizeLong = u32le(bytes, offset + 4)
            require(sizeLong <= Int.MAX_VALUE && offset + 8L + sizeLong <= end) {
                "Chunk RIFF $id truncado o fuera de los límites."
            }
            val size = sizeLong.toInt()
            val body = offset + 8
            if (id == "LIST") {
                require(size >= 4) { "LIST RIFF incompleto." }
                val type = ascii(bytes, body, 4)
                output += Chunk(id, body, size, type)
                parseChunks(bytes, body + 4, body + size, output, type)
            } else {
                output += Chunk(id, body, size, parentType)
            }
            offset = body + size + (size and 1)
        }
        require(offset == end || offset + 1 == end) { "Estructura de chunks RIFF inconsistente." }
    }

    private fun ascii(bytes: ByteArray, offset: Int, length: Int): String {
        require(offset >= 0 && length >= 0 && offset + length <= bytes.size) { "Lectura RIFF fuera de rango." }
        return bytes.copyOfRange(offset, offset + length).toString(Charsets.ISO_8859_1)
    }

    private fun u16le(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 255) or ((bytes[offset + 1].toInt() and 255) shl 8)

    private fun u32le(bytes: ByteArray, offset: Int): Long =
        (bytes[offset].toLong() and 255) or
            ((bytes[offset + 1].toLong() and 255) shl 8) or
            ((bytes[offset + 2].toLong() and 255) shl 16) or
            ((bytes[offset + 3].toLong() and 255) shl 24)
}
