package com.musicstyleai.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musicstyleai.app.audio.HarmonicAnalyzer
import com.musicstyleai.app.ui.theme.AccentCyan
import com.musicstyleai.app.ui.theme.PanelRaised
import com.musicstyleai.app.ui.theme.TextPrimary
import com.musicstyleai.app.ui.theme.TextSecondary

private val chordChoices = listOf(
    "C","Cm","C#","C#m","D","Dm","D#","D#m","E","Em","F","Fm",
    "F#","F#m","G","Gm","G#","G#m","A","Am","A#","A#m","B","Bm"
)

@Composable
fun ChordTimelineEditor(
    chords: List<HarmonicAnalyzer.ChordPoint>,
    onChordChanged: (Int, String) -> Unit
) {
    var expandedIndex by remember { mutableStateOf<Int?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("ACORDES ESTIMADOS · TOCA PARA CORREGIR", color = AccentCyan, fontSize = 10.sp)
        chords.forEachIndexed { index, point ->
            Card(colors = CardDefaults.cardColors(containerColor = PanelRaised), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val sec = point.timeSeconds.toInt()
                        Text("${sec / 60}:${(sec % 60).toString().padStart(2, '0')}", color = TextSecondary, fontSize = 10.sp)
                        Text("Confianza relativa ${(point.confidence * 100).toInt()}%", color = TextSecondary, fontSize = 9.sp)
                    }
                    TextButton(onClick = { expandedIndex = index }) { Text(point.chord, color = TextPrimary) }
                    DropdownMenu(expanded = expandedIndex == index, onDismissRequest = { expandedIndex = null }) {
                        chordChoices.forEach { chord ->
                            DropdownMenuItem(text = { Text(chord) }, onClick = {
                                onChordChanged(index, chord)
                                expandedIndex = null
                            })
                        }
                    }
                }
            }
        }
    }
}
