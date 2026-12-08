package com.musicstyleai.app.ui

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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.musicstyleai.app.audio.FluidSynthAudioEngine
import java.io.File
import com.musicstyleai.app.midi.DrumInstrument
import com.musicstyleai.app.midi.DrumPattern
import com.musicstyleai.app.ui.theme.AccentCyan
import com.musicstyleai.app.ui.theme.AccentPurple
import com.musicstyleai.app.ui.theme.Panel
import com.musicstyleai.app.ui.theme.PanelRaised
import com.musicstyleai.app.ui.theme.TextPrimary
import com.musicstyleai.app.ui.theme.TextSecondary

@Composable
fun DrumStudioScreen(onExportMidi: (DrumPattern) -> Unit) {
    val context = LocalContext.current
    val audioEngine = remember { FluidSynthAudioEngine() }
    var audioStatus by remember { mutableStateOf("Importa un SoundFont SF2 para escuchar los golpes.") }
    DisposableEffect(audioEngine) {
        onDispose { audioEngine.close() }
    }
    val soundFontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val source = context.contentResolver.openInputStream(uri)
                    ?: error("No se pudo abrir el SoundFont.")
                val directory = File(context.filesDir, "soundfonts").apply { mkdirs() }
                val destination = File(directory, "drum_${System.currentTimeMillis()}.sf2")
                source.use { input -> destination.outputStream().use { output -> input.copyTo(output) } }
                require(destination.length() <= 128L * 1024L * 1024L) {
                    "El SoundFont supera el límite de 128 MB."
                }
                require(audioEngine.loadSoundFont(destination)) { audioEngine.status }
                destination.name
            }.onSuccess { audioStatus = "SoundFont cargado: $it" }
                .onFailure { audioStatus = "No se pudo cargar SF2: ${it.message}" }
        }
    }
    var tempo by remember { mutableStateOf(100f) }
    var bars by remember { mutableStateOf(1) }
    val kick = remember { mutableStateListOf<Boolean>().apply { repeat(16) { add(it == 0 || it == 8) } } }
    val snare = remember { mutableStateListOf<Boolean>().apply { repeat(16) { add(it == 4 || it == 12) } } }
    val hat = remember { mutableStateListOf<Boolean>().apply { repeat(16) { add(it % 2 == 0) } } }

    fun resizePattern(newBars: Int) {
        val target = newBars.coerceIn(1, 16) * 16
        fun resize(track: androidx.compose.runtime.snapshots.SnapshotStateList<Boolean>, default: (Int) -> Boolean) {
            while (track.size < target) track.add(default(track.size % 16))
            while (track.size > target) track.removeAt(track.lastIndex)
        }
        resize(kick) { it == 0 || it == 8 }
        resize(snare) { it == 4 || it == 12 }
        resize(hat) { it % 2 == 0 }
        bars = newBars
    }

    fun toggle(instrument: DrumInstrument, step: Int) {
        val willEnable = when (instrument) {
            DrumInstrument.KICK -> (!kick[step]).also { kick[step] = it }
            DrumInstrument.SNARE -> (!snare[step]).also { snare[step] = it }
            DrumInstrument.CLOSED_HAT -> (!hat[step]).also { hat[step] = it }
        }
        if (willEnable && audioEngine.isReady) {
            audioEngine.auditionPreset(
                bank = 128,
                program = 0,
                channel = 9,
                pitch = instrument.midiNote,
                durationMs = 180
            )
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("DRUM STUDIO", fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
            Text("Secuenciador multipista · $bars compás(es) · ${bars * 16} pasos", color = TextSecondary, fontSize = 12.sp)
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Tempo", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text("${tempo.toInt()} BPM", color = AccentCyan, fontWeight = FontWeight.Bold)
                }
                Slider(value = tempo, onValueChange = { tempo = it }, valueRange = 40f..240f)
                Text("Compases de trabajo", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 2, 4, 8, 16).forEach { count ->
                        Button(
                            onClick = { resizePattern(count) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (bars == count) AccentPurple else PanelRaised,
                                contentColor = TextPrimary
                            )
                        ) { Text("$count") }
                    }
                }
                Text("Compás 4/4 · Resolución de semicorcheas · Batería General MIDI, canal 10", color = TextSecondary, fontSize = 10.sp)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Sonido de batería", fontWeight = FontWeight.Bold)
                Button(
                    onClick = { soundFontPicker.launch(arrayOf("application/octet-stream", "audio/x-soundfont", "*/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("IMPORTAR SOUNDFONT SF2") }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val pattern = DrumPattern(tempo.toInt(), kick.toList(), snare.toList(), hat.toList())
                            audioStatus = audioEngine.status
                            audioEngine.playDrumPattern(pattern, bars)
                            audioStatus = audioEngine.status
                        },
                        enabled = audioEngine.isReady,
                        modifier = Modifier.weight(1f)
                    ) { Text("REPRODUCIR") }
                    Button(
                        onClick = {
                            audioEngine.stopSequence()
                            audioStatus = "Reproducción detenida"
                        },
                        enabled = audioEngine.isReady,
                        modifier = Modifier.weight(1f)
                    ) { Text("DETENER") }
                }
                Text(audioStatus, color = TextSecondary, fontSize = 11.sp)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Text("Patrón de batería", fontWeight = FontWeight.Bold)
                StepRow("Bombo", kick, AccentPurple, ::toggle, DrumInstrument.KICK)
                StepRow("Caja", snare, Color(0xFFFF9B71), ::toggle, DrumInstrument.SNARE)
                StepRow("Charles", hat, AccentCyan, ::toggle, DrumInstrument.CLOSED_HAT)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("1", color = TextSecondary, fontSize = 10.sp)
                    Text("2", color = TextSecondary, fontSize = 10.sp)
                    Text("3", color = TextSecondary, fontSize = 10.sp)
                    Text("4", color = TextSecondary, fontSize = 10.sp)
                }
            }
        }

        Button(
            onClick = {
                onExportMidi(DrumPattern(tempo.toInt(), kick.toList(), snare.toList(), hat.toList()))
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = AccentPurple),
            shape = RoundedCornerShape(13.dp)
        ) {
            Text("EXPORTAR PATRÓN A MIDI", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 5.dp))
        }
        Text(
            "El patrón multipista exporta todos los compases seleccionados a un archivo MIDI estándar. La exportación de estilos Korg .STY requiere todavía el generador específico del formato.",
            color = TextSecondary, fontSize = 11.sp, lineHeight = 16.sp
        )
    }
}

@Composable
private fun StepRow(
    label: String,
    steps: List<Boolean>,
    activeColor: Color,
    onToggle: (DrumInstrument, Int) -> Unit,
    instrument: DrumInstrument
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            steps.forEachIndexed { index, active ->
                Surface(
                    onClick = { onToggle(instrument, index) },
                    modifier = Modifier.width(19.dp).height(34.dp),
                    shape = RoundedCornerShape(5.dp),
                    color = if (active) activeColor else PanelRaised,
                    contentColor = if (active) Color.Black else TextSecondary
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(if (active) "●" else "·", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
