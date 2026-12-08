package com.musicstyleai.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import android.widget.Toast
import com.musicstyleai.app.korg.KorgStyleInspector
import com.musicstyleai.app.audio.SoundFontInspector
import com.musicstyleai.app.audio.SoundFontReport
import com.musicstyleai.app.audio.FluidSynthAudioEngine
import com.musicstyleai.app.audio.GeneralUserSoundFont
import java.io.File
import com.musicstyleai.app.korg.KorgStyleReport
import com.musicstyleai.app.midi.MidiFileInfo
import com.musicstyleai.app.midi.MidiNote
import com.musicstyleai.app.midi.MidiTrackInfo
import com.musicstyleai.app.midi.StandardMidiEditorWriter
import com.musicstyleai.app.midi.StandardMidiReader
import com.musicstyleai.app.midi.MidiPreviewPlayer
import com.musicstyleai.app.midi.AndroidUsbMidiController
import com.musicstyleai.app.midi.MidiInputRecorder
import android.os.Handler
import android.os.Looper
import java.util.concurrent.atomic.AtomicReference
import android.media.midi.MidiDeviceInfo

private val editorBackground = Color(0xFF101827)
private val editorPanel = Color(0xFF1A2638)
private val editorMuted = Color(0xFFB5C3D5)
private val editorAccent = Color(0xFF65D5E8)

@Composable
fun EditorLabScreen() {
    val context = LocalContext.current
    var sourceInfo by remember { mutableStateOf<MidiFileInfo?>(null) }
    var editedTracks by remember { mutableStateOf<List<MidiTrackInfo>>(emptyList()) }
    var styleReport by remember { mutableStateOf<KorgStyleReport?>(null) }
    var soundFontReport by remember { mutableStateOf<SoundFontReport?>(null) }
    var soundFontName by remember { mutableStateOf("") }
    var soundFontFile by remember { mutableStateOf<File?>(null) }
    var synthStatus by remember { mutableStateOf("FluidSynth: instala el banco de sonidos para comenzar") }
    var downloadingSoundFont by remember { mutableStateOf(false) }
    var soundFontDownloadProgress by remember { mutableStateOf(0f) }
    val soundFontScope = rememberCoroutineScope()
    val fluidEngine = remember { FluidSynthAudioEngine() }
    var errorText by remember { mutableStateOf<String?>(null) }
    var selectedFileName by remember { mutableStateOf("") }
    var selectedTrack by remember { mutableStateOf(0) }
    var selectedNote by remember { mutableStateOf<Int?>(null) }
    var selectedNotes by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var multiSelectEnabled by remember { mutableStateOf(false) }
    var tempo by remember { mutableStateOf(120f) }
    var pendingMidi by remember { mutableStateOf<ByteArray?>(null) }
    var previewVolume by remember { mutableStateOf(0.65f) }
    var quantizeDivision by remember { mutableStateOf("Semicorchea") }
    val previewPlayer = remember { MidiPreviewPlayer() }
    val usbMidi = remember(context) { AndroidUsbMidiController(context) }
    var usbDevices by remember { mutableStateOf<List<MidiDeviceInfo>>(emptyList()) }
    var selectedUsbDevice by remember { mutableStateOf<MidiDeviceInfo?>(null) }
    var usbStatus by remember { mutableStateOf("MIDI USB no conectado") }
    var usbConnected by remember { mutableStateOf(false) }
    var liveRecorder by remember { mutableStateOf<MidiInputRecorder?>(null) }
    var liveEventCount by remember { mutableStateOf(0) }
    var liveNoteCount by remember { mutableStateOf(0) }
    var liveLastEvent by remember { mutableStateOf("Sin mensajes recibidos") }
    var quantizeLiveRecording by remember { mutableStateOf(false) }
    val recorderRef = remember { AtomicReference<MidiInputRecorder?>(null) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    LaunchedEffect(Unit) {
        val cached = GeneralUserSoundFont.cachedFile(context)
        if (cached.isFile) {
            runCatching {
                val report = withContext(kotlinx.coroutines.Dispatchers.IO) {
                    SoundFontInspector.inspect(cached.readBytes())
                }
                soundFontReport = report
                soundFontName = GeneralUserSoundFont.FILE_NAME
                soundFontFile = cached
                fluidEngine.loadSoundFont(cached)
                synthStatus = fluidEngine.status
            }.onFailure {
                synthStatus = "Banco guardado, pero no se pudo cargar: ${it.message}"
            }
        }
    }
    DisposableEffect(previewPlayer, usbMidi, fluidEngine) {
        onDispose { previewPlayer.stop(); usbMidi.close(); fluidEngine.close() }
    }

    val midiPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("No se pudo leer el archivo MIDI.")
            StandardMidiReader.read(bytes)
        }.onSuccess { info ->
            sourceInfo = info
            editedTracks = info.tracks
            selectedTrack = 0
            selectedNote = info.tracks.firstOrNull()?.notes?.indices?.firstOrNull()
            selectedNotes = selectedNote?.let { setOf(it) } ?: emptySet()
            tempo = (info.tempoBpm ?: 120.0).toFloat().coerceIn(20f, 300f)
            styleReport = null
            selectedFileName = uri.lastPathSegment ?: "Archivo MIDI"
            errorText = null
        }.onFailure { errorText = it.message ?: "No se pudo analizar el MIDI." }

    }
    val soundFontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("No se pudo leer el SoundFont.")
            require(bytes.size <= 128 * 1024 * 1024) {
                "El SoundFont supera el límite de importación de 128 MB."
            }
            val report = SoundFontInspector.inspect(bytes)
            val directory = File(context.filesDir, "soundfonts").apply { mkdirs() }
            val destination = File(directory, "soundfont_${System.currentTimeMillis()}.sf2")
            destination.writeBytes(bytes)
            report to destination
        }.onSuccess { (report, file) ->
            soundFontReport = report
            soundFontName = uri.lastPathSegment ?: file.name
            soundFontFile = file
            synthStatus = "SoundFont importado. Pulsa Cargar en FluidSynth."
            errorText = null
        }.onFailure {
            errorText = "No se pudo importar el SoundFont: ${it.message}"
        }
    }
    val stylePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("No se pudo leer el archivo de estilo.")
            KorgStyleInspector.inspect(bytes)
        }.onSuccess {
            styleReport = it
            sourceInfo = null
            editedTracks = emptyList()
            selectedFileName = uri.lastPathSegment ?: "Archivo STY"
            errorText = null
        }.onFailure { errorText = it.message ?: "No se pudo inspeccionar el estilo." }
    }
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/midi")) { uri ->
        if (uri != null && pendingMidi != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(pendingMidi!!) }
                ?: error("Android no pudo crear el archivo MIDI.")
        }.onSuccess {
            Toast.makeText(context, "MIDI exportado correctamente", Toast.LENGTH_LONG).show()
        }.onFailure {
            Toast.makeText(context, "Error al exportar: ${it.message}", Toast.LENGTH_LONG).show()
        }
        pendingMidi = null
    }

    val track = editedTracks.getOrNull(selectedTrack)
    val notes = track?.notes.orEmpty()
    val activeNote = selectedNote?.let { notes.getOrNull(it) }

    Column(
        Modifier.fillMaxSize().background(editorBackground).padding(14.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("EDITOR MIDI", fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        Text("Piano Roll táctil · edición local · sin conexión", color = editorMuted, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { midiPicker.launch(arrayOf("audio/midi", "audio/x-midi", "application/octet-stream")) }, modifier = Modifier.weight(1f)) {
                Text("Abrir MIDI")
            }
            Button(onClick = { stylePicker.launch(arrayOf("*/*")) }, modifier = Modifier.weight(1f)) {
                Text("Inspeccionar STY")
            }
        }
        Button(onClick = { soundFontPicker.launch(arrayOf("application/octet-stream", "audio/x-soundfont", "*/*")) }, modifier = Modifier.fillMaxWidth()) {
            Text("Analizar SoundFont SF2")
        }
        Button(
            onClick = {
                if (!downloadingSoundFont) {
                    downloadingSoundFont = true
                    soundFontScope.launch {
                        synthStatus = "Descargando GeneralUser GS 2.0.3…"
                        try {
                            val file = GeneralUserSoundFont.obtain(context) {
                                soundFontDownloadProgress = it
                            }
                            val report = withContext(kotlinx.coroutines.Dispatchers.IO) {
                                SoundFontInspector.inspect(file.readBytes())
                            }
                            soundFontReport = report
                            soundFontName = GeneralUserSoundFont.FILE_NAME
                            soundFontFile = file
                            fluidEngine.loadSoundFont(file)
                            synthStatus = fluidEngine.status
                        } catch (error: Throwable) {
                            synthStatus = "No se pudo instalar el banco de sonidos: ${error.message}"
                        } finally {
                            downloadingSoundFont = false
                        }
                    }
                }
            },
            enabled = !downloadingSoundFont,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (downloadingSoundFont) "Descargando sonidos… ${(soundFontDownloadProgress * 100).toInt()}%"
                else "Descargar e instalar sonidos General MIDI"
            )
        }
        soundFontReport?.let { report ->
            Card(colors = CardDefaults.cardColors(containerColor = editorPanel)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("SoundFont: $soundFontName", color = editorAccent, fontWeight = FontWeight.Bold)
                    Text("Versión: ${report.version ?: "No identificada"} · Presets: ${report.presets.size}", color = Color.White, fontSize = 12.sp)
                    Text("Datos de muestras: ${report.sampleDataBytes / 1024} KB", color = editorMuted, fontSize = 11.sp)
                    Button(
                        onClick = {
                            val file = soundFontFile
                            if (file == null) {
                                synthStatus = "Importa primero un archivo SF2."
                            } else {
                                val loaded = runCatching { fluidEngine.loadSoundFont(file) }
                                    .getOrElse {
                                        synthStatus = "Error al cargar SF2: ${it.message}"
                                        false
                                    }
                                if (loaded) synthStatus = fluidEngine.status
                                else if (synthStatus.startsWith("SoundFont importado")) synthStatus = fluidEngine.status
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Cargar SoundFont en FluidSynth") }
                    Text(
                        synthStatus,
                        color = if (fluidEngine.isReady) Color(0xFF8FE3B0) else Color(0xFFFFD18A),
                        fontSize = 10.sp
                    )
                    Text("Pruebas de instrumentos General MIDI", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                val ok = fluidEngine.auditionPreset(bank = 0, program = 0, channel = 0, pitch = 60)
                                synthStatus = if (ok) "Prueba de piano: GM programa 1, nota C4." else fluidEngine.status
                            },
                            enabled = fluidEngine.isReady,
                            modifier = Modifier.weight(1f)
                        ) { Text("Piano") }
                        Button(
                            onClick = {
                                val ok = fluidEngine.auditionPreset(bank = 128, program = 0, channel = 9, pitch = 36)
                                synthStatus = if (ok) "Prueba de batería: canal 10, bombo GM." else fluidEngine.status
                            },
                            enabled = fluidEngine.isReady,
                            modifier = Modifier.weight(1f)
                        ) { Text("Batería") }
                        Button(
                            onClick = {
                                val ok = fluidEngine.auditionPreset(bank = 0, program = 32, channel = 1, pitch = 40)
                                synthStatus = if (ok) "Prueba de bajo: GM programa 33, nota E2." else fluidEngine.status
                            },
                            enabled = fluidEngine.isReady,
                            modifier = Modifier.weight(1f)
                        ) { Text("Bajo") }
                    }
                    Text("Presets detectados (banco y programa según el SF2):", color = editorMuted, fontSize = 10.sp)
                    report.presets.take(8).forEach { preset ->
                        TextButton(
                            onClick = {
                                val ok = fluidEngine.program(0, preset.bank, preset.program)
                                synthStatus = if (ok) "Preset aplicado al canal 1: ${preset.name}" else fluidEngine.status
                            }
                        ) {
                            Text("Banco ${preset.bank} · Programa ${preset.program}: ${preset.name}", color = editorMuted, fontSize = 10.sp)
                        }
                    }
                    report.warnings.forEach { Text(it, color = Color(0xFFFFD18A), fontSize = 10.sp) }
                }
            }
        }
        errorText?.let {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF512B32))) {
                Text(it, modifier = Modifier.padding(12.dp), color = Color.White)
            }
        }
        if (sourceInfo != null) {
            Text(selectedFileName, color = editorAccent, fontSize = 12.sp)
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Tempo ${tempo.toInt()} BPM", color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(12.dp))
                Slider(
                    value = tempo,
                    onValueChange = { tempo = it },
                    valueRange = 20f..300f,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val ok = fluidEngine.playMidi(editedTracks, tempo.toDouble(), sourceInfo?.ticksPerQuarter ?: 480)
                        synthStatus = if (ok) "Reproduciendo MIDI con SoundFont." else fluidEngine.status
                    },
                    enabled = fluidEngine.isReady,
                    modifier = Modifier.weight(1f)
                ) { Text("▶ Reproducir SF2") }
                Button(
                    onClick = { fluidEngine.stopSequence(); synthStatus = "Reproducción SF2 detenida." },
                    modifier = Modifier.weight(1f)
                ) { Text("■ Detener SF2") }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                editedTracks.forEachIndexed { index, item ->
                    FilterChip(
                        selected = selectedTrack == index,
                        onClick = { selectedTrack = index; selectedNote = null; selectedNotes = emptySet() },
                        label = { Text(item.name.ifBlank { "Pista ${index + 1}" }) }
                    )
                }
            }
            Text("Piano Roll · toca una nota para seleccionarla, arrástrala para moverla o toca una celda vacía para crearla", color = editorMuted, fontSize = 11.sp)
            PianoRoll(
                notes = notes,
                ppq = sourceInfo?.ticksPerQuarter ?: 480,
                selectedIndex = selectedNote,
                selectedIndices = selectedNotes,
                onSelect = { index ->
                    if (multiSelectEnabled) {
                        selectedNotes = if (index in selectedNotes) selectedNotes - index else selectedNotes + index
                        selectedNote = if (index in selectedNotes) index else selectedNotes.lastOrNull()
                    } else {
                        selectedNote = index
                        selectedNotes = setOf(index)
                    }
                },
                onMove = { index, targetTick, targetPitch ->
                    val current = editedTracks.getOrNull(selectedTrack) ?: return@PianoRoll
                    if (index in current.notes.indices) {
                        val changed = current.notes.toMutableList()
                        val anchor = changed[index]
                        val tickDelta = targetTick - anchor.startTick
                        val pitchDelta = targetPitch - anchor.pitch
                        val moving = if (index in selectedNotes && selectedNotes.size > 1) selectedNotes else setOf(index)
                        moving.forEach { movingIndex ->
                            if (movingIndex in changed.indices) {
                                val note = changed[movingIndex]
                                changed[movingIndex] = note.copy(
                                    startTick = (note.startTick + tickDelta).coerceAtLeast(0),
                                    pitch = (note.pitch + pitchDelta).coerceIn(0, 127)
                                )
                            }
                        }
                        editedTracks = editedTracks.toMutableList().also {
                            it[selectedTrack] = current.copy(notes = changed, noteCount = changed.size)
                        }
                        selectedNote = index
                    }
                },
                onResize = { index, targetDuration ->
                    val current = editedTracks.getOrNull(selectedTrack) ?: return@PianoRoll
                    if (index in current.notes.indices) {
                        val changed = current.notes.toMutableList()
                        changed[index] = changed[index].copy(durationTicks = targetDuration.coerceAtLeast(30))
                        editedTracks = editedTracks.toMutableList().also {
                            it[selectedTrack] = current.copy(notes = changed, noteCount = changed.size)
                        }
                        selectedNote = index
                    }
                },
                onAdd = { pitch, tick ->
                    val current = editedTracks.getOrNull(selectedTrack) ?: return@PianoRoll
                    val updated = current.notes + MidiNote(
                        channel = current.channels.firstOrNull() ?: 0,
                        pitch = pitch.coerceIn(0, 127),
                        velocity = 96,
                        startTick = tick.coerceAtLeast(0),
                        durationTicks = ((sourceInfo?.ticksPerQuarter ?: 480) / 2).toLong()
                    )
                    editedTracks = editedTracks.toMutableList().also {
                        it[selectedTrack] = current.copy(notes = updated, noteCount = updated.size)
                    }
                    selectedNote = updated.lastIndex
                }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Button(onClick = {
                    previewPlayer.play(editedTracks.flatMap { it.notes }, tempo.toDouble(), sourceInfo?.ticksPerQuarter ?: 480, previewVolume)
                }, modifier = Modifier.weight(1f)) { Text("▶ Reproducir") }
                Button(onClick = { previewPlayer.stop() }, modifier = Modifier.weight(1f)) { Text("■ Detener") }
            }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Volumen ${ (previewVolume * 100).toInt()}%", color = Color.White, fontSize = 11.sp)
                Slider(value = previewVolume, onValueChange = { previewVolume = it }, valueRange = 0f..1f, modifier = Modifier.weight(1f))
            }
            Text("Vista previa básica anterior (no es SoundFont). Para instrumentos reales usa los controles SF2 de arriba.", color = Color(0xFFFFD18A), fontSize = 10.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = {
                    usbDevices = usbMidi.listUsbInputDevices()
                    if (usbDevices.isEmpty()) usbStatus = "No se detectaron dispositivos MIDI USB con entrada."
                    else {
                        selectedUsbDevice = usbDevices.first()
                        usbStatus = "Dispositivo MIDI USB detectado."
                    }
                }, modifier = Modifier.weight(1f)) { Text("Buscar USB MIDI") }
                Button(
                    onClick = {
                        val device = selectedUsbDevice
                        if (device == null) usbStatus = "Primero busca y selecciona un dispositivo."
                        else usbMidi.connect(
                            device,
                            onIncoming = { data, timestamp ->
                                recorderRef.get()?.onSend(data, 0, data.size, timestamp)
                            }
                        ) { ok, message ->
                            usbConnected = ok
                            usbStatus = message
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Conectar") }
            }
            usbDevices.forEach { device ->
                val deviceName = device.properties.getString(MidiDeviceInfo.PROPERTY_NAME) ?: "Dispositivo MIDI ${device.id}"
                FilterChip(
                    selected = selectedUsbDevice?.id == device.id,
                    onClick = { selectedUsbDevice = device },
                    label = { Text(deviceName, fontSize = 10.sp) }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = {
                        val note = activeNote
                        if (note == null || !usbMidi.sendNoteOn(note.channel, note.pitch, note.velocity)) usbStatus = "No se pudo enviar Note On."
                        else usbStatus = "Nota enviada al dispositivo MIDI."
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Enviar nota") }
                Button(
                    onClick = {
                        val note = activeNote
                        if (note == null || !usbMidi.sendNoteOff(note.channel, note.pitch)) usbStatus = "No se pudo enviar Note Off."
                        else usbStatus = "Note Off enviado."
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Soltar nota") }
            }
            Text(usbStatus, color = editorMuted, fontSize = 10.sp)
            FilterChip(
                selected = quantizeLiveRecording,
                onClick = { quantizeLiveRecording = !quantizeLiveRecording },
                label = { Text(if (quantizeLiveRecording) "Cuantizar grabación: activado" else "Cuantizar grabación: desactivado") }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = {
                        if (!usbConnected) {
                            usbStatus = "Conecta primero el KORG PA300 por USB-MIDI."
                        } else {
                            val recorder = MidiInputRecorder(
                                ppq = sourceInfo?.ticksPerQuarter ?: 480,
                                tempoBpm = tempo.toDouble()
                            ) { event ->
                                mainHandler.post {
                                    liveEventCount++
                                    liveLastEvent = event.label
                                }
                            }
                            recorder.start()
                            recorderRef.set(recorder)
                            liveRecorder = recorder
                            liveEventCount = 0
                            liveNoteCount = 0
                            usbStatus = "Grabación MIDI en tiempo real iniciada."
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = liveRecorder == null
                ) { Text("● Grabar MIDI") }
                Button(
                    onClick = {
                        val recorder = recorderRef.getAndSet(null)
                        if (recorder == null) {
                            usbStatus = "No hay una grabación activa."
                        } else {
                            val rawTrack = recorder.stop()
                            val ppq = sourceInfo?.ticksPerQuarter ?: 480
                            val divisor = when (quantizeDivision) {
                                "Negra" -> 1
                                "Corchea" -> 2
                                "Tresillo" -> 3
                                else -> 4
                            }
                            val grid = (ppq / divisor).coerceAtLeast(1).toLong()
                            val recordedTrack = if (quantizeLiveRecording) {
                                rawTrack.copy(notes = rawTrack.notes.map { note ->
                                    val start = ((note.startTick + grid / 2) / grid) * grid
                                    val end = ((note.startTick + note.durationTicks + grid / 2) / grid) * grid
                                    note.copy(startTick = start, durationTicks = (end - start).coerceAtLeast(1))
                                })
                            } else rawTrack
                            liveNoteCount = recordedTrack.notes.size
                            if (recordedTrack.notes.isNotEmpty() || recordedTrack.otherEvents.isNotEmpty()) {
                                val nextIndex = editedTracks.size
                                editedTracks = editedTracks + recordedTrack.copy(
                                    index = nextIndex,
                                    name = "Grabación ${nextIndex + 1}",
                                    noteCount = recordedTrack.notes.size
                                )
                                sourceInfo = sourceInfo ?: MidiFileInfo(
                                    format = 1,
                                    trackCount = editedTracks.size,
                                    ticksPerQuarter = 480,
                                    tempoBpm = tempo.toDouble(),
                                    tracks = editedTracks
                                )
                                selectedTrack = nextIndex
                                selectedNote = recordedTrack.notes.indices.firstOrNull()
                                selectedNotes = selectedNote?.let { setOf(it) } ?: emptySet()
                                usbStatus = "Grabación añadida como pista ${nextIndex + 1}."
                            } else {
                                usbStatus = "No se recibieron notas ni eventos MIDI grabables."
                            }
                            liveRecorder = null
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = liveRecorder != null
                ) { Text("■ Detener y guardar") }
            }
            Text(
                "Mensajes recibidos: $liveEventCount · Notas grabadas: $liveNoteCount · Último: $liveLastEvent",
                color = editorMuted,
                fontSize = 10.sp
            )
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                FilterChip(selected = multiSelectEnabled, onClick = { multiSelectEnabled = !multiSelectEnabled }, label = { Text(if (multiSelectEnabled) "Selección múltiple activada" else "Selección múltiple") })
                Text("${selectedNotes.size} nota(s) seleccionada(s)", color = editorMuted, fontSize = 10.sp)
            }
            Text(
                activeNote?.let { "Seleccionada: ${noteName(it.pitch)} · inicio ${it.startTick} · duración ${it.durationTicks} · velocidad ${it.velocity}" }
                    ?: "Ninguna nota seleccionada",
                color = editorAccent,
                fontSize = 11.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EditButton("− tono") { updateSelectedNote(editedTracks, selectedTrack, selectedNote) { it.copy(pitch = (it.pitch - 1).coerceAtLeast(0)) }?.let { editedTracks = it } }
                EditButton("+ tono") { updateSelectedNote(editedTracks, selectedTrack, selectedNote) { it.copy(pitch = (it.pitch + 1).coerceAtMost(127)) }?.let { editedTracks = it } }
                EditButton("− tiempo") { updateSelectedNote(editedTracks, selectedTrack, selectedNote) { it.copy(startTick = (it.startTick - 120).coerceAtLeast(0)) }?.let { editedTracks = it } }
                EditButton("+ tiempo") { updateSelectedNote(editedTracks, selectedTrack, selectedNote) { it.copy(startTick = it.startTick + 120) }?.let { editedTracks = it } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EditButton("Más duración") { updateSelectedNote(editedTracks, selectedTrack, selectedNote) { it.copy(durationTicks = (it.durationTicks + 120).coerceAtMost(3840)) }?.let { editedTracks = it } }
                EditButton("Menos duración") { updateSelectedNote(editedTracks, selectedTrack, selectedNote) { it.copy(durationTicks = (it.durationTicks - 120).coerceAtLeast(30)) }?.let { editedTracks = it } }
                EditButton("Velocidad +") { updateSelectedNote(editedTracks, selectedTrack, selectedNote) { it.copy(velocity = (it.velocity + 8).coerceAtMost(127)) }?.let { editedTracks = it } }
                EditButton("Velocidad −") { updateSelectedNote(editedTracks, selectedTrack, selectedNote) { it.copy(velocity = (it.velocity - 8).coerceAtLeast(1)) }?.let { editedTracks = it } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Negra", "Corchea", "Semicorchea", "Tresillo").forEach { division ->
                    FilterChip(selected = quantizeDivision == division, onClick = { quantizeDivision = division }, label = { Text(division, fontSize = 9.sp) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val info = sourceInfo ?: return@Button
                        val current = editedTracks.getOrNull(selectedTrack) ?: return@Button
                        val divisor = when (quantizeDivision) { "Negra" -> 1; "Corchea" -> 2; "Tresillo" -> 3; else -> 4 }
                        val grid = (info.ticksPerQuarter / divisor).coerceAtLeast(1).toLong()
                        val snapped = current.notes.map { note ->
                            note.copy(startTick = ((note.startTick + grid / 2) / grid) * grid)
                        }
                        editedTracks = editedTracks.toMutableList().also {
                            it[selectedTrack] = current.copy(notes = snapped, noteCount = snapped.size)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Cuantizar pista") }
                Button(
                    onClick = {
                        val current = editedTracks.getOrNull(selectedTrack) ?: return@Button
                        val idx = selectedNote ?: return@Button
                        if (idx in current.notes.indices) {
                            val note = current.notes[idx]
                            val changed = current.notes.toMutableList().also {
                                it[idx] = note.copy(startTick = (note.startTick + 120).coerceAtLeast(0))
                            }
                            editedTracks = editedTracks.toMutableList().also {
                                it[selectedTrack] = current.copy(notes = changed, noteCount = changed.size)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Desplazar +") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val current = editedTracks.getOrNull(selectedTrack) ?: return@Button
                        val indices = (if (selectedNotes.isNotEmpty()) selectedNotes else (selectedNote?.let { setOf(it) } ?: emptySet()))
                            .filter { it in current.notes.indices }.sortedDescending()
                        if (indices.isNotEmpty()) {
                            val changed = current.notes.toMutableList()
                            indices.forEach { changed.removeAt(it) }
                            editedTracks = editedTracks.toMutableList().also { it[selectedTrack] = current.copy(notes = changed, noteCount = changed.size) }
                            selectedNote = null
                            selectedNotes = emptySet()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Eliminar nota") }
                Button(
                    onClick = {
                        val info = sourceInfo ?: return@Button
                        runCatching { StandardMidiEditorWriter.write(editedTracks, tempo.toDouble(), info.ticksPerQuarter) }
                            .onSuccess { pendingMidi = it; exportPicker.launch("MUSIC_STYLE_AI_Editado.mid") }
                            .onFailure { errorText = it.message ?: "No se pudo exportar." }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Exportar MIDI") }
            }
            Text(
                "La exportación conserva notas y eventos adicionales reconocidos (CC, programas, pitch bend, SysEx y metadatos). Los mapas de tempo con varios cambios y eventos no reconocidos todavía pueden perderse.",
                color = Color(0xFFFFD18A), fontSize = 10.sp, lineHeight = 14.sp
            )
        } else if (styleReport != null) {
            StyleReportCard(selectedFileName, styleReport!!)
        } else {
            Card(colors = CardDefaults.cardColors(containerColor = editorPanel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Comienza importando un archivo MIDI", fontWeight = FontWeight.Bold, color = Color.White)
                    Text("El editor permite seleccionar, crear, mover, transponer, cambiar duración y velocidad de notas, y exportar un nuevo MIDI tipo 1.", color = editorMuted, fontSize = 12.sp)
                    Text("El inspector STY es de solo lectura y todavía no genera estilos Korg.", color = Color(0xFFFFD18A), fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun EditButton(label: String, action: () -> Unit) {
    Button(onClick = action, modifier = Modifier.height(38.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
        Text(label, fontSize = 10.sp)
    }
}

@Composable
private fun PianoRoll(
    notes: List<MidiNote>,
    ppq: Int,
    selectedIndex: Int?,
    selectedIndices: Set<Int>,
    onSelect: (Int) -> Unit,
    onMove: (Int, Long, Int) -> Unit,
    onResize: (Int, Long) -> Unit,
    onAdd: (Int, Long) -> Unit
) {
    val lowPitch = 36
    val highPitch = 96
    val maxTick = (ppq * 16).toLong()
    var zoom by remember { mutableStateOf(1f) }
    val horizontalState = rememberScrollState()
    val verticalState = rememberScrollState()
    val latestNotes by rememberUpdatedState(notes)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnMove by rememberUpdatedState(onMove)
    val latestOnResize by rememberUpdatedState(onResize)
    val latestOnAdd by rememberUpdatedState(onAdd)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("Zoom ${"%.1f".format(zoom)}×", color = editorMuted, fontSize = 11.sp)
            Slider(value = zoom, onValueChange = { zoom = it }, valueRange = 0.75f..2.5f, modifier = Modifier.weight(1f))
        }
        Text("Compases 1–4 · notas Do2–Do7 · desliza para recorrer", color = editorMuted, fontSize = 10.sp)
        Row(Modifier.fillMaxWidth().height(330.dp)) {
            Column(
                Modifier.width(42.dp).height(600.dp).verticalScroll(verticalState)
                    .background(Color(0xFF172338)),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                for (pitch in highPitch downTo lowPitch) {
                    Text(
                        noteName(pitch).replace("♯", "#"),
                        color = if (pitch % 12 in listOf(0, 2, 4, 5, 7, 9, 11)) Color.White else editorMuted,
                        fontSize = 8.sp,
                        modifier = Modifier.padding(start = 2.dp)
                    )
                }
            }
            androidx.compose.foundation.layout.Box(
                Modifier.weight(1f).verticalScroll(verticalState).horizontalScroll(horizontalState)
            ) {
                Canvas(
                    Modifier.width((850 * zoom).dp).height(600.dp)
                        .background(Color(0xFF0B1220), RoundedCornerShape(8.dp))
                        .pointerInput(ppq, zoom) {
                            detectTapGestures { point ->
                                val columnTick = (point.x / size.width).coerceIn(0f, 0.999f) * maxTick
                                val pitch = (highPitch - (point.y / size.height * (highPitch - lowPitch + 1)).toInt()).coerceIn(lowPitch, highPitch)
                                val hit = latestNotes.indices.firstOrNull { index ->
                                    val n = latestNotes[index]
                                    val x1 = (n.startTick.toFloat() / maxTick) * size.width
                                    val x2 = ((n.startTick + n.durationTicks).toFloat() / maxTick) * size.width
                                    val y = ((highPitch - n.pitch).toFloat() / (highPitch - lowPitch + 1)) * size.height
                                    point.x >= x1 - 4f && point.x <= max(x1 + 12f, x2) && kotlin.math.abs(point.y - y) <= size.height / (highPitch - lowPitch + 1)
                                }
                                if (hit != null) latestOnSelect(hit) else latestOnAdd(pitch, columnTick.toLong())
                            }
                        }
                        .pointerInput(ppq, zoom) {
                            var draggedIndex: Int? = null
                            var baseTick = 0L
                            var basePitch = 60
                            var baseDuration = 120L
                            var resizing = false
                            var totalX = 0f
                            var totalY = 0f
                            detectDragGestures(
                                onDragStart = { point ->
                                    draggedIndex = latestNotes.indices.firstOrNull { index ->
                                        val n = latestNotes[index]
                                        val x1 = (n.startTick.toFloat() / maxTick) * size.width
                                        val x2 = ((n.startTick + n.durationTicks).toFloat() / maxTick) * size.width
                                        val y = ((highPitch - n.pitch).toFloat() / (highPitch - lowPitch + 1)) * size.height
                                        point.x in (x1 - 8f)..(max(x1 + 14f, x2 + 4f)) &&
                                            kotlin.math.abs(point.y - y) <= size.height / (highPitch - lowPitch + 1) * 1.5f
                                    }
                                    draggedIndex?.let { index ->
                                        val note = latestNotes[index]
                                        baseTick = note.startTick
                                        basePitch = note.pitch
                                        baseDuration = note.durationTicks
                                        val noteEndX = ((note.startTick + note.durationTicks).toFloat() / maxTick) * size.width
                                        resizing = point.x >= noteEndX - 12f
                                        totalX = 0f
                                        totalY = 0f
                                        latestOnSelect(index)
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    val index = draggedIndex
                                    if (index != null) {
                                        change.consume()
                                        totalX += dragAmount.x
                                        totalY += dragAmount.y
                                        val tickDelta = (totalX / size.width * maxTick).toLong()
                                        if (resizing) {
                                            latestOnResize(index, baseDuration + tickDelta)
                                        } else {
                                            val pitchDelta = (-totalY / (size.height / (highPitch - lowPitch + 1))).toInt()
                                            latestOnMove(index, baseTick + tickDelta, basePitch + pitchDelta)
                                        }
                                    }
                                },
                                onDragEnd = { draggedIndex = null },
                                onDragCancel = { draggedIndex = null }
                            )
                        }
                ) {
                    val rowHeight = size.height / (highPitch - lowPitch + 1)
                    val colWidth = size.width / 64f
                    for (row in 0..(highPitch - lowPitch)) {
                        val y = row * rowHeight
                        drawLine(Color(0xFF263449), Offset(0f, y), Offset(size.width, y), 1f)
                    }
                    for (col in 0..64) {
                        val x = col * colWidth
                        val color = if (col % 16 == 0) Color(0xFF60758E) else Color(0xFF263449)
                        drawLine(color, Offset(x, 0f), Offset(x, size.height), if (col % 16 == 0) 2f else 1f)
                    }
                    notes.forEachIndexed { index, note ->
                        if (note.pitch in lowPitch..highPitch) {
                            val x = (note.startTick.toFloat() / maxTick) * size.width
                            val y = (highPitch - note.pitch) * rowHeight
                            val w = (note.durationTicks.toFloat() / maxTick * size.width).coerceAtLeast(5f)
                            drawRect(
                                color = if (index == selectedIndex || index in selectedIndices) Color(0xFFFFC857) else Color(0xFF55C7D9),
                                topLeft = Offset(x, y + 1f),
                                size = Size(w.coerceAtMost((size.width - x).coerceAtLeast(2f)).coerceAtLeast(2f), (rowHeight - 2f).coerceAtLeast(2f))
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun updateSelectedNote(
    tracks: List<MidiTrackInfo>,
    trackIndex: Int,
    noteIndex: Int?,
    transform: (MidiNote) -> MidiNote
): List<MidiTrackInfo>? {
    val track = tracks.getOrNull(trackIndex) ?: return null
    val index = noteIndex ?: return null
    if (index !in track.notes.indices) return null
    val updatedNotes = track.notes.toMutableList().also { it[index] = transform(it[index]) }
    return tracks.toMutableList().also { it[trackIndex] = track.copy(notes = updatedNotes, noteCount = updatedNotes.size) }
}

@Composable
private fun StyleReportCard(fileName: String, report: KorgStyleReport) {
    Card(colors = CardDefaults.cardColors(containerColor = editorPanel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("Inspección de estilo Korg", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White)
            Text(fileName, color = editorAccent, fontSize = 12.sp)
            Text("Tamaño: ${report.fileSize} bytes", color = Color.White)
            Text("Firma: ${report.signature ?: "No reconocida"} · posición: ${report.signatureOffset ?: "—"}", color = Color.White)
            Text("Cabecera hexadecimal:", fontWeight = FontWeight.SemiBold, color = Color.White)
            Text(report.headerHex, color = editorMuted, fontSize = 10.sp)
            report.headerObservations.forEach { Text(it, color = Color(0xFF9EDCE8), fontSize = 10.sp) }
            Text("Etiquetas encontradas", fontWeight = FontWeight.Bold, color = Color.White)
            report.printableLabels.take(25).forEach { Text("• $it", fontSize = 12.sp, color = editorMuted) }
            report.warnings.forEach { Text("Aviso: $it", color = Color(0xFFFFD18A), fontSize = 11.sp) }
        }
    }
}

private fun noteName(midi: Int): String {
    val names = listOf("Do", "Do♯", "Re", "Re♯", "Mi", "Fa", "Fa♯", "Sol", "Sol♯", "La", "La♯", "Si")
    return "${names[midi % 12]}${midi / 12 - 1}"
}
