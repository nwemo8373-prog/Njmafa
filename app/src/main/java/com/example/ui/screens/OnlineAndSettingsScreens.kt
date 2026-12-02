package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.audio.AudioRouteState
import com.example.audio.NetworkStatus
import com.example.data.local.prefs.UserSettings
import com.example.domain.model.RadioStation
import com.example.ui.components.GlassCard
import com.example.ui.components.NajmAmbientBackground
import com.example.ui.components.NajmTopBar
import com.example.ui.theme.NajmCrimsonError
import com.example.ui.theme.NajmElectricBlue
import com.example.ui.theme.NajmMetallicSilver
import com.example.ui.theme.NajmMutedSilver
import com.example.ui.theme.NajmNeonViolet
import com.example.ui.theme.NajmObsidian
import com.example.ui.theme.NajmSuccessGreen
import com.example.ui.theme.NajmVioletGlow
import com.example.ui.theme.NajmWarningAmber

@Composable
fun OnlineMusicScreen(
    stations: List<RadioStation>,
    networkStatus: NetworkStatus,
    streamBitrateKbps: Int,
    onAddCustomStream: (String, String) -> Unit,
    onPlayStation: (RadioStation) -> Unit,
    onSetBitrate: (Int) -> Unit,
    onDeleteStation: (RadioStation) -> Unit,
    onBack: () -> Unit,
) {
    var streamName by remember { mutableStateOf("") }
    var streamUrl by remember { mutableStateOf("") }
    val customStations = stations.filter { it.isCustom }

    NajmAmbientBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("online_music_screen"),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                NajmTopBar(
                    title = "Online Music Streams",
                    subtitle = if (networkStatus.isOnline) "Online • Auto-Reconnect Enabled" else "Offline • Local Library Unaffected",
                    onBack = onBack,
                    trailing = {
                        Icon(
                            imageVector = if (networkStatus.isOnline) Icons.Default.Wifi else Icons.Default.WifiOff,
                            contentDescription = "Network state",
                            tint = if (networkStatus.isOnline) NajmSuccessGreen else NajmWarningAmber,
                        )
                    },
                )
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Play Direct Audio Stream URL", style = MaterialTheme.typography.titleMedium, color = NajmMetallicSilver)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = streamName,
                        onValueChange = { streamName = it },
                        label = { Text("Stream Name (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = streamUrl,
                        onValueChange = { streamUrl = it },
                        label = { Text("Audio URL (MP3 / AAC / M3U8 / Icecast)") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(96, 128, 192, 320).forEach { kbps ->
                            FilterChip(
                                selected = streamBitrateKbps == kbps,
                                onClick = { onSetBitrate(kbps) },
                                label = { Text("${kbps}k") },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        enabled = streamUrl.isNotBlank(),
                        onClick = {
                            onAddCustomStream(streamName, streamUrl)
                            streamName = ""
                            streamUrl = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Save & Stream Live")
                    }
                }
            }

            item {
                Text("Saved Direct Streams (${customStations.size})", style = MaterialTheme.typography.titleLarge, color = NajmMetallicSilver)
            }

            items(customStations, key = { it.id }) { st ->
                GlassCard(onClick = { onPlayStation(st) }, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(st.name, style = MaterialTheme.typography.titleMedium, color = NajmMetallicSilver)
                            Text(st.streamUrl, style = MaterialTheme.typography.bodyMedium, color = NajmMutedSilver)
                        }
                        IconButton(onClick = { onPlayStation(st) }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play stream", tint = NajmElectricBlue)
                        }
                        IconButton(onClick = { onDeleteStation(st) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete stream", tint = NajmCrimsonError)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InternetRadioScreen(
    stations: List<RadioStation>,
    networkStatus: NetworkStatus,
    onPlayStation: (RadioStation) -> Unit,
    onToggleFavorite: (RadioStation) -> Unit,
    onBack: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var favOnly by remember { mutableStateOf(false) }

    val visible = stations.filter { st ->
        (!favOnly || st.isFavorite) &&
            (query.isBlank() || st.name.contains(query, true) || st.genre.contains(query, true))
    }

    NajmAmbientBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("internet_radio_screen"),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                NajmTopBar(
                    title = "Internet Radio",
                    subtitle = if (networkStatus.isOnline) "${visible.size} legal live stations" else "Offline — Reconnect to stream",
                    onBack = onBack,
                )
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("Search radio stations or genres...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                FilterChip(
                    selected = favOnly,
                    onClick = { favOnly = !favOnly },
                    label = { Text("Favorites Only") },
                )
            }
            items(visible, key = { it.id }) { station ->
                GlassCard(onClick = { onPlayStation(station) }, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Radio, contentDescription = null, tint = NajmElectricBlue)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(station.name, style = MaterialTheme.typography.titleMedium, color = NajmMetallicSilver)
                            Text(
                                "${station.genre} • ${station.country} • ${station.bitrateKbps} kbps",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NajmMutedSilver,
                            )
                        }
                        IconButton(onClick = { onToggleFavorite(station) }) {
                            Icon(
                                if (station.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorite station",
                                tint = if (station.isFavorite) NajmVioletGlow else NajmMutedSilver,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BluetoothSettingsScreen(
    routeState: AudioRouteState,
    settings: UserSettings,
    onRefreshDevices: () -> Unit,
    onRequestBtPermission: () -> Unit,
    onUpdateSettings: (Boolean, Boolean, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    NajmAmbientBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("bluetooth_settings_screen"),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                NajmTopBar(
                    title = "Bluetooth Audio",
                    subtitle = "Active Output: ${routeState.activeRouteName}",
                    onBack = onBack,
                    trailing = {
                        IconButton(onClick = onRefreshDevices) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh audio devices", tint = NajmElectricBlue)
                        }
                    },
                )
            }

            item {
                GlassCard(glowColor = NajmElectricBlue, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.BluetoothAudio, contentDescription = null, tint = NajmElectricBlue)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("AVRCP & Car Display Ready", style = MaterialTheme.typography.titleMedium, color = NajmMetallicSilver)
                            Text(
                                "Media3 MediaSession broadcasts song title, artist, album, and hardware play/next/prev controls to TWS earbuds, headphones, speakers, and car units.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NajmMutedSilver,
                            )
                        }
                    }
                    if (!routeState.hasBluetoothConnectPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = onRequestBtPermission) {
                            Text("Allow Paired Device Names (Optional)")
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Auto-Pause on Headset Disconnect", color = NajmMetallicSilver)
                        Switch(
                            checked = settings.autoPauseOnBtDisconnect,
                            onCheckedChange = {
                                onUpdateSettings(it, settings.autoResumeOnBtConnect, settings.bluetoothHighResPreferred)
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Auto-Resume on Bluetooth Connect", color = NajmMetallicSilver)
                        Switch(
                            checked = settings.autoResumeOnBtConnect,
                            onCheckedChange = {
                                onUpdateSettings(settings.autoPauseOnBtDisconnect, it, settings.bluetoothHighResPreferred)
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Prefer High-Resolution Output", color = NajmMetallicSilver)
                        Switch(
                            checked = settings.bluetoothHighResPreferred,
                            onCheckedChange = {
                                onUpdateSettings(settings.autoPauseOnBtDisconnect, settings.autoResumeOnBtConnect, it)
                            },
                        )
                    }
                }
            }

            item {
                Text("Detected Audio Devices (${routeState.connectedDevices.size})", style = MaterialTheme.typography.titleLarge, color = NajmMetallicSilver)
            }

            if (routeState.connectedDevices.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No Bluetooth audio device currently connected. Pair a headset or car unit in Android Bluetooth settings.", color = NajmMutedSilver)
                    }
                }
            } else {
                items(routeState.connectedDevices, key = { it.id + it.name }) { dev ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(dev.name, style = MaterialTheme.typography.titleMedium, color = NajmMetallicSilver)
                        Text(
                            "${dev.deviceType} • ${if (dev.isConnected) "Connected" else "Paired"}${if (dev.supportsHighRes) " • 48kHz+" else ""}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (dev.isConnected) NajmSuccessGreen else NajmMutedSilver,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AudioSettingsScreen(
    settings: UserSettings,
    playbackSpeed: Float,
    onSetSpeed: (Float) -> Unit,
    onSetStreamBitrate: (Int) -> Unit,
    onOpenEqualizer: () -> Unit,
    onBack: () -> Unit,
) {
    NajmAmbientBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("audio_settings_screen"),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                NajmTopBar(title = "Audio Settings", subtitle = "Playback engine & output quality", onBack = onBack)
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Default Playback Speed: ${"%.2f".format(playbackSpeed)}x", color = NajmMetallicSilver)
                    Slider(
                        value = playbackSpeed,
                        onValueChange = onSetSpeed,
                        valueRange = 0.5f..2.0f,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Preferred Stream Bitrate: ${settings.streamBitrateKbps} kbps", color = NajmMetallicSilver)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(96, 128, 192, 320).forEach { kbps ->
                            FilterChip(
                                selected = settings.streamBitrateKbps == kbps,
                                onClick = { onSetStreamBitrate(kbps) },
                                label = { Text("${kbps}k") },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = onOpenEqualizer, modifier = Modifier.fillMaxWidth()) {
                        Text("Open Equalizer & DSP Console")
                    }
                }
            }
        }
    }
}

@Composable
fun PrivacySecurityScreen(
    settings: UserSettings,
    isPinConfigured: Boolean,
    isBiometricAvailable: Boolean,
    isKeystoreBacked: Boolean,
    hasAudioPerm: Boolean,
    hasMicPerm: Boolean,
    onSavePin: (String) -> Unit,
    onUpdateSecurity: (Boolean, Boolean, Boolean) -> Unit,
    onUpdateCloudConsent: (Boolean, String) -> Unit,
    onClearTempFiles: () -> Unit,
    onBack: () -> Unit,
) {
    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    val context = LocalContext.current

    NajmAmbientBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("privacy_security_screen"),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                NajmTopBar(
                    title = "Privacy & Security",
                    subtitle = if (isKeystoreBacked) "Android Keystore AES-256 Protected" else "Local Vault",
                    onBack = onBack,
                )
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Require App Lock on Launch", color = NajmMetallicSilver)
                        Switch(
                            checked = settings.appLockEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !isPinConfigured) {
                                    showPinDialog = true
                                } else {
                                    onUpdateSecurity(enabled, settings.biometricEnabled, settings.hideNotificationMetadata)
                                }
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Fingerprint / Biometric Unlock", color = NajmMetallicSilver)
                        Switch(
                            enabled = isBiometricAvailable,
                            checked = settings.biometricEnabled,
                            onCheckedChange = {
                                onUpdateSecurity(settings.appLockEnabled, it, settings.hideNotificationMetadata)
                            },
                        )
                    }
                    OutlinedButton(onClick = { showPinDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Lock, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isPinConfigured) "Change Security PIN" else "Set Security PIN")
                    }
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hide Track Data on Lock Screen", color = NajmMetallicSilver)
                            Text("Masks song title and artist in notifications.", style = MaterialTheme.typography.bodyMedium, color = NajmMutedSilver)
                        }
                        Switch(
                            checked = settings.hideNotificationMetadata,
                            onCheckedChange = {
                                onUpdateSecurity(settings.appLockEnabled, settings.biometricEnabled, it)
                            },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Allow Cloud AI Stem Upload", color = NajmMetallicSilver)
                            Text("Audio stays 100% offline unless enabled.", style = MaterialTheme.typography.bodyMedium, color = NajmMutedSilver)
                        }
                        Switch(
                            checked = settings.cloudUploadConsent,
                            onCheckedChange = {
                                onUpdateCloudConsent(it, settings.cloudBackendUrl)
                            },
                        )
                    }
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Permissions & Storage Cleanup", style = MaterialTheme.typography.titleMedium, color = NajmMetallicSilver)
                    Spacer(Modifier.height(6.dp))
                    Text("Audio Library Permission: ${if (hasAudioPerm) "Granted" else "Not Granted"}", color = NajmMutedSilver)
                    Text("Karaoke Microphone Permission: ${if (hasMicPerm) "Granted" else "Not Granted"}", color = NajmMutedSilver)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            context.startActivity(intent)
                        }) { Text("App Permissions") }
                        Button(onClick = onClearTempFiles) { Text("Clear Temp Cache") }
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Configure 4+ Digit PIN") },
            text = {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.all(Char::isDigit)) pinInput = it },
                    label = { Text("Enter PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    enabled = pinInput.length >= 4,
                    onClick = {
                        onSavePin(pinInput)
                        onUpdateSecurity(true, settings.biometricEnabled, settings.hideNotificationMetadata)
                        pinInput = ""
                        showPinDialog = false
                    },
                ) { Text("Save PIN") }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun AboutScreen(
    isFirebaseInitialized: Boolean,
    onBack: () -> Unit,
) {
    NajmAmbientBackground {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("about_screen"),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                NajmTopBar(title = "About NAJM MUSIC", subtitle = "نجم ميوزيك • v1.0.0", onBack = onBack)
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("NAJM MUSIC — AI Premium Music Player & Audio Studio", style = MaterialTheme.typography.titleLarge, color = NajmMetallicSilver)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Built natively with Kotlin, Jetpack Compose, Media3 ExoPlayer, Room, DataStore, Android Keystore, SoundPool DSP, and ONNX Runtime Demucs integration.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NajmMutedSilver,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Offline-first: No account or internet connection required to play local music, edit playlists, use Equalizer DSP, or compose beats.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NajmElectricBlue,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Optional Firebase Status: ${if (isFirebaseInitialized) "Configured" else "Disabled (google-services.json not present — local mode active)"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = NajmMutedSilver,
                    )
                }
            }
        }
    }
}

@Composable
fun AppLockGateScreen(
    biometricEnabled: Boolean,
    onRequestBiometric: () -> Unit,
    onVerifyPin: (String) -> Boolean,
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    NajmAmbientBackground {
        Column(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = NajmElectricBlue)
            Spacer(Modifier.height(12.dp))
            Text("NAJM MUSIC Locked", style = MaterialTheme.typography.headlineMedium, color = NajmMetallicSilver)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = {
                    if (it.all(Char::isDigit)) {
                        pin = it
                        error = false
                    }
                },
                label = { Text("Enter Security PIN") },
                visualTransformation = PasswordVisualTransformation(),
                isError = error,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (error) {
                Text("Incorrect PIN", color = NajmCrimsonError, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { if (!onVerifyPin(pin)) error = true },
                colors = ButtonDefaults.buttonColors(containerColor = NajmNeonViolet, contentColor = NajmObsidian),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Unlock with PIN") }
            if (biometricEnabled) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onRequestBiometric, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Fingerprint, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Use Fingerprint")
                }
            }
        }
    }
}
