package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.audio.DeviceAiCapability
import com.example.domain.model.AudioTrack
import com.example.domain.model.StemJob
import com.example.domain.model.StemProcessingMode
import com.example.domain.model.StemQuality
import com.example.domain.model.StemType
import com.example.ui.components.GlassCard
import com.example.ui.components.NajmAmbientBackground
import com.example.ui.components.NajmTopBar
import com.example.ui.navigation.NajmRoute
import com.example.ui.theme.NajmCrimsonError
import com.example.ui.theme.NajmElectricBlue
import com.example.ui.theme.NajmMetallicSilver
import com.example.ui.theme.NajmMutedSilver
import com.example.ui.theme.NajmNeonViolet
import com.example.ui.theme.NajmObsidian
import com.example.ui.theme.NajmSuccessGreen
import com.example.ui.theme.NajmWarningAmber

@Composable
fun AiStudioScreen(
    tracks: List<AudioTrack>,
    currentTrack: AudioTrack?,
    capability: DeviceAiCapability,
    stemJobs: List<StemJob>,
    isSeparating: Boolean,
    progress: Float,
    statusMessage: String,
    cloudConsent: Boolean,
    cloudUrl: String,
    focusStem: StemType? = null,
    onPickSourceAudio: () -> Unit,
    onImportOnnxModel: () -> Unit,
    onStartSeparation: (AudioTrack, StemProcessingMode, StemQuality) -> Unit,
    onPlayStem: (StemJob, StemType) -> Unit,
    onPlayOriginal: (AudioTrack) -> Unit,
    onDeleteJob: (String) -> Unit,
    onClearTempFiles: () -> Unit,
    onUpdateCloudSettings: (Boolean, String) -> Unit,
    onNavigateStemDetail: (NajmRoute) -> Unit,
    onBack: () -> Unit,
) {
    var selectedTrack by remember(currentTrack, tracks) {
        mutableStateOf(currentTrack ?: tracks.firstOrNull())
    }
    var selectedMode by remember { mutableStateOf(StemProcessingMode.LOCAL_ONNX) }
    var selectedQuality by remember { mutableStateOf(StemQuality.BALANCED) }
    var urlDraft by remember(cloudUrl) { mutableStateOf(cloudUrl) }

    val pageTitle = when (focusStem) {
        StemType.VOCALS -> "Vocal Separator"
        StemType.INSTRUMENTAL -> "Instrumental Separator"
        StemType.DRUMS -> "Drum Separator"
        StemType.BASS -> "Bass Separator"
        else -> "NAJM AI STUDIO"
    }

    NajmAmbientBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("ai_studio_screen"),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                NajmTopBar(
                    title = pageTitle,
                    subtitle = focusStem?.labelAr ?: "HTDemucs AI Stem Separation (Vocals • Instrumental • Drums • Bass • Other)",
                    onBack = onBack,
                )
            }

            if (focusStem == null) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(selected = false, onClick = { onNavigateStemDetail(NajmRoute.VocalSeparator) }, label = { Text("Vocals") })
                        }
                        item {
                            FilterChip(selected = false, onClick = { onNavigateStemDetail(NajmRoute.InstrumentalSeparator) }, label = { Text("Instrumental") })
                        }
                        item {
                            FilterChip(selected = false, onClick = { onNavigateStemDetail(NajmRoute.DrumSeparator) }, label = { Text("Drums") })
                        }
                        item {
                            FilterChip(selected = false, onClick = { onNavigateStemDetail(NajmRoute.BassSeparator) }, label = { Text("Bass") })
                        }
                    }
                }
            }

            // Hardware & Model Status Card (Honest diagnostics, no fake stems)
            item {
                GlassCard(
                    glowColor = if (capability.warningMessage == null) NajmSuccessGreen else NajmWarningAmber,
                    modifier = Modifier.fillMaxWidth().testTag("ai_capability_card"),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (capability.warningMessage == null) Icons.Default.AutoAwesome else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (capability.warningMessage == null) NajmSuccessGreen else NajmWarningAmber,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Engine Diagnostics (${capability.supportedAbi} • ${capability.totalRamMb} MB RAM)",
                            style = MaterialTheme.typography.titleMedium,
                            color = NajmMetallicSilver,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = capability.warningMessage ?: "HTDemucs ONNX model installed and hardware verified for offline stem separation.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NajmMutedSilver,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = onImportOnnxModel, modifier = Modifier.testTag("import_onnx_model_button")) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (capability.localModelInstalled) "Replace htdemucs_4s.onnx" else "Import htdemucs_4s.onnx Model")
                    }
                }
            }

            // Source Song Selection
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("1. Source Song", style = MaterialTheme.typography.titleMedium, color = NajmMetallicSilver)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = selectedTrack?.let { "${it.title} — ${it.artist}" } ?: "No song selected",
                        style = MaterialTheme.typography.bodyLarge,
                        color = NajmElectricBlue,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onPickSourceAudio) { Text("Pick Song File") }
                        if (selectedTrack != null) {
                            OutlinedButton(onClick = { onPlayOriginal(selectedTrack!!) }) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Text("Play Original")
                            }
                        }
                    }
                    if (tracks.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(tracks.take(10), key = { it.id }) { t ->
                                FilterChip(
                                    selected = selectedTrack?.id == t.id,
                                    onClick = { selectedTrack = t },
                                    label = { Text(t.title.take(18)) },
                                )
                            }
                        }
                    }
                }
            }

            // Processing Mode & Quality
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("2. Processing Mode & Quality", style = MaterialTheme.typography.titleMedium, color = NajmMetallicSilver)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StemProcessingMode.entries.forEach { mode ->
                            FilterChip(
                                selected = selectedMode == mode,
                                onClick = { selectedMode = mode },
                                label = { Text(mode.labelEn) },
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StemQuality.entries.forEach { q ->
                            FilterChip(
                                selected = selectedQuality == q,
                                onClick = { selectedQuality = q },
                                label = { Text(q.label) },
                            )
                        }
                    }

                    if (selectedMode == StemProcessingMode.CLOUD_BACKEND) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = urlDraft,
                            onValueChange = { urlDraft = it },
                            label = { Text("Cloud Demucs Server URL") },
                            placeholder = { Text("https://your-demucs-backend.example.com") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = cloudConsent,
                                onClick = { onUpdateCloudSettings(!cloudConsent, urlDraft) },
                                label = { Text(if (cloudConsent) "Upload Consent Granted" else "Grant Upload Consent") },
                            )
                            OutlinedButton(onClick = { onUpdateCloudSettings(cloudConsent, urlDraft) }) {
                                Text("Save URL")
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Button(
                        enabled = selectedTrack != null && !isSeparating,
                        onClick = { selectedTrack?.let { onStartSeparation(it, selectedMode, selectedQuality) } },
                        colors = ButtonDefaults.buttonColors(containerColor = NajmNeonViolet, contentColor = NajmObsidian),
                        modifier = Modifier.fillMaxWidth().testTag("start_stem_separation_button"),
                    ) {
                        Text(if (isSeparating) "Separating Stems..." else "Start AI Stem Separation")
                    }

                    if (isSeparating || statusMessage.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        if (isSeparating) {
                            LinearProgressIndicator(
                                progress = { progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = NajmElectricBlue,
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(statusMessage, style = MaterialTheme.typography.bodyMedium, color = NajmMutedSilver)
                    }
                }
            }

            // Separated Stem Results
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Separated Stems (${stemJobs.size})", style = MaterialTheme.typography.titleLarge, color = NajmMetallicSilver)
                    if (stemJobs.isNotEmpty()) {
                        OutlinedButton(onClick = onClearTempFiles) {
                            Text("Clear Temp")
                        }
                    }
                }
            }

            items(stemJobs, key = { it.id }) { job ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(job.sourceTitle, style = MaterialTheme.typography.titleMedium, color = NajmMetallicSilver)
                            Text(
                                "${job.mode.labelEn} • ${job.status.name} • ${job.statusMessage}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NajmMutedSilver,
                            )
                        }
                        IconButton(onClick = { onDeleteJob(job.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete job", tint = NajmCrimsonError)
                        }
                    }
                    if (job.stemPaths.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        val visibleStems = if (focusStem != null) {
                            job.stemPaths.keys.filter { it == focusStem || it == StemType.FULL_MIX }
                        } else {
                            job.stemPaths.keys.toList()
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(visibleStems) { stem ->
                                Button(
                                    onClick = { onPlayStem(job, stem) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (stem == StemType.FULL_MIX) NajmElectricBlue.copy(alpha = 0.22f) else NajmNeonViolet.copy(alpha = 0.24f),
                                        contentColor = NajmMetallicSilver,
                                    ),
                                ) {
                                    Icon(
                                        if (stem == StemType.FULL_MIX) Icons.Default.CompareArrows else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(stem.labelEn)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
