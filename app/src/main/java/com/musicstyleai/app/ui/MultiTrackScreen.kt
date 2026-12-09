package com.musicstyleai.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.musicstyleai.app.multitrack.MultiTrackEngine
import com.musicstyleai.app.multitrack.AutomationLane
import com.musicstyleai.app.multitrack.AutomationPoint
import com.musicstyleai.app.multitrack.AutomationParameter
import com.musicstyleai.app.multitrack.AudioRegion
import com.musicstyleai.app.multitrack.RegionEditor
import com.musicstyleai.app.audio.DspSettings
import com.musicstyleai.app.ui.theme.AccentBlue
import com.musicstyleai.app.ui.theme.Panel
import com.musicstyleai.app.ui.theme.TextSecondary
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.concurrent.thread
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun MultiTrackScreen() {
    val context = LocalContext.current
    val engine = remember { MultiTrackEngine(File(context.filesDir, "multitrack")) }
    val preferences = remember { context.getSharedPreferences("multitrack_session", android.content.Context.MODE_PRIVATE) }
    val tracks = remember {
        mutableStateListOf<MultiTrackEngine.Track>().apply {
            val saved = runCatching { JSONArray(preferences.getString("tracks", "[]")) }.getOrNull()
            repeat(10) { index ->
                val item = saved?.optJSONObject(index)
                val path = item?.optString("path", "")?.takeIf { it.isNotBlank() }
                val file = path?.let(::File)?.takeIf { it.isFile }
                val dspJson = item?.optJSONObject("dsp")
                val dsp = DspSettings(
                    eqLowDb = dspJson?.optDouble("low", 0.0)?.toFloat() ?: 0f,
                    eqMidDb = dspJson?.optDouble("mid", 0.0)?.toFloat() ?: 0f,
                    eqHighDb = dspJson?.optDouble("high", 0.0)?.toFloat() ?: 0f,
                    reverbMix = dspJson?.optDouble("reverb", 0.0)?.toFloat() ?: 0f,
                    delayMix = dspJson?.optDouble("delay", 0.0)?.toFloat() ?: 0f,
                    chorusMix = dspJson?.optDouble("chorus", 0.0)?.toFloat() ?: 0f,
                    compressorEnabled = dspJson?.optBoolean("compressor", false) ?: false
                )
                val automation = mutableListOf<AutomationLane>()
                val lanes = item?.optJSONArray("automation")
                if (lanes != null) for (laneIndex in 0 until lanes.length()) {
                    val laneJson = lanes.optJSONObject(laneIndex) ?: continue
                    val parameter = runCatching { AutomationParameter.valueOf(laneJson.optString("parameter")) }.getOrNull() ?: continue
                    val pointsJson = laneJson.optJSONArray("points") ?: continue
                    val points = mutableListOf<AutomationPoint>()
                    for (pointIndex in 0 until pointsJson.length()) {
                        val point = pointsJson.optJSONObject(pointIndex) ?: continue
                        points.add(AutomationPoint(point.optLong("frame"), point.optDouble("value").toFloat()))
                    }
                    runCatching { AutomationLane(index, parameter, points) }.getOrNull()?.let(automation::add)
                }
                val regions = mutableListOf<AudioRegion>()
                val regionsJson = item?.optJSONArray("regions")
                if (file != null && regionsJson != null) for (regionIndex in 0 until regionsJson.length()) {
                    val r = regionsJson.optJSONObject(regionIndex) ?: continue
                    runCatching {
                        AudioRegion(
                            id = r.optString("id"),
                            sourcePath = file.absolutePath,
                            sourceOffsetFrames = r.optLong("sourceOffset"),
                            timelineStartFrames = r.optLong("timelineStart"),
                            lengthFrames = r.optLong("length"),
                            gain = r.optDouble("gain", 1.0).toFloat(),
                            fadeInFrames = r.optLong("fadeIn"),
                            fadeOutFrames = r.optLong("fadeOut")
                        )
                    }.getOrNull()?.let(regions::add)
                }
                add(MultiTrackEngine.Track(index, item?.optString("name", "Pista ${index + 1}") ?: "Pista ${index + 1}", file,
                    item?.optDouble("volume", .85)?.toFloat() ?: .85f,
                    item?.optDouble("pan", 0.0)?.toFloat() ?: 0f,
                    item?.optBoolean("muted", false) ?: false,
                    item?.optBoolean("solo", false) ?: false, dsp, automation, regions))
            }
        }
    }
    LaunchedEffect(tracks.toList()) {
        val saved = JSONArray()
        tracks.forEach { track ->
            val dsp = JSONObject().put("low", track.dsp.eqLowDb).put("mid", track.dsp.eqMidDb)
                .put("high", track.dsp.eqHighDb).put("reverb", track.dsp.reverbMix)
                .put("delay", track.dsp.delayMix).put("chorus", track.dsp.chorusMix)
                .put("compressor", track.dsp.compressorEnabled)
            val lanes = JSONArray()
            track.automation.forEach { lane ->
                val points = JSONArray()
                lane.points.forEach { point -> points.put(JSONObject().put("frame", point.frame).put("value", point.value)) }
                lanes.put(JSONObject().put("parameter", lane.parameter.name).put("points", points))
            }
            val regions = JSONArray()
            track.regions.forEach { region ->
                regions.put(JSONObject().put("id", region.id).put("sourceOffset", region.sourceOffsetFrames)
                    .put("timelineStart", region.timelineStartFrames).put("length", region.lengthFrames)
                    .put("gain", region.gain).put("fadeIn", region.fadeInFrames).put("fadeOut", region.fadeOutFrames))
            }
            saved.put(JSONObject().put("name", track.name).put("path", track.file?.absolutePath ?: "")
                .put("volume", track.volume).put("pan", track.pan).put("muted", track.muted)
                .put("solo", track.solo).put("dsp", dsp).put("automation", lanes).put("regions", regions))
        }
        preferences.edit().putString("tracks", saved.toString()).apply()
    }
    var recordingId by remember { mutableStateOf<Int?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Listo. Graba pistas independientes con el micrófono.") }
    var waitingTrack by remember { mutableStateOf<Int?>(null) }
    val importLauncher = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null) {
            val targetId = tracks.indexOfFirst { it.file == null }
            if (targetId < 0) status = "Las 10 pistas están ocupadas. Libera una pista antes de importar."
            else thread(name = "MSAI-Import-WAV") {
                val result = runCatching {
                    val temp = File(context.cacheDir, "import_${System.currentTimeMillis()}.wav")
                    context.contentResolver.openInputStream(uri)?.use { input -> FileOutputStream(temp).use { input.copyTo(it) } }
                        ?: error("No se pudo leer el archivo seleccionado.")
                    engine.importWav(temp, targetId).also { temp.delete() }
                }
                Handler(Looper.getMainLooper()).post {
                    result.onSuccess { file -> updateTrack(tracks, targetId) { copy(file = file) }; status = "WAV importado en ${tracks[targetId].name}." }
                        .onFailure { status = it.message ?: "No se pudo importar el WAV." }
                }
            }
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(CreateDocument("audio/wav")) { uri ->
        if (uri != null) thread(name = "MSAI-Export-WAV") {
            val result = runCatching {
                val temp = engine.exportMix(tracks.toList(), File(context.cacheDir, "MUSIC_STYLE_AI_mix.wav"))
                context.contentResolver.openOutputStream(uri)?.use { output -> FileInputStream(temp).use { it.copyTo(output) } }
                    ?: error("No se pudo guardar el WAV en el destino seleccionado.")
                temp
            }
            Handler(Looper.getMainLooper()).post { result.onSuccess { status = "Mezcla WAV exportada correctamente." }.onFailure { status = it.message ?: "Error al exportar la mezcla." } }
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val id = waitingTrack
        if (granted && id != null) startTrackRecording(engine, id, tracks, { recordingId = it }, { status = it })
        else status = "Permiso de micrófono denegado. Actívalo en Ajustes para grabar."
        waitingTrack = null
    }
    DisposableEffect(Unit) { onDispose { engine.stopRecording(); engine.stopPlayback() } }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("ESTUDIO MULTITRACK", color = androidx.compose.ui.graphics.Color.White)
        Text("10 pistas PCM · 44.1 kHz · mezcla estéreo", color = TextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { importLauncher.launch(arrayOf("audio/wav", "audio/x-wav")) }, enabled = recordingId == null && !isPlaying && tracks.any { it.file == null }) {
                Text("Importar WAV")
            }
            OutlinedButton(onClick = { exportLauncher.launch("MUSIC_STYLE_AI_mix.wav") }, enabled = recordingId == null && !isPlaying && tracks.any { it.file?.isFile == true }) {
                Text("Exportar mezcla")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                if (recordingId != null) { engine.stopRecording(); recordingId = null; status = "Finalizando grabación…" }
                else if (!isPlaying) {
                    val id = tracks.indexOfFirst { it.file == null }.takeIf { it >= 0 } ?: 0
                    waitingTrack = id
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
                        startTrackRecording(engine, id, tracks, { recordingId = it }, { status = it })
                    else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }, enabled = !isPlaying || recordingId != null) {
                Icon(if (recordingId != null) Icons.Outlined.Stop else Icons.Outlined.Mic, contentDescription = null)
                Spacer(Modifier.width(6.dp)); Text(if (recordingId != null) "Detener REC" else "Grabar pista libre")
            }
            OutlinedButton(onClick = {
                if (isPlaying) { engine.stopPlayback(); isPlaying = false; status = "Reproducción detenida" }
                else runCatching { engine.play(tracks.toList()) { Handler(Looper.getMainLooper()).post { isPlaying = false } }; isPlaying = true; status = "Reproduciendo mezcla de pistas" }.onFailure { status = it.message ?: "No se pudo reproducir" }
            }, enabled = recordingId == null && tracks.any { it.file?.exists() == true }) {
                Icon(if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp)); Text(if (isPlaying) "Detener" else "Reproducir mezcla")
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
            Text(status, modifier = Modifier.padding(12.dp), color = androidx.compose.ui.graphics.Color.White)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tracks, key = { it.id }) { track ->
                Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(track.name, color = androidx.compose.ui.graphics.Color.White)
                            Spacer(Modifier.weight(1f))
                            Text(if (recordingId == track.id) "● REC" else if (track.file?.exists() == true) "WAV listo" else "Vacía", color = if (recordingId == track.id) androidx.compose.ui.graphics.Color.Red else TextSecondary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Vol", color = TextSecondary); Slider(value = track.volume, onValueChange = { updateTrack(tracks, track.id) { copy(volume = it) } }, modifier = Modifier.weight(1f))
                            Text("${(track.volume * 100).toInt()}%", color = TextSecondary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Pan", color = TextSecondary); Slider(value = (track.pan + 1f) / 2f, onValueChange = { v -> updateTrack(tracks, track.id) { copy(pan = v * 2f - 1f) } }, modifier = Modifier.weight(1f))
                            FilterChip(selected = track.muted, onClick = { updateTrack(tracks, track.id) { copy(muted = !muted) } }, label = { Text("Mute") })
                            FilterChip(selected = track.solo, onClick = { updateTrack(tracks, track.id) { copy(solo = !solo) } }, label = { Text("Solo") })
                        }
                        Text("DSP · EQ grave / medio / agudo", color = TextSecondary)
                        DspSlider("Graves", track.dsp.eqLowDb, -18f, 18f) { v ->
                            updateTrack(tracks, track.id) { copy(dsp = dsp.copy(eqLowDb = v)) }
                        }
                        DspSlider("Medios", track.dsp.eqMidDb, -18f, 18f) { v ->
                            updateTrack(tracks, track.id) { copy(dsp = dsp.copy(eqMidDb = v)) }
                        }
                        DspSlider("Agudos", track.dsp.eqHighDb, -18f, 18f) { v ->
                            updateTrack(tracks, track.id) { copy(dsp = dsp.copy(eqHighDb = v)) }
                        }
                        Text("Efectos (mezcla)", color = TextSecondary)
                        DspSlider("Reverb", track.dsp.reverbMix, 0f, 1f) { v ->
                            updateTrack(tracks, track.id) { copy(dsp = dsp.copy(reverbMix = v)) }
                        }
                        DspSlider("Delay", track.dsp.delayMix, 0f, 1f) { v ->
                            updateTrack(tracks, track.id) { copy(dsp = dsp.copy(delayMix = v)) }
                        }
                        DspSlider("Chorus", track.dsp.chorusMix, 0f, 1f) { v ->
                            updateTrack(tracks, track.id) { copy(dsp = dsp.copy(chorusMix = v)) }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Compresor", color = TextSecondary)
                            Spacer(Modifier.weight(1f))
                            Switch(checked = track.dsp.compressorEnabled, onCheckedChange = { enabled ->
                                updateTrack(tracks, track.id) { copy(dsp = dsp.copy(compressorEnabled = enabled)) }
                            })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                enabled = track.file?.isFile == true,
                                onClick = {
                                    val frames = ((track.file?.length() ?: 44L) - 44L).coerceAtLeast(2L) / 2L
                                    val end = frames.coerceAtLeast(2L)
                                    val lane = AutomationLane(track.id, AutomationParameter.VOLUME, listOf(
                                        AutomationPoint(0, 0.15f),
                                        AutomationPoint(end / 2, track.volume * 0.65f),
                                        AutomationPoint(end, track.volume)
                                    ))
                                    updateTrack(tracks, track.id) { copy(automation = automation.filterNot { it.parameter == AutomationParameter.VOLUME } + lane) }
                                    status = "Automatización de volumen creada para ${track.name}."
                                }
                            ) { Text("Crear fade de volumen") }
                            OutlinedButton(
                                enabled = track.file?.isFile == true,
                                onClick = {
                                    val frames = (((track.file?.length() ?: 44L) - 44L).coerceAtLeast(2L) / 2L).coerceAtLeast(2L)
                                    val lane = AutomationLane(track.id, AutomationParameter.PAN, listOf(
                                        AutomationPoint(0, -0.65f), AutomationPoint(frames / 2, 0f), AutomationPoint(frames, 0.65f)
                                    ))
                                    updateTrack(tracks, track.id) { copy(automation = automation.filterNot { it.parameter == AutomationParameter.PAN } + lane) }
                                    status = "Automatización panorámica creada."
                                }
                            ) { Text("Automatizar PAN") }
                            OutlinedButton(
                                enabled = track.automation.isNotEmpty(),
                                onClick = { updateTrack(tracks, track.id) { copy(automation = emptyList()) }; status = "Automatización eliminada." }
                            ) { Text("Borrar automatización") }
                        }
                        Text(
                            if (track.automation.isEmpty()) "Automatización: sin puntos" else "Automatización: ${track.automation.sumOf { it.points.size }} puntos",
                            color = TextSecondary
                        )
                        Text("Edición no destructiva de regiones", color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(enabled = track.file?.isFile == true, onClick = {
                                val frames = (((track.file?.length() ?: 44L) - 44L).coerceAtLeast(2L) / 2L).coerceAtLeast(1L)
                                val region = AudioRegion(sourcePath = track.file!!.absolutePath, lengthFrames = frames)
                                updateTrack(tracks, track.id) { copy(regions = listOf(region)) }
                                status = "Región creada en ${track.name}."
                            }) { Text("Crear región") }
                            OutlinedButton(enabled = track.regions.size == 1, onClick = {
                                val region = track.regions.first()
                                if (region.lengthFrames > 2) {
                                    val splitAt = region.timelineStartFrames + region.lengthFrames / 2
                                    val (left, right) = RegionEditor.split(region, splitAt)
                                    updateTrack(tracks, track.id) { copy(regions = listOf(left, right)) }
                                    status = "Región dividida en dos clips."
                                } else status = "La región es demasiado corta para dividir."
                            }) { Text("Dividir") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(enabled = track.regions.isNotEmpty(), onClick = {
                                updateTrack(tracks, track.id) { copy(regions = regions.map { RegionEditor.move(it, it.timelineStartFrames + 44100L) }) }
                                status = "Regiones movidas un segundo en la línea de tiempo."
                            }) { Text("+1 s") }
                            OutlinedButton(enabled = track.regions.size == 1 && track.regions.first().lengthFrames > 2, onClick = {
                                val r = track.regions.first()
                                val trimmed = RegionEditor.trimEnd(r, (r.lengthFrames * 3L / 4L).coerceAtLeast(1L))
                                updateTrack(tracks, track.id) { copy(regions = listOf(trimmed)) }
                                status = "Clip recortado al 75%; audio original conservado."
                            }) { Text("Recortar final") }
                            OutlinedButton(enabled = track.regions.isNotEmpty(), onClick = {
                                updateTrack(tracks, track.id) {
                                    copy(regions = regions.map { it.copy(fadeInFrames = (it.lengthFrames / 8).coerceAtLeast(0L), fadeOutFrames = (it.lengthFrames / 8).coerceAtLeast(0L)) })
                                }
                                status = "Fundidos de entrada y salida aplicados."
                            }) { Text("Fade in/out") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(enabled = track.regions.isNotEmpty(), onClick = {
                                updateTrack(tracks, track.id) { copy(regions = emptyList()) }
                                status = "Regiones eliminadas; pista original conservada."
                            }) { Text("Quitar edición") }
                        }
                        Text(
                            if (track.regions.isEmpty()) "Sin clips editados (se reproduce el WAV completo)"
                            else "${track.regions.size} clip(s) · edición aplicada al reproducir/exportar",
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DspSlider(label: String, value: Float, min: Float, max: Float, onValue: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = TextSecondary, modifier = Modifier.width(72.dp))
        Slider(value = value.coerceIn(min, max), onValueChange = onValue, valueRange = min..max, modifier = Modifier.weight(1f))
        Text(if (max == 1f) "${(value * 100).toInt()}%" else "${value.toInt()} dB", color = TextSecondary)
    }
}

private fun updateTrack(list: MutableList<MultiTrackEngine.Track>, id: Int, transform: MultiTrackEngine.Track.() -> MultiTrackEngine.Track) {
    val index = list.indexOfFirst { it.id == id }
    if (index >= 0) list[index] = list[index].transform()
}

private fun startTrackRecording(engine: MultiTrackEngine, id: Int, tracks: MutableList<MultiTrackEngine.Track>, onRecording: (Int?) -> Unit, onStatus: (String) -> Unit) {
    val main = Handler(Looper.getMainLooper())
    runCatching { onRecording(id); onStatus("Grabando ${tracks[id].name}…"); engine.record(id) { file ->
        main.post {
            if (file != null) { updateTrack(tracks, id) { copy(file = file) }; onStatus("${tracks[id].name} guardada: ${file.name}") }
            else onStatus("No se pudo guardar la grabación.")
            onRecording(null)
        }
    } }.onFailure { onRecording(null); onStatus(it.message ?: "Error de grabación") }
}
