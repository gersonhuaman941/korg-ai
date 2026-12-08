package com.musicstyleai.app.korg

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KorgStyleInspectorTest {
    @Test fun locatesKorfSignatureAndVisibleNames() {
        val sample = byteArrayOf(1, 2, 3) + "KORF".toByteArray() + byteArrayOf(0) + "ESTILO PRUEBA".toByteArray()
        val report = KorgStyleInspector.inspect(sample)
        assertTrue(report.isRecognizedContainer)
        assertEquals(3, report.signatureOffset)
        assertTrue(report.printableLabels.contains("KORF"))
        assertTrue(report.printableLabels.contains("ESTILO PRUEBA"))
    }

    @Test fun reportsHeaderValuesWithoutAssigningUnknownMeaning() {
        val bytes = ByteArray(64)
        bytes[4] = 0
        bytes[5] = 0
        bytes[6] = 0
        bytes[7] = 56
        bytes[23] = 0x4B
        bytes[24] = 0x4F
        bytes[25] = 0x52
        bytes[26] = 0x46
        bytes[32] = 0
        bytes[33] = 0
        bytes[34] = 0
        bytes[35] = 48
        val report = KorgStyleInspector.inspect(bytes)
        assertTrue(report.headerObservations.any { it.contains("tamaño del archivo − 8: true") })
        assertTrue(report.headerObservations.any { it.contains("significado todavía desconocido") })
    }
}
