package com.example.ui.navigation

import kotlinx.serialization.Serializable

sealed interface NajmRoute {
    @Serializable data object Splash : NajmRoute
    @Serializable data object Home : NajmRoute
    @Serializable data object MusicLibrary : NajmRoute
    @Serializable data object Artists : NajmRoute
    @Serializable data object Albums : NajmRoute
    @Serializable data object Playlists : NajmRoute
    @Serializable data object Favorites : NajmRoute
    @Serializable data object OnlineMusic : NajmRoute
    @Serializable data object InternetRadio : NajmRoute
    @Serializable data object NowPlaying : NajmRoute
    @Serializable data object AiStudio : NajmRoute
    @Serializable data object VocalSeparator : NajmRoute
    @Serializable data object InstrumentalSeparator : NajmRoute
    @Serializable data object DrumSeparator : NajmRoute
    @Serializable data object BassSeparator : NajmRoute
    @Serializable data object DrumStudio : NajmRoute
    @Serializable data object BeatMaker : NajmRoute
    @Serializable data object Equalizer : NajmRoute
    @Serializable data object Lyrics : NajmRoute
    @Serializable data object Karaoke : NajmRoute
    @Serializable data object BluetoothSettings : NajmRoute
    @Serializable data object AudioSettings : NajmRoute
    @Serializable data object PrivacySecurity : NajmRoute
    @Serializable data object About : NajmRoute
}
