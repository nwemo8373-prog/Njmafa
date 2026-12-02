package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.R
import com.example.audio.AudioDspController
import com.example.audio.BluetoothAudioManager
import com.example.audio.OnlineStreamMonitor
import com.example.data.local.prefs.UserPreferencesRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NajmPlaybackService : MediaSessionService() {

    @Inject lateinit var dspController: AudioDspController
    @Inject lateinit var bluetoothAudioManager: BluetoothAudioManager
    @Inject lateinit var onlineStreamMonitor: OnlineStreamMonitor
    @Inject lateinit var preferencesRepository: UserPreferencesRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null

    @Volatile
    private var hideMetadata: Boolean = false

    @Volatile
    private var autoPauseBt: Boolean = true

    @Volatile
    private var autoResumeBt: Boolean = false

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                dspController.attachToSession(audioSessionId)
            }

            override fun onPlayerError(error: PlaybackException) {
                // Handled gracefully by controller & stream monitor
            }
        })
        exoPlayer = player

        val sessionPlayer = object : ForwardingPlayer(player) {
            override fun getMediaMetadata(): MediaMetadata {
                val base = super.getMediaMetadata()
                return if (hideMetadata) {
                    MediaMetadata.Builder()
                        .setTitle(getString(R.string.hidden_track_title))
                        .setArtist(getString(R.string.hidden_track_artist))
                        .setAlbumTitle("NAJM MUSIC")
                        .build()
                } else {
                    base
                }
            }

            override fun getCurrentMediaItem(): MediaItem? {
                val item = super.getCurrentMediaItem() ?: return null
                if (!hideMetadata) return item
                val redactedMeta = MediaMetadata.Builder()
                    .setTitle(getString(R.string.hidden_track_title))
                    .setArtist(getString(R.string.hidden_track_artist))
                    .setAlbumTitle("NAJM MUSIC")
                    .build()
                return item.buildUpon().setMediaMetadata(redactedMeta).build()
            }
        }

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_NOW_PLAYING, true)
        }
        val sessionActivity = PendingIntent.getActivity(
            this,
            1001,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(CHANNEL_ID)
            .setNotificationId(NOTIFICATION_ID)
            .build()
        notificationProvider.setSmallIcon(R.drawable.ic_launcher_foreground)
        setMediaNotificationProvider(notificationProvider)

        mediaSession = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(sessionActivity)
            .build()

        serviceScope.launch {
            preferencesRepository.settingsFlow.collect { settings ->
                hideMetadata = settings.hideNotificationMetadata
                autoPauseBt = settings.autoPauseOnBtDisconnect
                autoResumeBt = settings.autoResumeOnBtConnect
            }
        }

        bluetoothAudioManager.startMonitoring(
            onBecomingNoisy = {
                if (autoPauseBt && player.isPlaying) {
                    player.pause()
                }
            },
            onBluetoothReconnected = {
                if (autoResumeBt && !player.isPlaying && player.mediaItemCount > 0) {
                    player.play()
                }
            },
        )

        onlineStreamMonitor.start(
            onNetworkRestored = {
                serviceScope.launch {
                    val current = player.currentMediaItem
                    val isStream = current?.localConfiguration?.uri?.scheme?.startsWith("http") == true
                    if (isStream && player.playerError != null) {
                        player.prepare()
                        player.play()
                    }
                }
            },
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        bluetoothAudioManager.stopMonitoring()
        onlineStreamMonitor.stop()
        dspController.releaseEffects()
        mediaSession?.run {
            exoPlayer?.release()
            release()
        }
        mediaSession = null
        exoPlayer = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_playback),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_playback_desc)
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "najm_playback_channel"
        const val NOTIFICATION_ID = 7701
        const val EXTRA_OPEN_NOW_PLAYING = "open_now_playing"
    }
}
