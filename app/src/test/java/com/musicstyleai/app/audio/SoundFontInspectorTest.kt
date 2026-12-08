package com.musicstyleai.app.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class SoundFontInspectorTest {
    private fun chunk(id: String, data: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(id.toByteArray(Charsets.US_ASCII))
        writeU32(out, data.size)
        out.write(data)
        if (data.size % 2 == 1) out.write(0)
        return out.toByteArray()
    }

    private fun list(type: String, vararg chunks: ByteArray): ByteArray {
        val body = ByteArrayOutputStream()
        body.write(type.toByteArray(Charsets.US_ASCII))
        chunks.forEach { body.write(it) }
        return chunk("LIST", body.toByteArray())
    }

    private fun writeU32(out: ByteArrayOutputStream, value: Int) {
        repeat(4) { i -> out.write((value ushr (8 * i)) and 255) }
    }

    @Test fun readsSoundFontVersionAndPresetHeader() {
        val ifil = chunk("ifil", byteArrayOf(2, 0, 1, 0))
        val smpl = chunk("smpl", ByteArray(32))
        val phdrData = ByteArray(76)
        val presetName = "Grand Piano".toByteArray(Charsets.ISO_8859_1)
        presetName.copyInto(phdrData, 0)
        phdrData[20] = 0
        phdrData[22] = 0
        // Terminal preset header is present as required by SF2.
        val reportBytes = list(
            "INFO", ifil
        ) + list("sdta", smpl) + list("pdta", chunk("phdr", phdrData))
        val riffBody = "sfbk".toByteArray(Charsets.US_ASCII) + reportBytes
        val file = ByteArrayOutputStream().apply {
            write("RIFF".toByteArray(Charsets.US_ASCII))
            writeU32(this, riffBody.size)
            write(riffBody)
        }.toByteArray()

        val report = SoundFontInspector.inspect(file)
        assertEquals("2.1", report.version)
        assertTrue(report.hasInfo && report.hasSdta && report.hasPdta)
        assertEquals(1, report.presets.size)
        assertEquals("Grand Piano", report.presets.first().name)
        assertEquals(32L, report.sampleDataBytes)
    }
}
