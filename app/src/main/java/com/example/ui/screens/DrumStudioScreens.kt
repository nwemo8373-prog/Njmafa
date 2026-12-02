package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.DrumStudioState
import com.example.domain.model.DrumKitType
import com.example.domain.model.DrumPadType
import com.example.domain.model.DrumPattern
import com.example.ui.components.GlassCard
import com.example.ui.components.NajmAmbientBackground
import com.example.ui.components.NajmTopBar
import com.example.ui.theme.NajmCrimsonError
import com.example.ui.theme.NajmElectricBlue
import com.example.ui.theme.NajmMetallicSilver
import com.example.ui.theme.NajmMutedSilver
import com.example.ui.theme.NajmNeonViolet
import com.example.ui.theme.NajmObsidian
import com.example.ui.theme.NajmSurfaceElevated
import com.example.ui.theme.NajmVioletGlow

@Composable
fun DrumStudioScreen(
    state: DrumStudioState,
    isMusicPlaying: Boolean,
    onSelectKit: (DrumKitType) -> Unit,
    onSetBpm: (Int) -> Unit,
    onTriggerPad: (DrumPadType) -> Unit,
    onToggleLoop: () -> Unit,
    onToggleTapRecord: () -> Unit,
    onImportCustomSample: (DrumPadType) -> Unit,
    onToggleMusicPlayback: () -> Unit,
    onOpenBeatMaker: () -> Unit,
    onBack: () -> Unit,
) {
    NajmAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("drum_studio_screen"),
        ) {
            NajmTopBar(
                title = "NAJM DRUM STUDIO",
                subtitle = "${state.selectedKit.labelEn} • ${state.bpm} BPM",
                onBack = onBack,
                trailing = {
                    OutlinedButton(onClick = onOpenBeatMaker, modifier = Modifier.testTag("open_beat_maker_button")) {
                        Icon(Icons.Default.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Beat Maker")
                    }
                },
            )

            // Kits selector
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(DrumKitType.entries) { kit ->
                    FilterChip(
                        selected = state.selectedKit == kit,
                        onClick = { onSelectKit(kit) },
                        label = { Text(kit.labelEn) },
                    )
                }
            }

            // BPM & Transport controls
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Tempo: ${state.bpm} BPM", style = MaterialTheme.typography.titleMedium, color = NajmElectricBlue)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onToggleLoop,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.isPlayingLoop) NajmElectricBlue else NajmNeonViolet,
                                contentColor = NajmObsidian,
                            ),
                            modifier = Modifier.testTag("drum_loop_toggle"),
                        ) {
                            Icon(if (state.isPlayingLoop) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (state.isPlayingLoop) "Stop Loop" else "Play Loop")
                        }
                        FilterChip(
                            selected = state.isRecordingTaps,
                            onClick = onToggleTapRecord,
                            label = { Text("Rec") },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.FiberManualRecord,
                                    contentDescription = null,
                                    tint = if (state.isRecordingTaps) NajmCrimsonError else NajmMutedSilver,
                                    modifier = Modifier.size(14.dp),
                                )
                            },
                        )
                    }
                }
                Slider(
                    value = state.bpm.toFloat(),
                    onValueChange = { onSetBpm(it.toInt()) },
                    valueRange = 50f..220f,
                )
                OutlinedButton(onClick = onToggleMusicPlayback, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isMusicPlaying) "Pause Background Song Mix" else "Mix Drums With Current Song")
                }
            }

            // 9 Drum Pads Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(DrumPadType.entries) { pad ->
                    val isLit = state.lastTriggeredPad == pad
                    val hasCustom = state.customSamples.containsKey(pad)
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    if (isLit) listOf(NajmElectricBlue.copy(alpha = 0.5f), NajmNeonViolet.copy(alpha = 0.5f))
                                    else listOf(NajmSurfaceElevated, NajmObsidian.copy(alpha = 0.9f)),
                                ),
                            )
                            .border(
                                1.5.dp,
                                if (isLit) NajmElectricBlue else NajmNeonViolet.copy(alpha = 0.45f),
                                RoundedCornerShape(20.dp),
                            )
                            .clickable { onTriggerPad(pad) }
                            .padding(10.dp)
                            .testTag("drum_pad_${pad.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(pad.shortLabel, style = MaterialTheme.typography.labelMedium, color = NajmElectricBlue)
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = "Import custom ${pad.label} sample",
                                    tint = if (hasCustom) NajmVioletGlow else NajmMutedSilver,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { onImportCustomSample(pad) },
                                )
                            }
                            Text(
                                text = pad.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = NajmMetallicSilver,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BeatMakerScreen(
    state: DrumStudioState,
    savedPatterns: List<DrumPattern>,
    onSelectKit: (DrumKitType) -> Unit,
    onSetBpm: (Int) -> Unit,
    onToggleStep: (DrumPadType, Int) -> Unit,
    onToggleLoop: () -> Unit,
    onClearGrid: () -> Unit,
    onSavePattern: (String) -> Unit,
    onLoadPattern: (DrumPattern) -> Unit,
    onDeletePattern: (Long) -> Unit,
    onBack: () -> Unit,
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var patternName by remember { mutableStateOf("") }

    NajmAmbientBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("beat_maker_screen"),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                NajmTopBar(
                    title = "Beat Maker Sequencer",
                    subtitle = "${state.bpm} BPM • 16-Step Matrix",
                    onBack = onBack,
                    trailing = {
                        IconButton(onClick = { showSaveDialog = true }, modifier = Modifier.testTag("save_beat_button")) {
                            Icon(Icons.Default.Save, contentDescription = "Save beat", tint = NajmElectricBlue)
                        }
                    },
                )
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(onClick = onToggleLoop) {
                            Icon(if (state.isPlayingLoop) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (state.isPlayingLoop) "Stop" else "Play Loop")
                        }
                        Text("${state.bpm} BPM", style = MaterialTheme.typography.titleMedium, color = NajmElectricBlue)
                        OutlinedButton(onClick = onClearGrid) { Text("Clear") }
                    }
                    Slider(
                        value = state.bpm.toFloat(),
                        onValueChange = { onSetBpm(it.toInt()) },
                        valueRange = 50f..220f,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(DrumKitType.entries) { kit ->
                            FilterChip(
                                selected = state.selectedKit == kit,
                                onClick = { onSelectKit(kit) },
                                label = { Text(kit.labelEn) },
                            )
                        }
                    }
                }
            }

            // 16-Step Grid
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    val scrollState = rememberScrollState()
                    Column(
                        modifier = Modifier.horizontalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DrumPadType.entries.forEach { pad ->
                            val rowSteps = state.grid[pad] ?: List(16) { false }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = pad.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NajmMetallicSilver,
                                    modifier = Modifier.width(46.dp),
                                )
                                rowSteps.forEachIndexed { stepIdx, active ->
                                    val isCurrent = state.currentStep == stepIdx
                                    val bg = when {
                                        active && isCurrent -> NajmElectricBlue
                                        active -> NajmNeonViolet
                                        isCurrent -> NajmMetallicSilver.copy(alpha = 0.25f)
                                        else -> NajmObsidian.copy(alpha = 0.65f)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 2.dp)
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(bg)
                                            .border(
                                                1.dp,
                                                if (stepIdx % 4 == 0) NajmElectricBlue.copy(alpha = 0.4f) else NajmMetallicSilver.copy(alpha = 0.14f),
                                                RoundedCornerShape(6.dp),
                                            )
                                            .clickable { onToggleStep(pad, stepIdx) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Saved Beats (${savedPatterns.size})", style = MaterialTheme.typography.titleLarge, color = NajmMetallicSilver)
            }

            items(savedPatterns, key = { it.id }) { pattern ->
                GlassCard(
                    onClick = { onLoadPattern(pattern) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pattern.name, style = MaterialTheme.typography.titleMedium, color = NajmMetallicSilver)
                            Text(
                                "${pattern.bpm} BPM • ${pattern.kitType.labelEn}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NajmMutedSilver,
                            )
                        }
                        IconButton(onClick = { onLoadPattern(pattern) }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Load beat", tint = NajmElectricBlue)
                        }
                        IconButton(onClick = { onDeletePattern(pattern.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete beat", tint = NajmCrimsonError)
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Beat Pattern") },
            text = {
                OutlinedTextField(
                    value = patternName,
                    onValueChange = { patternName = it },
                    label = { Text("Pattern name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSavePattern(patternName)
                    patternName = ""
                    showSaveDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            },
        )
    }
}
