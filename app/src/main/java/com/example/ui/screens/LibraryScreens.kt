package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AlbumSummary
import com.example.domain.model.ArtistSummary
import com.example.domain.model.AudioTrack
import com.example.domain.model.FolderSummary
import com.example.domain.model.PlaylistSummary
import com.example.ui.components.GlassCard
import com.example.ui.components.NajmAmbientBackground
import com.example.ui.components.NajmTopBar
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.NajmCrimsonError
import com.example.ui.theme.NajmElectricBlue
import com.example.ui.theme.NajmMetallicSilver
import com.example.ui.theme.NajmMutedSilver
import com.example.ui.theme.NajmNeonViolet
import com.example.ui.theme.NajmObsidian

enum class LibraryTab(val label: String) {
    ALL("All Songs"),
    RECENT("Recent"),
    MOST_PLAYED("Most Played"),
    FOLDERS("Folders"),
}

@Composable
fun MusicLibraryScreen(
    tracks: List<AudioTrack>,
    recentTracks: List<AudioTrack>,
    mostPlayedTracks: List<AudioTrack>,
    folders: List<FolderSummary>,
    currentTrack: AudioTrack?,
    searchQuery: String,
    hasPermission: Boolean,
    playlists: List<PlaylistSummary>,
    onSearchChange: (String) -> Unit,
    onRequestPermission: () -> Unit,
    onImportSafAudio: () -> Unit,
    onPlayTrack: (AudioTrack, List<AudioTrack>) -> Unit,
    onToggleFavorite: (AudioTrack) -> Unit,
    onAddToPlaylist: (Long, String) -> Unit,
    onBack: () -> Unit,
) {
    var selectedTab by remember { mutableStateOf(LibraryTab.ALL) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var trackForPlaylist by remember { mutableStateOf<AudioTrack?>(null) }

    val displayed = when (selectedTab) {
        LibraryTab.ALL -> tracks
        LibraryTab.RECENT -> recentTracks
        LibraryTab.MOST_PLAYED -> mostPlayedTracks
        LibraryTab.FOLDERS -> if (selectedFolder == null) emptyList() else tracks.filter { it.folderName == selectedFolder }
    }

    NajmAmbientBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            NajmTopBar(
                title = "Music Library",
                subtitle = "${tracks.size} offline songs • MP3/WAV/FLAC/AAC/M4A/OGG/OPUS",
                onBack = onBack,
                trailing = {
                    IconButton(onClick = onImportSafAudio, modifier = Modifier.testTag("import_saf_button")) {
                        Icon(Icons.Default.FolderOpen, contentDescription = "Import audio file", tint = NajmElectricBlue)
                    }
                },
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Search songs, artists, albums...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("library_search_input"),
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(LibraryTab.entries) { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = {
                            selectedTab = tab
                            selectedFolder = null
                        },
                        label = { Text(tab.label) },
                    )
                }
            }

            if (!hasPermission) {
                GlassCard(
                    glowColor = NajmElectricBlue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Text("Audio Storage Permission Needed", style = MaterialTheme.typography.titleMedium, color = NajmMetallicSilver)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Grant audio permission to scan device music automatically, or pick files directly with zero storage permissions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NajmMutedSilver,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onRequestPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = NajmNeonViolet, contentColor = NajmObsidian),
                            modifier = Modifier.testTag("grant_audio_permission_button"),
                        ) {
                            Text("Grant Access")
                        }
                        OutlinedButton(onClick = onImportSafAudio) {
                            Text("Pick Audio File")
                        }
                    }
                }
            }

            if (selectedTab == LibraryTab.FOLDERS && selectedFolder == null) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(folders) { folder ->
                        GlassCard(
                            onClick = { selectedFolder = folder.name },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Folder, contentDescription = null, tint = NajmElectricBlue)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(folder.name, style = MaterialTheme.typography.titleMedium, color = NajmMetallicSilver)
                                    Text("${folder.trackCount} files", style = MaterialTheme.typography.bodyMedium, color = NajmMutedSilver)
                                }
                            }
                        }
                    }
                }
            } else if (displayed.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                        .testTag("empty_library_state"),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = NajmNeonViolet, modifier = Modifier.size(56.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No tracks found", style = MaterialTheme.typography.titleLarge, color = NajmMetallicSilver)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Import MP3, FLAC, WAV, AAC, M4A, OGG, or OPUS files using the folder button.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NajmMutedSilver,
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = onImportSafAudio) {
                        Text("Import Audio via SAF")
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { onPlayTrack(displayed.first(), displayed) },
                        colors = ButtonDefaults.buttonColors(containerColor = NajmNeonViolet, contentColor = NajmObsidian),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Play All")
                    }
                    OutlinedButton(onClick = {
                        val shuffled = displayed.shuffled()
                        onPlayTrack(shuffled.first(), shuffled)
                    }) {
                        Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Shuffle")
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(12.dp, 4.dp, 12.dp, 120.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(displayed, key = { it.id }) { track ->
                        TrackRowItem(
                            track = track,
                            isPlaying = currentTrack?.id == track.id,
                            onClick = { onPlayTrack(track, displayed) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            modifier = Modifier.clickable { onPlayTrack(track, displayed) },
                        )
                        if (playlists.isNotEmpty()) {
                            Text(
                                text = "+ Add \"${track.title}\" to playlist",
                                style = MaterialTheme.typography.labelSmall,
                                color = NajmElectricBlue,
                                modifier = Modifier
                                    .padding(start = 74.dp, bottom = 6.dp)
                                    .clickable { trackForPlaylist = track },
                            )
                        }
                    }
                }
            }
        }
    }

    if (trackForPlaylist != null) {
        val target = trackForPlaylist!!
        AlertDialog(
            onDismissRequest = { trackForPlaylist = null },
            title = { Text("Add to Playlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    playlists.forEach { pl ->
                        TextButton(
                            onClick = {
                                onAddToPlaylist(pl.id, target.id)
                                trackForPlaylist = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("${pl.name} (${pl.trackCount} tracks)")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { trackForPlaylist = null }) { Text("Close") }
            },
        )
    }
}

@Composable
fun ArtistsScreen(
    artists: List<ArtistSummary>,
    tracks: List<AudioTrack>,
    onPlayTracks: (AudioTrack, List<AudioTrack>) -> Unit,
    onBack: () -> Unit,
) {
    NajmAmbientBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            NajmTopBar(title = "Artists", subtitle = "${artists.size} artists", onBack = onBack)
            if (artists.isEmpty()) {
                EmptySimpleNotice("No artists available in library yet.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(artists, key = { it.name }) { artist ->
                        GlassCard(
                            onClick = {
                                val list = tracks.filter { it.artist == artist.name }
                                if (list.isNotEmpty()) onPlayTracks(list.first(), list)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TrackArtwork(artworkUri = artist.artworkUri, size = 54.dp, cornerRadius = 27.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(artist.name, style = MaterialTheme.typography.titleMedium, color = NajmMetallicSilver)
                                    Text(
                                        "${artist.trackCount} songs • ${artist.albumCount} albums",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NajmMutedSilver,
                                    )
                                }
                                Icon(Icons.Default.PlayArrow, contentDescription = "Play artist", tint = NajmElectricBlue)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AlbumsScreen(
    albums: List<AlbumSummary>,
    tracks: List<AudioTrack>,
    onPlayTracks: (AudioTrack, List<AudioTrack>) -> Unit,
    onBack: () -> Unit,
) {
    NajmAmbientBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            NajmTopBar(title = "Albums", subtitle = "${albums.size} albums", onBack = onBack)
            if (albums.isEmpty()) {
                EmptySimpleNotice("No albums available in library yet.")
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(156.dp),
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(albums, key = { it.name }) { album ->
                        GlassCard(
                            onClick = {
                                val list = tracks.filter { it.album == album.name }
                                if (list.isNotEmpty()) onPlayTracks(list.first(), list)
                            },
                        ) {
                            TrackArtwork(artworkUri = album.artworkUri, size = 128.dp, cornerRadius = 16.dp)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                album.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = NajmMetallicSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${album.artist} • ${album.trackCount} tracks",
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
    }
}

@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistSummary>,
    onCreatePlaylist: (String) -> Unit,
    onPlayPlaylist: (PlaylistSummary) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onBack: () -> Unit,
) {
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    NajmAmbientBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            NajmTopBar(
                title = "Playlists",
                subtitle = "${playlists.size} custom mixes",
                onBack = onBack,
                trailing = {
                    IconButton(onClick = { showCreate = true }, modifier = Modifier.testTag("create_playlist_button")) {
                        Icon(Icons.Default.Add, contentDescription = "Create playlist", tint = NajmElectricBlue)
                    }
                },
            )
            if (playlists.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("No playlists created yet", style = MaterialTheme.typography.titleLarge, color = NajmMetallicSilver)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { showCreate = true }) {
                        Text("Create First Playlist")
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(playlists, key = { it.id }) { pl ->
                        GlassCard(
                            onClick = { onPlayPlaylist(pl) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.name, style = MaterialTheme.typography.titleMedium, color = NajmMetallicSilver)
                                    Text("${pl.trackCount} songs", style = MaterialTheme.typography.bodyMedium, color = NajmMutedSilver)
                                }
                                IconButton(onClick = { onPlayPlaylist(pl) }) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Play playlist", tint = NajmElectricBlue)
                                }
                                IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete playlist", tint = NajmCrimsonError)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("New Playlist") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier.testTag("playlist_name_input"),
                )
            },
            confirmButton = {
                Button(onClick = {
                    onCreatePlaylist(newName)
                    newName = ""
                    showCreate = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun FavoritesScreen(
    favorites: List<AudioTrack>,
    currentTrack: AudioTrack?,
    onPlayTrack: (AudioTrack, List<AudioTrack>) -> Unit,
    onToggleFavorite: (AudioTrack) -> Unit,
    onBack: () -> Unit,
) {
    NajmAmbientBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            NajmTopBar(title = "Favorites", subtitle = "${favorites.size} liked tracks", onBack = onBack)
            if (favorites.isEmpty()) {
                EmptySimpleNotice("Tap the heart icon on any song to save it to Favorites.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(favorites, key = { it.id }) { track ->
                        TrackRowItem(
                            track = track,
                            isPlaying = currentTrack?.id == track.id,
                            onClick = { onPlayTrack(track, favorites) },
                            onToggleFavorite = { onToggleFavorite(track) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptySimpleNotice(message: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, style = MaterialTheme.typography.bodyLarge, color = NajmMutedSilver)
    }
}
