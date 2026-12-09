package com.musicstyleai.app.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.AudioFile
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.musicstyleai.app.audio.Mp3AnalysisResult
import com.musicstyleai.app.audio.Mp3AudioAnalyzer
import com.musicstyleai.app.audio.ReferenceBandExporter
import com.musicstyleai.app.audio.StemModelManager
import com.musicstyleai.app.audio.OnnxStemModelInspector
import com.musicstyleai.app.audio.StereoAudioDecoder
import com.musicstyleai.app.audio.HtdemucsStemSeparator
import com.musicstyleai.app.audio.StemPatternAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musicstyleai.app.korg.KorgStyleMidiGenerator
import com.musicstyleai.app.korg.KorgStyleInterchangeExporter
import com.musicstyleai.app.korg.KorgStyleInterchangeExporter
import com.musicstyleai.app.korg.KorgStyleProject
import com.musicstyleai.app.korg.KorgStyleSection
import com.musicstyleai.app.korg.KorgStyleSettings
import com.musicstyleai.app.korg.StyleGroove
import com.musicstyleai.app.ui.theme.AccentCyan
import com.musicstyleai.app.ui.theme.DividerDark
import com.musicstyleai.app.ui.theme.Panel
import com.musicstyleai.app.ui.theme.PanelRaised
import com.musicstyleai.app.ui.theme.TextPrimary
import com.musicstyleai.app.ui.theme.TextSecondary

@Composable
fun StyleBuilderScreen(onExportMidi: (ByteArray, String) -> Unit, onExportStylePackage: (ByteArray, String) -> Unit, onExportReferenceWav: (ByteArray, String) -> Unit, onExportStemFile: (File, String) -> Unit, onPlayAudio: (Uri, String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedAudioUri by remember { mutableStateOf<Uri?>(null) }
    var audioAnalysis by remember { mutableStateOf<Mp3AnalysisResult?>(null) }
    var audioBusy by remember { mutableStateOf(false) }
    var audioStatus by remember { mutableStateOf("Importa una canción MP3 para analizar su pulso y usarla como referencia del estilo.") }
    var modelBusy by remember { mutableStateOf(false) }
    var modelProgress by remember { mutableStateOf(0f) }
    var modelStatus by remember { mutableStateOf(
        if (StemModelManager.status(context).exists) "Modelo descargado. Falta validar sus tensores."
        else "Modelo de separación aún no descargado (aprox. 166 MB)."
    ) }
    var modelInspection by remember { mutableStateOf<String?>(null) }
    var separationBusy by remember { mutableStateOf(false) }
    var separationProgress by remember { mutableStateOf(0f) }
    var separationStatus by remember { mutableStateOf("Importa una canción y descarga el modelo para habilitar la separación.") }
    var separatedFiles by remember { mutableStateOf<Map<String, File>>(emptyMap()) }
    var patternAnalysis by remember { mutableStateOf<StemPatternAnalyzer.PatternResult?>(null) }
    var patternBusy by remember { mutableStateOf(false) }
    var patternStatus by remember { mutableStateOf("Después de separar la canción, analiza las pistas de batería y bajo.") }
    var name by remember { mutableStateOf("Mi estilo Korg") }
    var tempo by remember { mutableIntStateOf(96) }
    var groove by remember { mutableStateOf(StyleGroove.CUMBIA) }
    var energy by remember { mutableIntStateOf(75) }
    var rhythm by remember { mutableIntStateOf(80) }
    var bass by remember { mutableIntStateOf(65) }
    var ornaments by remember { mutableIntStateOf(70) }
    var generated by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Configura el ritmo y genera tu primer borrador MIDI.") }
    var generatedBytes by remember { mutableStateOf<ByteArray?>(null) }
    val mp3Picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            selectedAudioUri = uri
            audioAnalysis = null
            audioBusy = true
            audioStatus = "Decodificando audio y estimando el tempo..."
            scope.launch {
                runCatching { Mp3AudioAnalyzer.analyze(context, uri) }
                    .onSuccess { result ->
                        audioAnalysis = result
                        result.estimatedTempoBpm?.let { tempo = it; generated = false }
                        audioStatus = if (result.estimatedTempoBpm != null) "Análisis inicial completado. El BPM es una estimación y debe confirmarse escuchando la canción." else "Audio importado. No se detectó un pulso estable; puedes ajustar el BPM manualmente."
                    }
                    .onFailure { audioStatus = "No se pudo analizar el audio: ${it.message}" }
                audioBusy = false
            }
        }
    }
    val project = remember(name, tempo, groove, energy, rhythm, bass, ornaments) {
        KorgStyleProject(settings = KorgStyleSettings(
            name = name.ifBlank { "Mi estilo Korg" }, tempoBpm = tempo, groove = groove,
            energy = energy, rhythmicVariation = rhythm, bassComplexity = bass, ornamentation = ornaments
        ))
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("STYLE BUILDER AI", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
            Text("Generador de estilos para Korg PA300", color = TextSecondary, fontSize = 13.sp)
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, DividerDark)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("CANCIÓN DE REFERENCIA", fontWeight = FontWeight.Bold, color = AccentCyan, fontSize = 12.sp)
                Text("Importa el MP3 que quieres transformar. Analizamos pulso, tonalidad, acordes y estructura; el módulo HT-Demucs permite intentar separar cuatro stems si el teléfono dispone de memoria suficiente.", color = TextSecondary, fontSize = 11.sp)
                Button(onClick = { mp3Picker.launch(arrayOf("audio/mpeg", "audio/*")) }, modifier = Modifier.fillMaxWidth(), enabled = !audioBusy) {
                    androidx.compose.material3.Icon(Icons.Outlined.AudioFile, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (selectedAudioUri == null) "Importar canción MP3" else "Cambiar canción MP3")
                }
                if (audioBusy) {
                    androidx.compose.material3.LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Text(audioStatus, color = TextSecondary, fontSize = 11.sp)
                val playableUri = selectedAudioUri
                val playableName = audioAnalysis?.displayName
                if (playableUri != null && playableName != null) {
                    Button(
                        onClick = { onPlayAudio(playableUri, playableName) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !audioBusy
                    ) {
                        androidx.compose.material3.Icon(Icons.Outlined.MusicNote, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("REPRODUCIR CANCIÓN ORIGINAL")
                    }
                }
                audioAnalysis?.let { result ->
                    Surface(color = PanelRaised, shape = RoundedCornerShape(12.dp)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(result.displayName, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                            Text("Duración: ${String.format("%d:%02d", result.durationSeconds.toInt() / 60, result.durationSeconds.toInt() % 60)} · ${result.sampleRate} Hz · ${result.channels} canales", color = TextSecondary, fontSize = 11.sp)
                            Text("Tempo estimado: ${result.estimatedTempoBpm?.let { "$it BPM" } ?: "No detectado"} · estabilidad del pulso ${(result.tempoConfidence * 100).toInt()}%", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("Tonalidad candidata: ${result.estimatedKey ?: "No detectada"} · confianza ${(result.keyConfidence * 100).toInt()}%", color = AccentCyan, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            result.songStructure?.let { structure ->
                                Text("MAPA PRELIMINAR DE ESTRUCTURA", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                Text("${structure.assumedTimeSignature} · ${structure.bpmUsed} BPM · ${structure.estimatedBarCount} compases estimados · bloques de ${structure.barsPerBlock} compases",
                                    color = TextSecondary, fontSize = 10.sp)
                                structure.blocks.forEach { block ->
                                    val start = block.startSeconds.toInt()
                                    val end = block.endSeconds.toInt()
                                    val level = when (block.energyLevel) {
                                        com.musicstyleai.app.audio.SongStructureAnalyzer.EnergyLevel.LOW -> "Energía baja"
                                        com.musicstyleai.app.audio.SongStructureAnalyzer.EnergyLevel.MEDIUM -> "Energía media"
                                        com.musicstyleai.app.audio.SongStructureAnalyzer.EnergyLevel.HIGH -> "Energía alta"
                                    }
                                    Text(
                                        "Bloque ${block.index} · compases ${block.startBar}–${block.endBar} · ${start / 60}:${(start % 60).toString().padStart(2, '0')}–${end / 60}:${(end % 60).toString().padStart(2, '0')} · $level",
                                        color = TextSecondary, fontSize = 10.sp
                                    )
                                }
                                structure.notes.forEach { Text(it, color = TextSecondary, fontSize = 9.sp) }
                            }
                            if (result.referencePcmMono.isNotEmpty()) {
                                Text("BANDAS DE FRECUENCIA DE REFERENCIA", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                Text("Estas exportaciones separan el audio por rangos de frecuencia, no por instrumentos. No son todavía pistas aisladas de bajo, batería, voz o guitarra.",
                                    color = TextSecondary, fontSize = 10.sp)
                                listOf(
                                    ReferenceBandExporter.Band.LOW,
                                    ReferenceBandExporter.Band.MID,
                                    ReferenceBandExporter.Band.HIGH
                                ).forEach { band ->
                                    Button(
                                        onClick = {
                                            val wav = ReferenceBandExporter.exportWav(
                                                result.referencePcmMono, result.referenceSampleRate, band
                                            )
                                            onExportReferenceWav(
                                                wav,
                                                "${name.replace(Regex("[^A-Za-z0-9_-]"), "_")}_${band.fileSuffix}.wav"
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Exportar ${band.label} WAV")
                                    }
                                }
                            }
                            if (result.chordTimeline.isNotEmpty()) {
                                ChordTimelineEditor(chords = result.chordTimeline) { index, chord ->
                                    audioAnalysis = audioAnalysis?.let { current ->
                                        current.copy(chordTimeline = current.chordTimeline.mapIndexed { i, point ->
                                            if (i == index) point.copy(chord = chord) else point
                                        })
                                    }
                                }
                                Text("Puedes corregir los acordes detectados. La secuencia corregida queda en el análisis de esta sesión; todavía no controla directamente las Chord Variations exportadas.", color = TextSecondary, fontSize = 10.sp)
                            }
                            result.notes.forEach { Text(it, color = TextSecondary, fontSize = 10.sp) }
                        }
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, DividerDark)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("MOTOR DE SEPARACIÓN IA", fontWeight = FontWeight.Bold, color = AccentCyan, fontSize = 12.sp)
                Text("HT-Demucs ONNX separa batería, bajo, otros instrumentos y voz. El modelo (~166 MB) se descarga por separado, se verifica mediante SHA-256 y se inspeccionan sus tensores antes de usarlo.",
                    color = TextSecondary, fontSize = 11.sp)
                Text(modelStatus, color = TextSecondary, fontSize = 11.sp)
                if (modelBusy) {
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { modelProgress },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("${(modelProgress * 100).toInt()}% descargado", color = AccentCyan, fontSize = 10.sp)
                }
                Button(
                    onClick = {
                        modelBusy = true
                        modelProgress = 0f
                        modelInspection = null
                        modelStatus = "Descargando modelo de separación..."
                        scope.launch {
                            runCatching {
                                StemModelManager.download(context) { progress ->
                                    modelProgress = progress.fraction
                                }
                            }.onSuccess { file ->
                                modelStatus = "Modelo descargado (${file.length() / (1024 * 1024)} MB). Validando arquitectura..."
                                runCatching { OnnxStemModelInspector.inspect(file) }
                                    .onSuccess { info ->
                                        modelInspection = "Entrada: ${info.inputShape}\\nSalidas: ${info.outputShapes.joinToString()}"
                                        modelStatus = "Modelo ONNX abierto correctamente. Puedes intentar la separación si hay RAM suficiente."
                                    }
                                    .onFailure { modelStatus = "Descarga completada, pero no se pudo abrir el modelo: ${it.message}" }
                            }.onFailure { modelStatus = "No se pudo descargar el modelo: ${it.message}" }
                            modelBusy = false
                        }
                    },
                    enabled = !modelBusy && !StemModelManager.status(context).exists,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (StemModelManager.status(context).exists) "Modelo ya descargado" else "Descargar modelo de separación")
                }
                if (StemModelManager.status(context).exists && modelInspection == null && !modelBusy) {
                    Button(
                        onClick = {
                            modelBusy = true
                            scope.launch {
                                runCatching { OnnxStemModelInspector.inspect(StemModelManager.modelFile(context)) }
                                    .onSuccess { info ->
                                        modelInspection = "Entrada: ${info.inputShape}\\nSalidas: ${info.outputShapes.joinToString()}"
                                        modelStatus = "Modelo ONNX validado."
                                    }
                                    .onFailure { modelStatus = "No se pudo validar el modelo: ${it.message}" }
                                modelBusy = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Validar modelo descargado") }
                }
                modelInspection?.let { Text(it, color = AccentCyan, fontSize = 10.sp) }
                Text("La inferencia HT-Demucs por bloques y la reconstrucción de cuatro WAV ya están implementadas. La ejecución depende de validar el modelo ONNX descargado y disponer de memoria RAM suficiente; comprueba el resultado escuchando los cuatro archivos.",
                    color = TextSecondary, fontSize = 10.sp)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, DividerDark)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("SEPARAR CANCIÓN EN PISTAS", fontWeight = FontWeight.Bold, color = AccentCyan, fontSize = 12.sp)
                Text(separationStatus, color = TextSecondary, fontSize = 11.sp)
                if (separationBusy) {
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { separationProgress }, modifier = Modifier.fillMaxWidth()
                    )
                    Text("${(separationProgress * 100).toInt()}% procesado", color = AccentCyan, fontSize = 10.sp)
                }
                Button(
                    onClick = {
                        val uri = selectedAudioUri
                        if (uri == null) {
                            separationStatus = "Primero importa una canción MP3."
                        } else {
                            separationBusy = true
                            separationProgress = 0f
                            separatedFiles = emptyMap()
                            separationStatus = "Decodificando MP3 a estéreo 44.1 kHz..."
                            scope.launch {
                                runCatching {
                                    val pcm = StereoAudioDecoder.decode44k(context, uri)
                                    separationStatus = "Ejecutando HT-Demucs en bloques. El procesamiento puede tardar y consumir mucha memoria..."
                                    HtdemucsStemSeparator.separate(
                                        context,
                                        StemModelManager.modelFile(context),
                                        pcm,
                                        File(context.cacheDir, "separated_stems/${System.currentTimeMillis()}")
                                    ) { progress -> separationProgress = progress }
                                }.onSuccess { result ->
                                    separatedFiles = result.files
                                    separationStatus = "Separación terminada: ${result.durationSeconds.toInt()} segundos de audio."
                                }.onFailure { error ->
                                    separationStatus = "No se pudo separar: ${error.message ?: error.javaClass.simpleName}"
                                }
                                separationBusy = false
                            }
                        }
                    },
                    enabled = !separationBusy && selectedAudioUri != null && StemModelManager.status(context).exists,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Separar MP3 en 4 pistas") }
                separatedFiles.forEach { (stem, file) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stem.uppercase(), color = TextPrimary, modifier = Modifier.weight(1f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Button(onClick = { onExportStemFile(file, "${name}_${stem}.wav") }) { Text("Exportar WAV") }
                    }
                }
                Button(
                    onClick = {
                        val drumFile = separatedFiles["drums"]
                        val bassFile = separatedFiles["bass"]
                        if (drumFile == null || bassFile == null) {
                            patternStatus = "Primero separa una canción para obtener batería y bajo."
                        } else {
                            patternBusy = true
                            patternAnalysis = null
                            patternStatus = "Analizando actividad rítmica y del bajo..."
                            scope.launch {
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        StemPatternAnalyzer.analyze(drumFile, bassFile, tempo, 4)
                                    }
                                }.onSuccess { result ->
                                    patternAnalysis = result
                                    patternStatus = "Análisis listo: ${result.barsAnalyzed} compases detectados."
                                }.onFailure { patternStatus = "No se pudo analizar: ${it.message}" }
                                patternBusy = false
                            }
                        }
                    },
                    enabled = !patternBusy && separatedFiles.containsKey("drums") && separatedFiles.containsKey("bass"),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (patternBusy) "Analizando..." else "Analizar patrones de batería y bajo") }
                Text(patternStatus, color = TextSecondary, fontSize = 10.sp)
                patternAnalysis?.let { pattern ->
                    Text("PATRÓN DETECTADO · ${pattern.tempoBpm} BPM · ${pattern.barsAnalyzed} compases",
                        color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    pattern.steps.chunked(16).forEachIndexed { barIndex, bar ->
                        Text("Compás ${barIndex + 1}", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 10.sp)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            bar.forEach { step ->
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Surface(
                                        color = if (step.drumActive) AccentCyan.copy(alpha = 0.85f) else PanelRaised,
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.fillMaxWidth().height(12.dp)
                                    ) {}
                                    Surface(
                                        color = if (step.bassActive) Color(0xFFE0A34A) else PanelRaised,
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.fillMaxWidth().height(7.dp)
                                    ) {}
                                }
                            }
                        }
                        Text("Arriba: batería · abajo: actividad del bajo", color = TextSecondary, fontSize = 9.sp)
                    }
                    pattern.notes.forEach { Text(it, color = TextSecondary, fontSize = 9.sp) }
                }
                Text("Salidas: batería, bajo, otros instrumentos y voz. La separación depende de la memoria disponible; HT-Demucs puede requerir más de 1 GB de memoria de trabajo. No separa piano, guitarra y vientos entre sí: quedan en «otros».",
                    color = TextSecondary, fontSize = 10.sp)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, DividerDark)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("PROYECTO DE ESTILO", fontWeight = FontWeight.Bold, color = AccentCyan, fontSize = 12.sp)
                    Spacer(Modifier.weight(1f))
                    Surface(color = Color(0xFF17352F), shape = RoundedCornerShape(50)) {
                        Text("PA300", color = AccentCyan, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it; generated = false }, label = { Text("Nombre del estilo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Género de referencia", color = TextSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(StyleGroove.CUMBIA, StyleGroove.SALSA, StyleGroove.MERENGUE).forEach { item ->
                        FilterChip(selected = groove == item, onClick = { groove = item; generated = false }, label = { Text(item.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(StyleGroove.HUAYNO, StyleGroove.POP, StyleGroove.CUSTOM).forEach { item ->
                        FilterChip(selected = groove == item, onClick = { groove = item; generated = false }, label = { Text(item.label) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Tempo", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text("$tempo BPM", color = AccentCyan, fontWeight = FontWeight.Bold)
                }
                Slider(value = tempo.toFloat(), onValueChange = { tempo = it.toInt(); generated = false }, valueRange = 40f..240f)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, DividerDark)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ARREGLOS PROGRESIVOS", fontWeight = FontWeight.Bold, color = AccentCyan, fontSize = 12.sp)
                SettingSlider("Energía", energy, { energy = it; generated = false })
                SettingSlider("Variación rítmica", rhythm, { rhythm = it; generated = false })
                SettingSlider("Complejidad del bajo", bass, { bass = it; generated = false })
                SettingSlider("Adornos instrumentales", ornaments, { ornaments = it; generated = false })
                Text("Las cuatro variaciones reciben patrones diferentes. Estos controles ajustan su intensidad y complejidad.", color = TextSecondary, fontSize = 11.sp)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, DividerDark)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ESTRUCTURA KORG PA300", fontWeight = FontWeight.Bold, color = AccentCyan, fontSize = 12.sp)
                val sectionGroups = listOf(
                    "Introducciones" to listOf("Intro 1", "Intro 2", "Intro 3"),
                    "Variaciones" to listOf("Variation 1 · 6 CV", "Variation 2 · 6 CV", "Variation 3 · 6 CV", "Variation 4 · 6 CV"),
                    "Transiciones" to listOf("Fill 1", "Fill 2", "Fill 3", "Fill 4", "Break"),
                    "Finales" to listOf("Ending 1", "Ending 2", "Ending 3")
                )
                sectionGroups.forEach { (title, items) ->
                    Text(title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(items.joinToString("   •   "), color = TextSecondary, fontSize = 11.sp, lineHeight = 17.sp)
                }
                Text("15 secciones · 46 posiciones de Chord Variation", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        Button(onClick = {
            runCatching { KorgStyleMidiGenerator.generate(project) }
                .onSuccess { generatedBytes = it; generated = true; status = "Borrador MIDI creado: ${it.size / 1024} KB. Aún requiere validación en el PA300." }
                .onFailure { status = "No se pudo generar: ${it.message}"; generated = false }
        }, modifier = Modifier.fillMaxWidth()) {
            androidx.compose.material3.Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Generar estructura MIDI Korg")
        }
        if (generated && generatedBytes != null) {
            Card(colors = CardDefaults.cardColors(containerColor = PanelRaised), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = AccentCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("Borrador generado", fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                    Text(status, color = TextSecondary, fontSize = 12.sp)
                    Button(onClick = { onExportMidi(generatedBytes!!, "${name.replace(Regex("[^A-Za-z0-9_-]"), "_")}_Korg_PA300.mid") }, modifier = Modifier.fillMaxWidth()) {
                        androidx.compose.material3.Icon(Icons.Outlined.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Exportar MIDI formato 0")
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching { KorgStyleInterchangeExporter.export(project) }
                                .onSuccess { bytes ->
                                    onExportStylePackage(bytes, "${name.replace(Regex("[^A-Za-z0-9_-]"), "_")}_MUSIC_STYLE_AI.zip")
                                    status = "Paquete de intercambio creado. Incluye MIDI y manifiesto; no es STY nativo."
                                }
                                .onFailure { status = "No se pudo crear el paquete: ${it.message}" }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Exportar paquete de intercambio (ZIP)")
                    }
                }
            }
        } else {
            Text(status, color = TextSecondary, fontSize = 12.sp)
        }
        Text("Estado del módulo: importación MP3, análisis de audio, inferencia HT-Demucs de cuatro stems y generación de borrador MIDI disponibles. La separación requiere validación real en el teléfono. La exportación nativa .STY sigue pendiente; el paquete ZIP de intercambio contiene MIDI y manifiesto, no un STY.", color = TextSecondary, fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SettingSlider(label: String, value: Int, onValueChange: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = TextPrimary, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text("$value%", color = AccentCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(value = value.toFloat(), onValueChange = { onValueChange(it.toInt()) }, valueRange = 0f..100f)
    }
}
