package com.example.data.local

import com.example.data.local.db.RadioStationEntity

object RadioStationCatalog {
    val defaultStations = listOf(
        RadioStationEntity(
            id = "somafm_groovesalad",
            name = "SomaFM Groove Salad",
            genre = "Ambient / Downtempo",
            streamUrl = "https://ice1.somafm.com/groovesalad-128-mp3",
            country = "USA",
            bitrateKbps = 128,
            isFavorite = true,
        ),
        RadioStationEntity(
            id = "somafm_spacestation",
            name = "SomaFM Space Station",
            genre = "Electronic / Space",
            streamUrl = "https://ice1.somafm.com/spacestation-128-mp3",
            country = "USA",
            bitrateKbps = 128,
        ),
        RadioStationEntity(
            id = "somafm_defcon",
            name = "SomaFM DEF CON Radio",
            genre = "Synthwave / Cyber",
            streamUrl = "https://ice1.somafm.com/defcon-128-mp3",
            country = "USA",
            bitrateKbps = 128,
        ),
        RadioStationEntity(
            id = "somafm_lush",
            name = "SomaFM Lush",
            genre = "Vocal Chill",
            streamUrl = "https://ice1.somafm.com/lush-128-mp3",
            country = "USA",
            bitrateKbps = 128,
        ),
        RadioStationEntity(
            id = "radio_paradise_main",
            name = "Radio Paradise Main Mix",
            genre = "Eclectic / Rock / Indie",
            streamUrl = "https://stream.radioparadise.com/aac-128",
            country = "Global",
            bitrateKbps = 128,
        ),
        RadioStationEntity(
            id = "radio_paradise_mellow",
            name = "Radio Paradise Mellow Mix",
            genre = "Acoustic / Chill",
            streamUrl = "https://stream.radioparadise.com/mellow-128",
            country = "Global",
            bitrateKbps = 128,
        ),
        RadioStationEntity(
            id = "fip_france",
            name = "FIP Radio France",
            genre = "Jazz / World / Soul",
            streamUrl = "https://icecast.radiofrance.fr/fip-midfi.mp3",
            country = "France",
            bitrateKbps = 128,
        ),
        RadioStationEntity(
            id = "monte_carlo_doualiya",
            name = "Monte Carlo Doualiya",
            genre = "Arabic Culture & Music",
            streamUrl = "https://montecarlodoualiya128k.ice.infomaniak.ch/mc-doualiya.mp3",
            country = "Arabic / France",
            bitrateKbps = 128,
            isFavorite = true,
        ),
    )
}
