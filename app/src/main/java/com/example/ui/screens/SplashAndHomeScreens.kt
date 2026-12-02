package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AudioRouteState
import com.example.domain.model.AudioTrack
import com.example.ui.components.GlassCard
import com.example.ui.components.NajmAmbientBackground
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.navigation.NajmRoute
import com.example.ui.theme.NajmElectricBlue
import com.example.ui.theme.NajmMetallicSilver
import com.example.ui.theme.NajmMutedSilver
import com.example.ui.theme.NajmNeonViolet
import com.example.ui.theme.NajmObsidian
import com.example.ui.theme.NajmVioletGlow
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit,
) {
    LaunchedEffect(Unit) {
        delay(1600L)
        onFinished()
    }

    val pulse = rememberInfiniteTransition(label = "splash_pulse")
    val ringScale by pulse.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "ring_scale",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NajmObsidian)
            .clickable(onClick = onFinished)
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_splash_nebula),
            contentDescription = "NAJM MUSIC ambient backdrop",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.62f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            NajmObsidian.copy(alpha = 0.45f),
                            NajmObsidian.copy(alpha = 0.85f),
                        ),
                    ),
                ),
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(164.dp)
                    .scale(ringScale)
                    .clip(CircleShape)
                    .border(
                        2.dp,
                        Brush.sweepGradient(listOf(NajmNeonViolet, NajmElectricBlue, NajmMetallicSilver, NajmNeonViolet)),
                        CircleShape,
                    )
                    .padding(10.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_najm_foreground),
                    contentDescription = "NAJM MUSIC Star Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayLarge,
                color = NajmMetallicSilver,
            )
            Text(
                text = stringResource(R.string.app_name_ar),
                style = MaterialTheme.typography.headlineMedium,
                color = NajmElectricBlue,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "AI Audio Studio • Stem Separation • Drum Lab • Karaoke",
                style = MaterialTheme.typography.bodyMedium,
                color = NajmMutedSilver,
            )
        }
    }
}

private data class QuickHubItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val route: NajmRoute,
    val tag: String,
)

@Composable
fun HomeScreen(
    tracks: List<AudioTrack>,
    recentTracks: List<AudioTrack>,
    mostPlayed: List<AudioTrack>,
    currentTrack: AudioTrack?,
    routeState: AudioRouteState,
    hasLastTrack: Boolean,
    onResumeLastTrack: () -> Unit,
    onPlayTrack: (AudioTrack, List<AudioTrack>) -> Unit,
    onToggleFavorite: (AudioTrack) -> Unit,
    onNavigate: (NajmRoute) -> Unit,
) {
    val studioHubs = listOf(
        QuickHubItem("NAJM AI Studio", "Demucs Stems", Icons.Default.AutoAwesome, NajmNeonViolet, NajmRoute.AiStudio, "hub_ai_studio"),
        QuickHubItem("Drum Studio", "9 Pads + 6 Kits", Icons.Default.MusicNote, NajmElectricBlue, NajmRoute.DrumStudio, "hub_drum_studio"),
        QuickHubItem("Beat Maker", "16-Step BPM", Icons.Default.GraphicEq, NajmVioletGlow, NajmRoute.BeatMaker, "hub_beat_maker"),
        QuickHubItem("Equalizer", "10-Band DSP", Icons.Default.Equalizer, NajmElectricBlue, NajmRoute.Equalizer, "hub_equalizer"),
        QuickHubItem("Karaoke Mode", "Vocal + Mix", Icons.Default.Mic, NajmNeonViolet, NajmRoute.Karaoke, "hub_karaoke"),
        QuickHubItem("Internet Radio", "Live Streams", Icons.Default.Radio, NajmElectricBlue, NajmRoute.InternetRadio, "hub_radio"),
    )

    val libraryHubs = listOf(
        QuickHubItem("All Songs", "${tracks.size} tracks", Icons.Default.LibraryMusic, NajmElectricBlue, NajmRoute.MusicLibrary, "nav_library"),
        QuickHubItem("Artists", "Browse", Icons.Default.Person, NajmNeonViolet, NajmRoute.Artists, "nav_artists"),
        QuickHubItem("Albums", "Covers", Icons.Default.Album, NajmElectricBlue, NajmRoute.Albums, "nav_albums"),
        QuickHubItem("Playlists", "Mixes", Icons.Default.PlaylistPlay, NajmNeonViolet, NajmRoute.Playlists, "nav_playlists"),
        QuickHubItem("Favorites", "Liked", Icons.Default.Favorite, NajmVioletGlow, NajmRoute.Favorites, "nav_favorites"),
        QuickHubItem("Online Music", "URLs", Icons.Default.Public, NajmElectricBlue, NajmRoute.OnlineMusic, "nav_online"),
        QuickHubItem("Lyrics", "LRC Sync", Icons.Default.Lyrics, NajmNeonViolet, NajmRoute.Lyrics, "nav_lyrics"),
        QuickHubItem("Bluetooth", routeState.activeRouteName, Icons.Default.BluetoothAudio, NajmElectricBlue, NajmRoute.BluetoothSettings, "nav_bluetooth"),
        QuickHubItem("Audio DSP", "Quality", Icons.Default.Tune, NajmNeonViolet, NajmRoute.AudioSettings, "nav_audio_settings"),
        QuickHubItem("Security", "Lock & Vault", Icons.Default.Lock, NajmElectricBlue, NajmRoute.PrivacySecurity, "nav_privacy"),
        QuickHubItem("About", "NAJM v1.0", Icons.Default.Info, NajmMetallicSilver, NajmRoute.About, "nav_about"),
    )

    NajmAmbientBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_screen"),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "NAJM MUSIC",
                            style = MaterialTheme.typography.headlineMedium,
                            color = NajmMetallicSilver,
                        )
                        Text(
                            text = "نجم ميوزيك • استوديو الصوت المتكامل",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NajmElectricBlue,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(NajmElectricBlue.copy(alpha = 0.14f))
                                .border(1.dp, NajmElectricBlue.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .clickable { onNavigate(NajmRoute.BluetoothSettings) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.BluetoothAudio,
                                    contentDescription = "Audio output route",
                                    tint = NajmElectricBlue,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (routeState.isBluetoothConnected) "BT" else "OUT",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NajmMetallicSilver,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(NajmNeonViolet.copy(alpha = 0.16f))
                                .border(1.dp, NajmNeonViolet.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .clickable { onNavigate(NajmRoute.PrivacySecurity) }
                                .padding(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings & Privacy",
                                tint = NajmMetallicSilver,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(
                            1.dp,
                            Brush.linearGradient(listOf(NajmNeonViolet.copy(alpha = 0.6f), NajmElectricBlue.copy(alpha = 0.5f))),
                            RoundedCornerShape(24.dp),
                        )
                        .clickable { onNavigate(NajmRoute.AiStudio) },
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_hero),
                        contentDescription = "NAJM AI Studio Hero",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        NajmObsidian.copy(alpha = 0.92f),
                                        NajmObsidian.copy(alpha = 0.45f),
                                    ),
                                ),
                            )
                            .padding(18.dp),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Column {
                                Text(
                                    text = "NAJM AI STUDIO",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NajmElectricBlue,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Separate Vocals, Drums, Bass & Instrumental",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = NajmMetallicSilver,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = { onNavigate(NajmRoute.AiStudio) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NajmNeonViolet,
                                        contentColor = NajmObsidian,
                                    ),
                                    modifier = Modifier.testTag("hero_open_ai_studio"),
                                ) {
                                    Text("Open Studio", fontWeight = FontWeight.Bold)
                                }
                                if (hasLastTrack) {
                                    Button(
                                        onClick = onResumeLastTrack,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NajmElectricBlue.copy(alpha = 0.2f),
                                            contentColor = NajmElectricBlue,
                                        ),
                                        modifier = Modifier.testTag("hero_resume_button"),
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Resume")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Creative Audio Studios",
                    style = MaterialTheme.typography.titleLarge,
                    color = NajmMetallicSilver,
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(studioHubs) { item ->
                        GlassCard(
                            glowColor = item.accent,
                            onClick = { onNavigate(item.route) },
                            modifier = Modifier
                                .width(152.dp)
                                .testTag(item.tag),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(item.accent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(item.icon, contentDescription = item.title, tint = item.accent)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = NajmMetallicSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = NajmMutedSilver,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Library & System Controls",
                    style = MaterialTheme.typography.titleLarge,
                    color = NajmMetallicSilver,
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(libraryHubs) { item ->
                        GlassCard(
                            glowColor = item.accent,
                            cornerRadius = 16.dp,
                            onClick = { onNavigate(item.route) },
                            modifier = Modifier
                                .width(126.dp)
                                .testTag(item.tag),
                        ) {
                            Icon(item.icon, contentDescription = item.title, tint = item.accent, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = NajmMetallicSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = NajmMutedSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (mostPlayed.isNotEmpty()) {
                item {
                    Text(
                        text = "Most Played",
                        style = MaterialTheme.typography.titleLarge,
                        color = NajmMetallicSilver,
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(mostPlayed.take(8), key = { it.id }) { track ->
                            GlassCard(
                                onClick = { onPlayTrack(track, mostPlayed) },
                                modifier = Modifier.width(156.dp),
                            ) {
                                TrackArtwork(artworkUri = track.artworkUri, size = 124.dp, cornerRadius = 16.dp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NajmMetallicSilver,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${track.playCount} plays • ${track.artist}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NajmMutedSilver,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (recentTracks.isEmpty()) "Offline Music Library" else "Recently Added",
                        style = MaterialTheme.typography.titleLarge,
                        color = NajmMetallicSilver,
                    )
                    Text(
                        text = "See All",
                        style = MaterialTheme.typography.labelMedium,
                        color = NajmElectricBlue,
                        modifier = Modifier
                            .clickable { onNavigate(NajmRoute.MusicLibrary) }
                            .padding(8.dp),
                    )
                }
            }

            if (recentTracks.isEmpty()) {
                item {
                    GlassCard(
                        onClick = { onNavigate(NajmRoute.MusicLibrary) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No local audio files loaded yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = NajmMetallicSilver,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Open Music Library to grant audio access or import MP3, FLAC, WAV, AAC, M4A, OGG, or OPUS files via Storage Access Framework.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NajmMutedSilver,
                        )
                    }
                }
            } else {
                items(recentTracks.take(8), key = { it.id }) { track ->
                    TrackRowItem(
                        track = track,
                        isPlaying = currentTrack?.id == track.id,
                        onClick = { onPlayTrack(track, recentTracks) },
                        onToggleFavorite = { onToggleFavorite(track) },
                    )
                }
            }
        }
    }
}
