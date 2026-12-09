package com.musicstyleai.app.ai

import java.io.File
import java.security.MessageDigest

/** Preflight checks before an ONNX model is offered for HT-Demucs inference. */
object StemModelValidator {
    data class Validation(val valid: Boolean, val sha256: String, val bytes: Long, val message: String)

    fun validateFile(file: File, expectedSha256: String? = null): Validation {
        if (!file.isFile || file.length() <= 0L)
            return Validation(false,"",0,"El archivo ONNX no existe o está vacío.")
        val digest=MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer=ByteArray(1024*1024)
            while(true) { val n=input.read(buffer); if(n<0) break; digest.update(buffer,0,n) }
        }
        val actual=digest.digest().joinToString("") { "%02x".format(it) }
        if(expectedSha256!=null && !actual.equals(expectedSha256.trim(),true))
            return Validation(false,actual,file.length(),"El SHA-256 no coincide con el manifiesto del modelo.")
        // File hash/size is only a preflight. HtdemucsStemSeparator also checks ONNX input/output
        // tensor shapes when opening the runtime session; do not claim inference validity here.
        return Validation(true,actual,file.length(),"Archivo legible y SHA-256 calculado. Falta validar ONNX Runtime y tensores [1,2,343980] → [1,4,2,343980].")
    }
}
