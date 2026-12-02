package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.AudioTrack
import com.example.domain.model.RepeatMode
import com.example.service.PlaybackUiState
import com.example.ui.components.AudioVisualizerBars
import com.example.ui.components.NajmAmbientBackground
import com.example.ui.components.NajmTopBar
import com.example.ui.components.formatDuration
import com.example.ui.theme.NajmCrimsonError
import com.example.ui.theme.NajmElectricBlue
import com.example.ui.theme.NajmMetallicSilver
import com.example.ui.theme.NajmMutedSilver
import com.example.ui.theme.NajmNeonViolet
import com.example.ui.theme.NajmObsidian
import com.example.ui.theme.NajmVioletGlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onToggleFavorite: (AudioTrack) -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onBack: () -> Unit,
) {
    val track = playbackState.currentTrack
    val context = LocalContext.current
    var dominantColor by remember { mutableStateOf(NajmNeonViolet) }
    var vibrantColor by remember { mutableStateOf(NajmElectricBlue) }

    LaunchedEffect(track?.artworkUri) {
        val artUri = track?.artworkUri
        if (artUri.isNullOrBlank()) {
            dominantColor = NajmNeonViolet
            vibrantColor = NajmElectricBlue
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(Uri.parse(artUri))?.use { stream ->
                        val bmp = BitmapFactory.decodeStream(stream)
                        if (bmp != null) {
                            val palette = Palette.from(bmp).generate()
                            dominantColor = Color(palette.getDominantColor(0xFF9D4EDD.toInt()))
                            vibrantColor = Color(palette.getVibrantColor(0xFF00E5FF.toInt()))
                        }
                    }
                }
            }
        }
    }

    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }

    val infinite = rememberInfiniteTransition(label = "cover_3d")
    val tiltAngle by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "tilt",
    )

    NajmAmbientBackground(
        accentPrimary = dominantColor,
        accentSecondary = vibrantColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 16.dp)
                .testTag("now_playing_screen"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            NajmTopBar(
                title = "Now Playing",
                subtitle = track?.album ?: "NAJM Studio Player",
                onBack = onBack,
                trailing = {
                    Row {
                        IconButton(onClick = onOpenEqualizer) {
                            Icon(Icons.Default.Equalizer, contentDescription = "Open Equalizer", tint = NajmElectricBlue)
                        }
                        IconButton(onClick = { showQueueSheet = true }) {
                            Icon(Icons.Default.QueueMusic, contentDescription = "Open Queue", tint = NajmMetallicSilver)
                        }
                    }
                },
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 3D Perspective Album Art
            Box(
                modifier = Modifier
                    .size(268.dp)
                    .graphicsLayer {
                        if (playbackState.isPlaying) {
                            rotationY = tiltAngle
                            rotationX = tiltAngle * 0.45f
                            cameraDistance = 12f * density
                        }
                    }
                    .clip(RoundedCornerShape(32.dp))
                    .border(
                        2.dp,
                        Brush.linearGradient(listOf(dominantColor, vibrantColor, NajmMetallicSilver.copy(alpha = 0.4f))),
                        RoundedCornerShape(32.dp),
                    ),
            ) {
                if (!track?.artworkUri.isNullOrBlank()) {
                    AsyncImage(
                        model = track!!.artworkUri,
                        contentDescription = "Album cover art",
                        contentScale = ContentScale.Crop,
                        error = painterResource(id = R.drawable.img_album_placeholder),
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_album_placeholder),
                        contentDescription = "Default NAJM cover art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            AudioVisualizerBars(
                bars = playbackState.visualizerBars,
                primaryColor = vibrantColor,
                secondaryColor = dominantColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .padding(horizontal = 28.dp),
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Metadata + Favorite
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track?.title ?: "Select a Track",
                        style = MaterialTheme.typography.headlineMedium,
                        color = NajmMetallicSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track?.artist ?: "NAJM MUSIC",
                        style = MaterialTheme.typography.bodyLarge,
                        color = NajmMutedSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (track != null) {
                    IconButton(onClick = { onToggleFavorite(track) }) {
                        Icon(
                            imageVector = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Toggle Favorite",
                            tint = if (track.isFavorite) NajmVioletGlow else NajmMutedSilver,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Interactive Seekbar
            val duration = playbackState.durationMs.coerceAtLeast(1L)
            val currentSliderPos = if (isScrubbing) scrubValue else (playbackState.positionMs.toFloat() / duration).coerceIn(0f, 1f)
            Slider(
                value = currentSliderPos,
                onValueChange = {
                    isScrubbing = true
                    scrubValue = it
                },
                onValueChangeFinished = {
                    isScrubbing = false
                    onSeekTo((scrubValue * duration).toLong())
                },
                colors = SliderDefaults.colors(
                    thumbColor = vibrantColor,
                    activeTrackColor = dominantColor,
                    inactiveTrackColor = NajmMetallicSilver.copy(alpha = 0.2f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(formatDuration(playbackState.positionMs), style = MaterialTheme.typography.labelMedium, color = NajmMutedSilver)
                Text(formatDuration(playbackState.durationMs), style = MaterialTheme.typography.labelMedium, color = NajmMutedSilver)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Main Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playbackState.shuffleEnabled) NajmElectricBlue else NajmMutedSilver,
                    )
                }
                IconButton(onClick = onSkipPrevious, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = NajmMetallicSilver, modifier = Modifier.size(34.dp))
                }
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(dominantColor, vibrantColor)))
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("now_playing_play_pause"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                        tint = NajmObsidian,
                        modifier = Modifier.size(38.dp),
                    )
                }
                IconButton(onClick = onSkipNext, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = NajmMetallicSilver, modifier = Modifier.size(34.dp))
                }
                IconButton(onClick = onCycleRepeat) {
                    Icon(
                        imageVector = if (playbackState.repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        contentDescription = "Repeat Mode",
                        tint = if (playbackState.repeatMode != RepeatMode.OFF) NajmElectricBlue else NajmMutedSilver,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Speed, Sleep Timer, Lyrics Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                TextButton(onClick = { showSpeedDialog = true }) {
                    Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${playbackState.playbackSpeed}x")
                }
                TextButton(onClick = { showSleepDialog = true }) {
                    Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    val rem = playbackState.sleepTimerRemainingSec
                    Text(if (rem == null) "Sleep" else "${rem / 60}m:${(rem % 60).toString().padStart(2, '0')}")
                }
                TextButton(onClick = onOpenLyrics) {
                    Icon(Icons.Default.Lyrics, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Lyrics")
                }
            }
        }
    }

    if (showSpeedDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Playback Speed") },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { sp ->
                        TextButton(onClick = {
                            onSetSpeed(sp)
                            showSpeedDialog = false
                        }) {
                            Text("${sp}x")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSpeedDialog = false }) { Text("Close") } },
        )
    }

    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = { Text("Sleep Timer") },
            text = {
                Column {
                    listOf(null to "Off", 15 to "15 Minutes", 30 to "30 Minutes", 45 to "45 Minutes", 60 to "60 Minutes").forEach { (mins, label) ->
                        TextButton(
                            onClick = {
                                onSetSleepTimer(mins)
                                showSleepDialog = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(label) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSleepDialog = false }) { Text("Close") } },
        )
    }

    if (showQueueSheet) {
        ModalBottomSheet(onDismissRequest = { showQueueSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Play Queue (${playbackState.queue.size})", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    itemsIndexed(playbackState.queue) { idx, qTrack ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onJumpToQueueIndex(idx)
                                    showQueueSheet = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    qTrack.title,
                                    color = if (idx == playbackState.currentIndex) NajmElectricBlue else NajmMetallicSilver,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(qTrack.artist, style = MaterialTheme.typography.bodyMedium, color = NajmMutedSilver)
                            }
                            IconButton(onClick = { onRemoveFromQueue(idx) }) {
                                Icon(Icons.Default.Close, contentDescription = "Remove from queue", tint = NajmCrimsonError)
                            }
                        }
                    }
                }
            }
        }
    }
}
