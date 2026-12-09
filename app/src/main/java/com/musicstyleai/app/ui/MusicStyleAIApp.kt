package com.musicstyleai.app.ui

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Piano
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.musicstyleai.app.data.LibraryCategory
import com.musicstyleai.app.data.LibraryItemEntity
import com.musicstyleai.app.data.MusicProjectEntity
import com.musicstyleai.app.midi.DrumPattern
import com.musicstyleai.app.midi.StandardMidiWriter
import com.musicstyleai.app.playback.PlaybackUiState
import com.musicstyleai.app.ui.theme.AccentBlue
import com.musicstyleai.app.ui.theme.AccentCyan
import com.musicstyleai.app.ui.theme.AccentPurple
import com.musicstyleai.app.ui.theme.DividerDark
import com.musicstyleai.app.ui.theme.Midnight
import com.musicstyleai.app.ui.theme.Panel
import com.musicstyleai.app.ui.theme.PanelRaised
import com.musicstyleai.app.ui.theme.TextPrimary
import com.musicstyleai.app.ui.theme.TextSecondary
import java.util.Locale
import java.io.File

private enum class AppTab(val label: String) {
    HOME("Inicio"), STYLE("Crear estilo"), DRUMS("Ritmos"), MULTITRACK("Multitrack"), EDITOR("Editor"), LIBRARY("Biblioteca"), SETTINGS("Ajustes")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicStyleAIApp(viewModel: MainViewModel = viewModel()) {
    val library by viewModel.library.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var pendingMidi by remember { mutableStateOf<ByteArray?>(null) }
    var pendingStylePackage by remember { mutableStateOf<ByteArray?>(null) }
    var pendingWav by remember { mutableStateOf<ByteArray?>(null) }
    var pendingStemFile by remember { mutableStateOf<File?>(null) }
    val stemExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/wav")
    ) { uri ->
        val source = pendingStemFile
        if (uri != null && source != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    source.inputStream().use { input -> input.copyTo(output) }
                } ?: error("Android no pudo crear el archivo WAV.")
            }.onSuccess {
                Toast.makeText(context, "Pista exportada: ${source.name}", Toast.LENGTH_LONG).show()
            }.onFailure {
                Toast.makeText(context, "Error al exportar pista: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
        pendingStemFile = null
    }
    val wavExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/wav")
    ) { uri ->
        if (uri != null && pendingWav != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingWav!!) }
                    ?: error("Android no pudo crear el archivo WAV.")
            }.onSuccess {
                Toast.makeText(context, "WAV de referencia exportado", Toast.LENGTH_LONG).show()
            }.onFailure {
                Toast.makeText(context, "Error al exportar WAV: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
        pendingWav = null
    }
    val midiExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/midi")
    ) { uri ->
        if (uri != null && pendingMidi != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingMidi!!) }
                    ?: error("Android no pudo crear el archivo.")
            }.onSuccess {
                Toast.makeText(context, "Archivo MIDI exportado correctamente", Toast.LENGTH_LONG).show()
            }.onFailure {
                Toast.makeText(context, "Error al exportar MIDI: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
        pendingMidi = null
    }

    val stylePackageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null && pendingStylePackage != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingStylePackage!!) }
                    ?: error("Android no pudo crear el paquete ZIP.")
            }.onSuccess {
                Toast.makeText(context, "Paquete de intercambio exportado (no es STY nativo)", Toast.LENGTH_LONG).show()
            }.onFailure {
                Toast.makeText(context, "Error al exportar paquete: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
        pendingStylePackage = null
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> uris.forEach(viewModel::importFile) }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        containerColor = Midnight,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Column {
                if (playback.title != null) {
                    MiniPlayer(
                        state = playback,
                        onToggle = viewModel::togglePlayback,
                        onStop = viewModel::stopPlayback,
                        onSeek = viewModel::seekPlayback
                    )
                }
                NavigationBar(
                    containerColor = Panel,
                    contentColor = TextPrimary,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    AppTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = {
                                Icon(
                                    imageVector = when (tab) {
                                        AppTab.HOME -> Icons.Outlined.Home
                                        AppTab.STYLE -> Icons.Outlined.AutoAwesome
                                        AppTab.DRUMS -> Icons.Outlined.GraphicEq
                                        AppTab.MULTITRACK -> Icons.Outlined.GraphicEq
                                        AppTab.EDITOR -> Icons.Outlined.Piano
                                        AppTab.LIBRARY -> Icons.Outlined.LibraryMusic
                                        AppTab.SETTINGS -> Icons.Outlined.Settings
                                    },
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            when (selectedTab) {
                AppTab.HOME -> HomeScreen(
                    projects = projects,
                    onCreateProject = viewModel::createProject,
                    onRenameProject = viewModel::renameProject,
                    onDeleteProject = viewModel::deleteProject,
                    onOpenLibrary = { selectedTab = AppTab.LIBRARY },
                    onOpenTab = { selectedTab = it }
                )
                AppTab.STYLE -> StyleBuilderScreen(
                    onExportMidi = { bytes, fileName ->
                        pendingMidi = bytes
                        midiExportLauncher.launch(fileName)
                    },
                    onExportStylePackage = { bytes, fileName ->
                        pendingStylePackage = bytes
                        stylePackageLauncher.launch(fileName)
                    },
                    onExportReferenceWav = { bytes, fileName ->
                        pendingWav = bytes
                        wavExportLauncher.launch(fileName)
                    },
                    onExportStemFile = { file, fileName ->
                        pendingStemFile = file
                        stemExportLauncher.launch(fileName)
                    },
                    onPlayAudio = viewModel::playAudioUri
                )
                AppTab.DRUMS -> DrumStudioScreen { pattern: DrumPattern ->
                    pendingMidi = StandardMidiWriter.writeDrumPattern(pattern)
                    midiExportLauncher.launch("MUSIC_STYLE_AI_Bateria_${pattern.tempoBpm}BPM.mid")
                }
                AppTab.MULTITRACK -> MultiTrackScreen()
                AppTab.EDITOR -> EditorLabScreen()
                AppTab.LIBRARY -> LibraryScreen(
                    items = library,
                    playback = playback,
                    onImport = { importLauncher.launch(arrayOf("*/*")) },
                    onPlay = viewModel::playItem,
                    onRename = viewModel::renameLibraryItem,
                    onDelete = viewModel::deleteLibraryItem
                )
                AppTab.SETTINGS -> SettingsScreen()
            }
        }
    }
}

@Composable
private fun HomeScreen(
    projects: List<MusicProjectEntity>,
    onCreateProject: (String) -> Unit,
    onRenameProject: (MusicProjectEntity, String) -> Unit,
    onDeleteProject: (MusicProjectEntity) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenTab: (AppTab) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var projectToRename by remember { mutableStateOf<MusicProjectEntity?>(null) }
    var projectToDelete by remember { mutableStateOf<MusicProjectEntity?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(15.dp))
                    .background(Brush.linearGradient(listOf(AccentBlue, AccentPurple))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = Color.White, modifier = Modifier.size(27.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("MUSIC STYLE AI", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
                Text("ESTUDIO MUSICAL PORTÁTIL", fontSize = 10.sp, color = TextSecondary, letterSpacing = 1.4.sp)
            }
            Spacer(Modifier.weight(1f))
            Surface(shape = CircleShape, color = Color(0xFF17352F)) {
                Text("V7.6", color = AccentCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp))
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, DividerDark)
        ) {
            Box(
                Modifier.fillMaxWidth().background(
                    Brush.linearGradient(listOf(Color(0xFF182B4A), Color(0xFF111827), Color(0xFF241E43)))
                ).padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("TU MÚSICA.\nTU ESTUDIO.\nTU ESTILO.", fontSize = 27.sp, lineHeight = 31.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "Graba, organiza y transforma tus ideas musicales desde tu Android.",
                        color = Color(0xFFD2DCEC), fontSize = 13.sp, lineHeight = 19.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { showCreateDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Spacer(Modifier.width(5.dp))
                            Text("Nuevo proyecto", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onOpenLibrary,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF263B5D)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.LibraryMusic, contentDescription = null)
                            Spacer(Modifier.width(5.dp))
                            Text("Biblioteca")
                        }
                    }
                }
            }
        }

        SectionHeading("Herramientas disponibles", "Abre los módulos que ya están integrados")
        val modules = listOf(
            ModuleInfo("Crear estilo desde MP3", "Análisis de audio, BPM, armonía y generación de borrador MIDI", "01", Icons.Outlined.AutoAwesome, AppTab.STYLE),
            ModuleInfo("Separación de instrumentos", "Preparación del modelo IA y separación cuando el modelo está disponible", "02", Icons.Outlined.MusicNote, AppTab.STYLE),
            ModuleInfo("Generador de ritmos", "Secuenciador de batería, patrones y exportación MIDI", "03", Icons.Outlined.GraphicEq, AppTab.DRUMS),
            ModuleInfo("Estudio Multitrack", "Grabación PCM de 10 pistas, mezcla, volumen, paneo, mute y solo", "04", Icons.Outlined.GraphicEq, AppTab.MULTITRACK),
            ModuleInfo("Editor MIDI y SoundFont", "Piano Roll, lectura MIDI, SF2, FluidSynth y USB MIDI", "04", Icons.Outlined.Piano, AppTab.EDITOR),
            ModuleInfo("Biblioteca musical", "Importar y organizar archivos y proyectos", "05", Icons.Outlined.LibraryMusic, AppTab.LIBRARY)
        )
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            modules.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    pair.forEach { module ->
                        ModuleCard(module, Modifier.weight(1f)) { onOpenTab(module.destination) }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, DividerDark)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Módulos pendientes de integración", fontWeight = FontWeight.Bold, color = TextPrimary)
                Text("Estudio de audio multipista de 10 pistas, efectos por pista, exportación nativa Korg STY y conversión Korg–Yamaha. No se presentan como funciones terminadas en esta compilación.", color = TextSecondary, fontSize = 11.sp, lineHeight = 16.sp)
            }
        }

        SectionHeading("Proyectos recientes", "Guardados en este dispositivo")
        if (projects.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.FolderOpen,
                title = "Todavía no tienes proyectos",
                subtitle = "Crea uno para comenzar a organizar tu trabajo musical."
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                projects.take(5).forEach { project ->
                    ProjectRow(
                        project = project,
                        onRename = { projectToRename = project },
                        onDelete = { projectToDelete = project }
                    )
                }
            }
        }
        Text(
            "Compilación de evaluación V7.6 · Multitrack inicial integrado; consulta las funciones pendientes antes de producción.",
            color = TextSecondary, fontSize = 11.sp, lineHeight = 16.sp
        )
    }

    if (showCreateDialog) {
        NameDialog(
            title = "Crear proyecto",
            label = "Nombre del proyecto",
            confirmLabel = "Crear",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name -> onCreateProject(name); showCreateDialog = false }
        )
    }
    projectToRename?.let { project ->
        NameDialog(
            title = "Renombrar proyecto",
            label = "Nuevo nombre",
            initialValue = project.name,
            confirmLabel = "Guardar",
            onDismiss = { projectToRename = null },
            onConfirm = { name -> onRenameProject(project, name); projectToRename = null }
        )
    }
    projectToDelete?.let { project ->
        ConfirmDeleteDialog(
            title = "Eliminar proyecto",
            message = "¿Deseas eliminar ‘${project.name}’? Esta acción no se puede deshacer.",
            onDismiss = { projectToDelete = null },
            onConfirm = { onDeleteProject(project); projectToDelete = null }
        )
    }
}

private data class ModuleInfo(
    val title: String,
    val subtitle: String,
    val number: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val destination: AppTab
)

@Composable
private fun ModuleCard(info: ModuleInfo, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(17.dp),
        border = BorderStroke(1.dp, DividerDark)
    ) {
        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(PanelRaised),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(info.icon, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.weight(1f))
                Text(info.number, color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Text(info.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 2, minLines = 2)
            Text(info.subtitle, color = TextSecondary, fontSize = 10.sp, lineHeight = 14.sp, minLines = 2)
            Surface(color = Color(0xFF17352F), shape = RoundedCornerShape(20.dp)) {
                Text("ABRIR MÓDULO", color = AccentCyan, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
            }
        }
    }
}

@Composable
private fun LibraryScreen(
    items: List<LibraryItemEntity>,
    playback: PlaybackUiState,
    onImport: () -> Unit,
    onPlay: (LibraryItemEntity) -> Unit,
    onRename: (LibraryItemEntity, String) -> Unit,
    onDelete: (LibraryItemEntity) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(LibraryCategory.ALL) }
    var itemToRename by remember { mutableStateOf<LibraryItemEntity?>(null) }
    var itemToDelete by remember { mutableStateOf<LibraryItemEntity?>(null) }

    val filtered = items.filter { item ->
        val matchesQuery = item.displayName.contains(query, ignoreCase = true) || item.extension.contains(query, ignoreCase = true)
        val matchesCategory = category == LibraryCategory.ALL || item.category == category
        matchesQuery && matchesCategory
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Biblioteca musical", fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                Text("Tus archivos organizados en un solo lugar", color = TextSecondary, fontSize = 12.sp)
            }
            Button(
                onClick = onImport,
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Importar")
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Buscar canción, MIDI o estilo…", color = TextSecondary) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = TextSecondary) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(LibraryCategory.ALL, LibraryCategory.AUDIO, LibraryCategory.MIDI, LibraryCategory.STYLES).forEach { option ->
                FilterChip(
                    selected = category == option,
                    onClick = { category = option },
                    label = { Text(option.label, fontSize = 11.sp) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("${filtered.size} archivo(s) · ${formatBytes(items.sumOf { it.sizeBytes })} almacenados", color = TextSecondary, fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
        if (filtered.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyState(
                    icon = Icons.Outlined.LibraryMusic,
                    title = if (items.isEmpty()) "Tu biblioteca está vacía" else "No se encontraron archivos",
                    subtitle = if (items.isEmpty()) "Importa audio, MIDI o archivos de estilos desde tu celular." else "Prueba con otro nombre o categoría."
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 10.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    LibraryItemRow(
                        item = item,
                        isCurrent = playback.title == item.displayName,
                        onPlay = { onPlay(item) },
                        onRename = { itemToRename = item },
                        onDelete = { itemToDelete = item }
                    )
                }
            }
        }
        Text(
            "Nota: importar un archivo lo copia al almacenamiento privado de MUSIC STYLE AI. Los formatos Korg/Yamaha se guardan, pero todavía no se interpretan ni convierten.",
            color = TextSecondary, fontSize = 10.sp, lineHeight = 14.sp,
            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
        )
    }

    itemToRename?.let { item ->
        NameDialog(
            title = "Renombrar archivo",
            label = "Nombre visible",
            initialValue = item.displayName,
            confirmLabel = "Guardar",
            onDismiss = { itemToRename = null },
            onConfirm = { name -> onRename(item, name); itemToRename = null }
        )
    }
    itemToDelete?.let { item ->
        ConfirmDeleteDialog(
            title = "Eliminar archivo",
            message = "¿Deseas eliminar ‘${item.originalName}’ de la biblioteca?",
            onDismiss = { itemToDelete = null },
            onConfirm = { onDelete(item); itemToDelete = null }
        )
    }
}

@Composable
private fun LibraryItemRow(
    item: LibraryItemEntity,
    isCurrent: Boolean,
    onPlay: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = if (isCurrent) Color(0xFF172B48) else Panel),
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(1.dp, if (isCurrent) AccentBlue.copy(alpha = 0.65f) else DividerDark)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(PanelRaised),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (item.category) {
                        LibraryCategory.AUDIO -> Icons.Outlined.GraphicEq
                        LibraryCategory.MIDI -> Icons.Outlined.Piano
                        LibraryCategory.STYLES -> Icons.Outlined.MusicNote
                        else -> Icons.Outlined.FolderOpen
                    },
                    contentDescription = null,
                    tint = when (item.category) {
                        LibraryCategory.AUDIO -> AccentCyan
                        LibraryCategory.MIDI -> AccentPurple
                        LibraryCategory.STYLES -> AccentBlue
                        else -> TextSecondary
                    }
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(item.displayName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${item.extension.uppercase(Locale.ROOT)} · ${formatBytes(item.sizeBytes)}", color = TextSecondary, fontSize = 10.sp)
            }
            IconButton(onClick = onPlay) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = "Reproducir o abrir", tint = if (item.isPlayableAudio) AccentCyan else TextSecondary)
            }
            IconButton(onClick = onRename) {
                Icon(Icons.Outlined.Edit, contentDescription = "Renombrar", tint = TextSecondary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar", tint = Color(0xFFFF7D8C))
            }
        }
    }
}

@Composable
private fun MiniPlayer(
    state: PlaybackUiState,
    onToggle: () -> Unit,
    onStop: () -> Unit,
    onSeek: (Long) -> Unit
) {
    Column(
        Modifier.fillMaxWidth().background(Color(0xFF101C2D)).padding(horizontal = 14.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = AccentCyan)
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(state.title ?: "Sin reproducción", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (state.isReady) "Audio listo" else "Preparando audio…", fontSize = 10.sp, color = TextSecondary)
            }
            IconButton(onClick = onToggle) {
                Icon(if (state.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = "Pausar o continuar", tint = TextPrimary)
            }
            IconButton(onClick = onStop) {
                Icon(Icons.Outlined.Stop, contentDescription = "Detener", tint = TextSecondary)
            }
        }
        Slider(
            value = state.positionMs.toFloat().coerceIn(0f, state.durationMs.coerceAtLeast(1L).toFloat()),
            onValueChange = { onSeek(it.toLong()) },
            valueRange = 0f..state.durationMs.coerceAtLeast(1L).toFloat(),
            enabled = state.isReady && state.durationMs > 0L
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatPlaybackTime(state.positionMs), color = TextSecondary, fontSize = 9.sp)
            Text(formatPlaybackTime(state.durationMs), color = TextSecondary, fontSize = 9.sp)
        }
    }
}

private fun formatPlaybackTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0L) / 1000L).toInt()
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

@Composable
private fun ProjectRow(
    project: MusicProjectEntity,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, DividerDark)
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = AccentBlue)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(project.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Creado ${formatDate(project.createdAt)}", fontSize = 10.sp, color = TextSecondary)
            }
            IconButton(onClick = onRename) { Icon(Icons.Outlined.Edit, contentDescription = "Renombrar proyecto", tint = TextSecondary) }
            IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar proyecto", tint = Color(0xFFFF7D8C)) }
        }
    }
}

@Composable
private fun SettingsScreen() {
    val context = LocalContext.current
    val model = listOf(Build.MANUFACTURER, Build.MODEL).filter { it.isNotBlank() }.joinToString(" ")
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Configuración", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Text("Información de esta instalación", color = TextSecondary, fontSize = 12.sp)
        SettingsInfoCard("Dispositivo", model.ifBlank { "Android" }, Icons.Outlined.Memory)
        SettingsInfoCard("Sistema operativo", "Android ${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}", Icons.Outlined.Settings)
        SettingsInfoCard("Almacenamiento de la app", context.filesDir.absolutePath, Icons.Outlined.FolderOpen)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, DividerDark)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Estado del proyecto", fontWeight = FontWeight.Bold)
                Text("MUSIC STYLE AI · 0.1.0-alpha01", color = AccentCyan, fontSize = 12.sp)
                Text("Fase 1: interfaz, proyectos y biblioteca local. El motor de grabación, MIDI, IA y conversión de estilos todavía no están habilitados.", color = TextSecondary, fontSize = 12.sp, lineHeight = 18.sp)
            }
        }
        Text("La información de RAM, GPU, latencia y dispositivos USB se medirá en la fase de diagnóstico de hardware; no se mostrarán valores estimados como si fueran mediciones reales.", color = TextSecondary, fontSize = 11.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun SettingsInfoCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, DividerDark)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = AccentCyan)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Text(value, color = TextSecondary, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, fontSize = 11.sp, color = TextSecondary)
    }
}

@Composable
private fun EmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(22.dp)) {
        Box(Modifier.size(58.dp).clip(CircleShape).background(PanelRaised), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(27.dp))
        }
        Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(subtitle, color = TextSecondary, fontSize = 11.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun NameDialog(
    title: String,
    label: String,
    initialValue: String = "",
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember(title, initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                singleLine = true
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(value) }, enabled = value.isNotBlank()) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
        containerColor = Panel
    )
}

@Composable
private fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message, color = TextSecondary) },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Eliminar", color = Color(0xFFFF7D8C)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
        containerColor = Panel
    )
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> String.format(Locale.getDefault(), "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.getDefault(), "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}

private fun formatDate(timestamp: Long): String =
    java.text.SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(java.util.Date(timestamp))
