package com.musicstyleai.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "library_items")
data class LibraryItemEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val originalName: String,
    val storedPath: String,
    val extension: String,
    val mimeType: String?,
    val sizeBytes: Long,
    val addedAt: Long
) {
    val category: LibraryCategory
        get() = when (extension.lowercase()) {
            "mp3", "wav", "m4a", "aac", "flac", "ogg", "opus", "amr" -> LibraryCategory.AUDIO
            "mid", "midi" -> LibraryCategory.MIDI
            "sty", "set", "zip" -> LibraryCategory.STYLES
            else -> LibraryCategory.OTHER
        }

    val isPlayableAudio: Boolean
        get() = category == LibraryCategory.AUDIO
}

enum class LibraryCategory(val label: String) {
    ALL("Todos"), AUDIO("Audio"), MIDI("MIDI"), STYLES("Estilos"), OTHER("Otros")
}
