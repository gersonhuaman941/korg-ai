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
