package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioDspState
import com.example.audio.AudioRouteState
import com.example.audio.KaraokeUiState
import com.example.domain.model.AudioTrack
import com.example.domain.model.EqualizerPreset
import com.example.domain.model.KaraokeRecording
import com.example.domain.model.LyricLine
import com.example.ui.components.GlassCard
import com.example.ui.components.NajmAmbientBackground
import com.example.ui.components.NajmTopBar
import com.example.ui.components.formatDuration
import com.example.ui.theme.NajmCrimsonError
import com.example.ui.theme.NajmElectricBlue
import com.example.ui.theme.NajmMetallicSilver
import com.example.ui.theme.NajmMutedSilver
import com.example.ui.theme.NajmNeonViolet
import com.example.ui.theme.NajmObsidian

@Composable
fun EqualizerScreen(
    dspState: AudioDspState,
    routeState: AudioRouteState,
    onApplyPreset: (EqualizerPreset) -> Unit,
    onUpdateDsp: (
        enabled: Boolean,
        preset: EqualizerPreset,
        bands: List<Float>,
        bass: Int,
        virtualizer: Int,
        treble: Float,
        balance: Float,
        normalization: Boolean,
        safeVolume: Boolean,
    ) -> Unit,
    onBack: () -> Unit,
) {
    NajmAmbientBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("equalizer_screen"),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                NajmTopBar(
                    title = "Audio Equalizer",
                    subtitle = "${dspState.hardwareBandCount}-Band Hardware DSP • ${routeState.activeRouteName}",
                    onBack = onBack,
                    trailing = {
                        Switch(
                            checked = dspState.enabled,
                            onCheckedChange = {
                                onUpdateDsp(
                                    it,
                                    dspState.activePreset,
                                    dspState.normalizedBands,
                                    dspState.bassBoostStrength,
                                    dspState.virtualizerStrength,
                                    dspState.trebleBoost,
                                    dspState.balance,
                                    dspState.normalizationEnabled,
                                    dspState.safeVolumeLimit,
                                )
                            },
                        )
                    },
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EqualizerPreset.entries) { preset ->
                        FilterChip(
                            selected = dspState.activePreset == preset,
                            onClick = { onApplyPreset(preset) },
                            label = { Text(preset.labelEn) },
                        )
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Frequency Bands (${dspState.hardwareBandCount} active on device)",
                        style = MaterialTheme.typography.titleMedium,
                        color = NajmMetallicSilver,
                    )
                    Spacer(Modifier.height(8.dp))
                    dspState.normalizedBands.forEachIndexed { idx, value ->
                        val labelHz = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)[idx]
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (labelHz >= 1000) "${labelHz / 1000}kHz" else "${labelHz}Hz",
                                style = MaterialTheme.typography.labelMedium,
                                color = NajmElectricBlue,
                                modifier = Modifier.width(54.dp),
                            )
                            Slider(
                                value = value,
                                onValueChange = { newVal ->
                                    val copy = dspState.normalizedBands.toMutableList()
                                    copy[idx] = newVal
                                    onUpdateDsp(
                                        dspState.enabled,
                                        EqualizerPreset.CUSTOM,
                                        copy,
                                        dspState.bassBoostStrength,
                                        dspState.virtualizerStrength,
                                        dspState.trebleBoost,
                                        dspState.balance,
                                        dspState.normalizationEnabled,
                                        dspState.safeVolumeLimit,
                                    )
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Bass, Treble, Virtualizer & Balance", style = MaterialTheme.typography.titleMedium, color = NajmMetallicSilver)
                    Spacer(Modifier.height(8.dp))

                    Text("Bass Boost (${dspState.bassBoostStrength / 10}%)", color = NajmMutedSilver)
                    Slider(
                        value = dspState.bassBoostStrength.toFloat(),
                        onValueChange = {
                            onUpdateDsp(
                                dspState.enabled, dspState.activePreset, dspState.normalizedBands,
                                it.toInt(), dspState.virtualizerStrength, dspState.trebleBoost,
                                dspState.balance, dspState.normalizationEnabled, dspState.safeVolumeLimit,
                            )
                        },
                        valueRange = 0f..1000f,
                    )

                    Text("3D Virtualizer (${dspState.virtualizerStrength / 10}%)", color = NajmMutedSilver)
                    Slider(
                        value = dspState.virtualizerStrength.toFloat(),
                        onValueChange = {
                            onUpdateDsp(
                                dspState.enabled, dspState.activePreset, dspState.normalizedBands,
                                dspState.bassBoostStrength, it.toInt(), dspState.trebleBoost,
                                dspState.balance, dspState.normalizationEnabled, dspState.safeVolumeLimit,
                            )
                        },
                        valueRange = 0f..1000f,
                    )

                    Text("Treble Clarity (${(dspState.trebleBoost * 100).toInt()}%)", color = NajmMutedSilver)
                    Slider(
                        value = dspState.trebleBoost,
                        onValueChange = {
                            onUpdateDsp(
                                dspState.enabled, dspState.activePreset, dspState.normalizedBands,
                                dspState.bassBoostStrength, dspState.virtualizerStrength, it,
                                dspState.balance, dspState.normalizationEnabled, dspState.safeVolumeLimit,
                            )
                        },
                    )

                    Text("Stereo Balance (L / R: ${"%.2f".format(dspState.balance)})", color = NajmMutedSilver)
                    Slider(
                        value = dspState.balance,
                        onValueChange = {
                            onUpdateDsp(
                                dspState.enabled, dspState.activePreset, dspState.normalizedBands,
                                dspState.bassBoostStrength, dspState.virtualizerStrength, dspState.trebleBoost,
                                it, dspState.normalizationEnabled, dspState.safeVolumeLimit,
                            )
                        },
                        valueRange = -1f..1f,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Sound Normalization", color = NajmMetallicSilver)
                        Switch(
                            checked = dspState.normalizationEnabled,
                            onCheckedChange = {
                                onUpdateDsp(
                                    dspState.enabled, dspState.activePreset, dspState.normalizedBands,
                                    dspState.bassBoostStrength, dspState.virtualizerStrength, dspState.trebleBoost,
                                    dspState.balance, it, dspState.safeVolumeLimit,
                                )
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Safe Volume Limiter", color = NajmMetallicSilver)
                        Switch(
                            checked = dspState.safeVolumeLimit,
                            onCheckedChange = {
                                onUpdateDsp(
                                    dspState.enabled, dspState.activePreset, dspState.normalizedBands,
                                    dspState.bassBoostStrength, dspState.virtualizerStrength, dspState.trebleBoost,
                                    dspState.balance, dspState.normalizationEnabled, it,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LyricsScreen(
    currentTrack: AudioTrack?,
    lyrics: List<LyricLine>,
    activeIndex: Int,
    fontSizeSp: Float,
    onSetFontSize: (Float) -> Unit,
    onImportLrc: () -> Unit,
    onSaveCustomLyrics: (String) -> Unit,
    onSeekTo: (Long) -> Unit,
    onOpenKaraoke: () -> Unit,
    onBack: () -> Unit,
) {
    var fullscreen by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var lyricsDraft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && activeIndex < lyrics.size) {
            runCatching { listState.animateScrollToItem(activeIndex) }
        }
    }

    NajmAmbientBackground {
        Column(modifier = Modifier.fillMaxSize().testTag("lyrics_screen")) {
            if (!fullscreen) {
                NajmTopBar(
                    title = "Synchronized Lyrics",
                    subtitle = currentTrack?.title ?: "No active track",
                    onBack = onBack,
                    trailing = {
                        Row {
                            IconButton(onClick = onImportLrc) {
                                Icon(Icons.Default.FolderOpen, contentDescription = "Import LRC file", tint = NajmElectricBlue)
                            }
                            IconButton(onClick = { showEditDialog = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit lyrics", tint = NajmMetallicSilver)
                            }
                            IconButton(onClick = { fullscreen = true }) {
                                Icon(Icons.Default.Fullscreen, contentDescription = "Fullscreen lyrics", tint = NajmMetallicSilver)
                            }
                        }
                    },
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Font: ${fontSizeSp.toInt()}sp", style = MaterialTheme.typography.labelMedium, color = NajmMutedSilver)
                    Slider(
                        value = fontSizeSp,
                        onValueChange = onSetFontSize,
                        valueRange = 14f..34f,
                        modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                    )
                    Button(onClick = onOpenKaraoke) { Text("Karaoke") }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    IconButton(onClick = { fullscreen = false }) {
                        Icon(Icons.Default.FullscreenExit, contentDescription = "Exit fullscreen", tint = NajmElectricBlue)
                    }
                }
            }

            if (lyrics.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("No LRC lyrics loaded for this track", style = MaterialTheme.typography.titleLarge, color = NajmMetallicSilver)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Import a .lrc file (Arabic or English) or paste timestamped lyrics.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NajmMutedSilver,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onImportLrc) { Text("Import .LRC") }
                        OutlinedButton(onClick = { showEditDialog = true }) { Text("Paste Lyrics") }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(20.dp, 16.dp, 20.dp, 120.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    itemsIndexed(lyrics) { idx, line ->
                        val isActive = idx == activeIndex
                        Text(
                            text = line.text,
                            fontSize = if (isActive) (fontSizeSp + 3f).sp else fontSizeSp.sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                            color = if (isActive) NajmElectricBlue else NajmMutedSilver.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSeekTo(line.timestampMs) }
                                .padding(vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Paste LRC or Plain Lyrics") },
            text = {
                OutlinedTextField(
                    value = lyricsDraft,
                    onValueChange = { lyricsDraft = it },
                    placeholder = { Text("[00:12.50] First lyric line...") },
                    minLines = 5,
                    maxLines = 10,
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSaveCustomLyrics(lyricsDraft)
                    showEditDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun KaraokeScreen(
    currentTrack: AudioTrack?,
    lyrics: List<LyricLine>,
    activeLyricIdx: Int,
    karaokeState: KaraokeUiState,
    recordings: List<KaraokeRecording>,
    hasMicPermission: Boolean,
    hasInstrumentalStem: Boolean,
    onRequestMicPermission: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onSetVolumes: (Float, Float) -> Unit,
    onMixAndSave: () -> Unit,
    onPlayRecording: (KaraokeRecording) -> Unit,
    onDeleteRecording: (KaraokeRecording) -> Unit,
    onOpenAiStudio: () -> Unit,
    onBack: () -> Unit,
) {
    NajmAmbientBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("karaoke_screen"),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                NajmTopBar(
                    title = "Karaoke Studio",
                    subtitle = currentTrack?.title ?: "Select a song first",
                    onBack = onBack,
                )
            }

            item {
                GlassCard(
                    glowColor = if (hasInstrumentalStem) NajmElectricBlue else NajmNeonViolet,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (hasInstrumentalStem) {
                            "Instrumental Stem Ready — Singing without lead vocals."
                        } else {
                            "Using Original Track. Separate Instrumental in NAJM AI STUDIO for vocal-free backing."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = NajmMetallicSilver,
                    )
                    if (!hasInstrumentalStem) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onOpenAiStudio) { Text("Separate Instrumental in AI Studio") }
                    }
                }
            }

            // Synced Lyrics preview card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Live Lyrics Cue", style = MaterialTheme.typography.labelMedium, color = NajmElectricBlue)
                    Spacer(Modifier.height(8.dp))
                    if (lyrics.isEmpty()) {
                        Text("Load LRC lyrics in the Lyrics screen for synchronized singing.", color = NajmMutedSilver)
                    } else {
                        val activeText = lyrics.getOrNull(activeLyricIdx)?.text ?: lyrics.first().text
                        val nextText = lyrics.getOrNull(activeLyricIdx + 1)?.text ?: ""
                        Text(activeText, style = MaterialTheme.typography.titleLarge, color = NajmElectricBlue)
                        if (nextText.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(nextText, style = MaterialTheme.typography.bodyLarge, color = NajmMutedSilver)
                        }
                    }
                }
            }

            // Explicit Mic Consent & Recorder
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Microphone Recording & Vocal Mixer", style = MaterialTheme.typography.titleMedium, color = NajmMetallicSilver)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "NAJM MUSIC never records audio in the background without your explicit permission and button press.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NajmMutedSilver,
                    )
                    Spacer(Modifier.height(10.dp))

                    if (!hasMicPermission) {
                        Button(
                            onClick = onRequestMicPermission,
                            modifier = Modifier.fillMaxWidth().testTag("grant_mic_button"),
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Allow Microphone for Karaoke")
                        }
                    } else {
                        if (karaokeState.isRecording) {
                            LinearProgressIndicator(
                                progress = { karaokeState.micLevel },
                                modifier = Modifier.fillMaxWidth(),
                                color = NajmCrimsonError,
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { if (karaokeState.isRecording) onStopRecording() else onStartRecording() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (karaokeState.isRecording) NajmCrimsonError else NajmNeonViolet,
                                    contentColor = NajmObsidian,
                                ),
                                modifier = Modifier.weight(1f).testTag("karaoke_record_button"),
                            ) {
                                Icon(if (karaokeState.isRecording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (karaokeState.isRecording) "Stop Rec" else "Record Vocals")
                            }
                            Button(
                                enabled = karaokeState.recordedMicPath != null && !karaokeState.isMixing && !karaokeState.isRecording,
                                onClick = onMixAndSave,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(if (karaokeState.isMixing) "Mixing..." else "Mix & Save")
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Music Level (${(karaokeState.musicVolume * 100).toInt()}%)", color = NajmMutedSilver)
                    Slider(
                        value = karaokeState.musicVolume,
                        onValueChange = { onSetVolumes(it, karaokeState.micVolume) },
                        valueRange = 0f..1.5f,
                    )
                    Text("Mic Vocal Level (${(karaokeState.micVolume * 100).toInt()}%)", color = NajmMutedSilver)
                    Slider(
                        value = karaokeState.micVolume,
                        onValueChange = { onSetVolumes(karaokeState.musicVolume, it) },
                        valueRange = 0f..1.5f,
                    )

                    if (karaokeState.statusMessage.isNotBlank()) {
                        Text(karaokeState.statusMessage, style = MaterialTheme.typography.bodyMedium, color = NajmElectricBlue)
                    }
                }
            }

            item {
                Text("Saved Karaoke Takes (${recordings.size})", style = MaterialTheme.typography.titleLarge, color = NajmMetallicSilver)
            }

            items(recordings, key = { it.id }) { rec ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.songTitle, style = MaterialTheme.typography.titleMedium, color = NajmMetallicSilver)
                            Text(formatDuration(rec.durationMs), style = MaterialTheme.typography.bodyMedium, color = NajmMutedSilver)
                        }
                        IconButton(onClick = { onPlayRecording(rec) }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play recording", tint = NajmElectricBlue)
                        }
                        IconButton(onClick = { onDeleteRecording(rec) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete recording", tint = NajmCrimsonError)
                        }
                    }
                }
            }
        }
    }
}
