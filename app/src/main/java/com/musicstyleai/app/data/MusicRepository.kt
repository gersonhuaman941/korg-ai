package com.musicstyleai.app.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MusicRepository(
    private val context: Context,
    private val dao: MusicDao
) {
    companion object {
        private val SUPPORTED_EXTENSIONS = setOf(
            "mp3", "wav", "m4a", "aac", "flac", "ogg", "opus", "amr",
            "mid", "midi", "sty", "set", "zip"
        )
    }

    fun observeLibrary() = dao.observeLibrary()
    fun observeProjects() = dao.observeProjects()

    suspend fun importFile(uri: Uri): Result<LibraryItemEntity> = withContext(Dispatchers.IO) { runCatching {
        val resolver = context.contentResolver
        val (originalName, reportedSize) = readMetadata(resolver, uri)
        val extension = originalName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        require(extension in SUPPORTED_EXTENSIONS) {
            "Formato no admitido todavía: ${extension.ifBlank { "sin extensión" }}"
        }

        val libraryDir = File(context.filesDir, "music_library").apply { mkdirs() }
        val safeName = originalName.replace(Regex("[^A-Za-z0-9._ -]"), "_")
            .trim().ifBlank { "archivo.$extension" }
        val destination = File(libraryDir, "${UUID.randomUUID()}_$safeName")

        val input = resolver.openInputStream(uri)
            ?: throw IOException("Android no pudo abrir el archivo seleccionado")
        input.use { source ->
            destination.outputStream().use { target -> source.copyTo(target) }
        }

        val actualSize = destination.length().takeIf { it > 0L } ?: reportedSize
        val item = LibraryItemEntity(
            id = UUID.randomUUID().toString(),
            displayName = originalName.substringBeforeLast('.', originalName),
            originalName = originalName,
            storedPath = destination.absolutePath,
            extension = extension,
            mimeType = resolver.getType(uri),
            sizeBytes = actualSize,
            addedAt = System.currentTimeMillis()
        )
        dao.insertLibraryItem(item)
        item
    } }

    suspend fun renameFile(id: String, newName: String) {
        val cleaned = newName.trim().take(80)
        require(cleaned.isNotBlank()) { "Escribe un nombre válido" }
        dao.renameLibraryItem(id, cleaned)
    }

    suspend fun deleteFile(item: LibraryItemEntity) = withContext(Dispatchers.IO) {
        File(item.storedPath).delete()
        dao.deleteLibraryItem(item.id)
    }

    suspend fun createProject(name: String): MusicProjectEntity {
        val cleaned = name.trim().take(80)
        require(cleaned.isNotBlank()) { "Escribe un nombre para el proyecto" }
        val now = System.currentTimeMillis()
        val project = MusicProjectEntity(
            id = UUID.randomUUID().toString(),
            name = cleaned,
            createdAt = now,
            updatedAt = now
        )
        dao.insertProject(project)
        return project
    }

    suspend fun renameProject(id: String, newName: String) {
        val cleaned = newName.trim().take(80)
        require(cleaned.isNotBlank()) { "Escribe un nombre válido" }
        dao.renameProject(id, cleaned, System.currentTimeMillis())
    }

    suspend fun deleteProject(project: MusicProjectEntity) {
        dao.deleteProject(project.id)
    }

    private fun readMetadata(resolver: ContentResolver, uri: Uri): Pair<String, Long> {
        var name = "archivo_importado"
        var size = 0L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIndex >= 0) name = cursor.getString(nameIndex) ?: name
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
                }
            }
        return name to size
    }
}
