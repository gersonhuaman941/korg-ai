package com.musicstyleai.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musicstyleai.app.data.LibraryItemEntity
import com.musicstyleai.app.data.MusicDatabase
import com.musicstyleai.app.data.MusicProjectEntity
import com.musicstyleai.app.data.MusicRepository
import com.musicstyleai.app.playback.PlaybackController
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MusicRepository(
        application,
        MusicDatabase.getInstance(application).musicDao()
    )
    private val playback = PlaybackController(application)

    val library: StateFlow<List<LibraryItemEntity>> = repository.observeLibrary()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val projects: StateFlow<List<MusicProjectEntity>> = repository.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val playbackState = playback.state

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    fun importFile(uri: Uri) {
        viewModelScope.launch {
            repository.importFile(uri)
                .onSuccess { _message.value = "Importado: ${it.originalName}" }
                .onFailure { _message.value = it.message ?: "No se pudo importar el archivo" }
        }
    }

    fun renameLibraryItem(item: LibraryItemEntity, newName: String) {
        viewModelScope.launch {
            runCatching { repository.renameFile(item.id, newName) }
                .onSuccess { _message.value = "Nombre actualizado" }
                .onFailure { _message.value = it.message ?: "No se pudo cambiar el nombre" }
        }
    }

    fun deleteLibraryItem(item: LibraryItemEntity) {
        viewModelScope.launch {
            runCatching { repository.deleteFile(item) }
                .onSuccess { _message.value = "Archivo eliminado de la biblioteca" }
                .onFailure { _message.value = it.message ?: "No se pudo eliminar" }
        }
    }

    fun createProject(name: String) {
        viewModelScope.launch {
            runCatching { repository.createProject(name) }
                .onSuccess { _message.value = "Proyecto creado: ${it.name}" }
                .onFailure { _message.value = it.message ?: "No se pudo crear el proyecto" }
        }
    }

    fun renameProject(project: MusicProjectEntity, newName: String) {
        viewModelScope.launch {
            runCatching { repository.renameProject(project.id, newName) }
                .onSuccess { _message.value = "Proyecto renombrado" }
                .onFailure { _message.value = it.message ?: "No se pudo renombrar" }
        }
    }

    fun deleteProject(project: MusicProjectEntity) {
        viewModelScope.launch {
            runCatching { repository.deleteProject(project) }
                .onSuccess { _message.value = "Proyecto eliminado" }
                .onFailure { _message.value = it.message ?: "No se pudo eliminar" }
        }
    }

    fun playItem(item: LibraryItemEntity) {
        if (!item.isPlayableAudio) {
            _message.value = when (item.category.name) {
                "MIDI" -> "Abre el Editor MIDI para inspeccionar y reproducir el archivo."
                "STYLES" -> "El archivo STY puede inspeccionarse en el Editor. La reproducción nativa de estilos aún no está implementada."
                else -> "Este formato todavía no tiene reproducción en la fase 1."
            }
            return
        }
        playback.play(File(item.storedPath), item.displayName)
    }

    fun playAudioUri(uri: Uri, displayName: String) {
        viewModelScope.launch {
            runCatching {
                val resolver = getApplication<Application>().contentResolver
                val extension = displayName.substringAfterLast('.', "mp3").lowercase()
                    .filter { it.isLetterOrDigit() }.ifBlank { "mp3" }
                val audioDirectory = File(getApplication<Application>().cacheDir, "audio-preview").apply { mkdirs() }
                val cached = File(audioDirectory, "preview_${System.currentTimeMillis()}.$extension")
                resolver.openInputStream(uri)?.use { input ->
                    cached.outputStream().use { output -> input.copyTo(output) }
                } ?: error("No se pudo abrir el audio seleccionado.")
                require(cached.length() > 0L) { "El archivo de audio está vacío." }
                playback.play(cached, displayName)
            }.onFailure {
                _message.value = "No se pudo reproducir la canción: ${it.message}"
            }
        }
    }

    fun togglePlayback() = playback.toggle()
    fun seekPlayback(positionMs: Long) = playback.seekTo(positionMs)
    fun stopPlayback() = playback.stop()

    fun consumeMessage() {
        _message.value = null
    }

    override fun onCleared() {
        playback.release()
        super.onCleared()
    }
}
