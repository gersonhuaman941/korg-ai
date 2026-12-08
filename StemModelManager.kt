package com.musicstyleai.app.audio

import android.content.Context
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.security.MessageDigest
import java.net.URL

/**
 * Descarga y valida el modelo HT-Demucs ONNX de cuatro stems.
 *
 * La descarga es opcional y grande (~166 MB). El modelo no se incluye en el APK
 * ni en el repositorio. La inferencia completa y el solapamiento de bloques se
 * implementan en el siguiente incremento después de validar modelo y memoria.
 */
object StemModelManager {
    const val MODEL_FILE_NAME = "htdemucs_fp16weights.onnx"
    const val MODEL_URL =
        "https://huggingface.co/StemSplitio/htdemucs-onnx/resolve/main/htdemucs_fp16weights.onnx"
    private const val EXPECTED_SHA256 =
        "d05c269d0178d2a72ad484b10b11dd370193fc923201c3b27a99f848745db70a"

    data class DownloadProgress(val downloadedBytes: Long, val totalBytes: Long) {
        val fraction: Float
            get() = if (totalBytes > 0) (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
    }

    data class ModelStatus(val exists: Boolean, val bytes: Long, val path: String?)

    fun status(context: Context): ModelStatus {
        val file = modelFile(context)
        return ModelStatus(file.isFile && file.length() > 0L, if (file.exists()) file.length() else 0L,
            if (file.exists()) file.absolutePath else null)
    }

    suspend fun download(
        context: Context,
        onProgress: (DownloadProgress) -> Unit = {}
    ): File = withContext(Dispatchers.IO) {
        val target = modelFile(context)
        if (target.isFile && target.length() > 10_000_000L && sha256(target) == EXPECTED_SHA256) {
            return@withContext target
        }
        target.delete()

        val temp = File(target.parentFile, "$MODEL_FILE_NAME.part")
        temp.parentFile?.mkdirs()
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 60_000
                instanceFollowRedirects = true
                requestMethod = "GET"
            }
            connection.connect()
            check(connection.responseCode in 200..299) {
                "El servidor respondió ${connection.responseCode} al descargar el modelo."
            }
            val total = connection.contentLengthLong
            connection.inputStream.use { input ->
                FileOutputStream(temp).use { output ->
                    val buffer = ByteArray(1024 * 1024)
                    var count: Int
                    var downloaded = 0L
                    while (input.read(buffer).also { count = it } >= 0) {
                        if (count == 0) continue
                        output.write(buffer, 0, count)
                        downloaded += count
                        onProgress(DownloadProgress(downloaded, total))
                    }
                    output.fd.sync()
                }
            }
            check(temp.length() == 165_612_636L) { "El tamaño del modelo descargado no coincide con el archivo publicado." }
            check(sha256(temp) == EXPECTED_SHA256) { "La verificación SHA-256 del modelo falló. Se descartó la descarga." }
            if (target.exists()) target.delete()
            check(temp.renameTo(target)) { "No se pudo finalizar la instalación del modelo." }
            target
        } catch (t: Throwable) {
            temp.delete()
            throw t
        } finally {
            connection?.disconnect()
        }
    }


    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(1024 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count > 0) digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun modelFile(context: Context): File =
        File(File(context.filesDir, "models/stems"), MODEL_FILE_NAME)
}

/** Abre el ONNX local y comprueba sus tensores antes de habilitar la inferencia. */
object OnnxStemModelInspector {
    data class Inspection(
        val inputName: String,
        val inputShape: String,
        val outputNames: List<String>,
        val outputShapes: List<String>
    )

    fun inspect(modelFile: File): Inspection {
        require(modelFile.isFile && modelFile.length() > 10_000_000L) {
            "Primero descarga el modelo de separación."
        }
        val environment = OrtEnvironment.getEnvironment()
        OrtSession.SessionOptions().use { options ->
            options.setIntraOpNumThreads(2)
            options.setInterOpNumThreads(1)
            options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
            environment.createSession(modelFile.absolutePath, options).use { session ->
                val input = session.inputInfo.entries.firstOrNull()
                    ?: error("El modelo no declara una entrada.")
                val inputTensor = input.value.info as? TensorInfo
                    ?: error("La entrada del modelo no es un tensor.")
                val outputEntries = session.outputInfo.entries.toList()
                check(outputEntries.isNotEmpty()) { "El modelo no declara salidas." }
                val shapes = outputEntries.map { entry ->
                    val info = entry.value.info as? TensorInfo
                        ?: error("La salida ${entry.key} no es un tensor.")
                    "${entry.key}: ${info.shape.contentToString()}"
                }
                return Inspection(
                    inputName = input.key,
                    inputShape = inputTensor.shape.contentToString(),
                    outputNames = outputEntries.map { it.key },
                    outputShapes = shapes
                )
            }
        }
    }
}
