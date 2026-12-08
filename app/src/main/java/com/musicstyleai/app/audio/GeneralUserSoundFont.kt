package com.musicstyleai.app.audio

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Descarga y verifica GeneralUser GS 2.0.3 una sola vez.
 * Se conserva en el almacenamiento privado para poder usarlo sin conexión.
 */
object GeneralUserSoundFont {
    const val FILE_NAME = "GeneralUser-GS-2.0.3.sf2"
    private const val DOWNLOAD_URL =
        "https://github.com/HKT0131/audio-assets/releases/download/v2.0.3/GeneralUser-GS.sf2"
    private const val EXPECTED_SIZE = 32_319_396L
    private const val EXPECTED_SHA256 =
        "9575028c7a1f589f5770fccc8cff2734566af40cd26ed836944e9a5152688cfe"

    fun cachedFile(context: Context): File =
        File(File(context.filesDir, "soundfonts"), FILE_NAME)

    suspend fun obtain(
        context: Context,
        onProgress: (Float) -> Unit = {}
    ): File = withContext(Dispatchers.IO) {
        val destination = cachedFile(context)
        if (isValid(destination)) {
            onProgress(1f)
            return@withContext destination
        }

        destination.parentFile?.mkdirs()
        val temporary = File(destination.parentFile, "$FILE_NAME.part")
        temporary.delete()
        val connection = (URL(DOWNLOAD_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 60_000
            requestMethod = "GET"
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "MUSIC-STYLE-AI-Android")
        }

        try {
            connection.connect()
            require(connection.responseCode == HttpURLConnection.HTTP_OK) {
                "El servidor del banco de sonidos respondió HTTP ${connection.responseCode}."
            }
            val declaredSize = connection.contentLengthLong
            require(declaredSize == EXPECTED_SIZE || declaredSize == -1L) {
                "El tamaño del banco de sonidos no coincide con la versión verificada."
            }

            val digest = MessageDigest.getInstance("SHA-256")
            var total = 0L
            connection.inputStream.buffered(64 * 1024).use { input ->
                FileOutputStream(temporary).buffered(64 * 1024).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= EXPECTED_SIZE) {
                            "La descarga supera el tamaño esperado; se canceló por seguridad."
                        }
                        digest.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                        onProgress((total.toFloat() / EXPECTED_SIZE).coerceIn(0f, 0.99f))
                    }
                    output.flush()
                }
            }

            val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
            require(total == EXPECTED_SIZE && actualHash == EXPECTED_SHA256) {
                "La descarga está incompleta o no coincide con la firma SHA-256 verificada."
            }
            check(temporary.renameTo(destination)) {
                "No se pudo guardar el banco de sonidos en el almacenamiento de la aplicación."
            }
            onProgress(1f)
            destination
        } catch (error: Throwable) {
            temporary.delete()
            throw error
        } finally {
            connection.disconnect()
        }
    }

    private fun isValid(file: File): Boolean {
        if (!file.isFile || file.length() != EXPECTED_SIZE) return false
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered(64 * 1024).use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) } == EXPECTED_SHA256
    }
}
