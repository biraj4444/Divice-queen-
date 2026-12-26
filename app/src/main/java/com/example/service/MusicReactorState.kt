package com.example.service

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.provider.Settings
import com.example.data.model.MotionMode
import com.example.data.model.NowPlayingInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared music playback state combining zero-permission AudioManager.isMusicActive polling
 * with optional NotificationListenerService MediaController metadata from other music apps.
 */
object MusicReactorState {
    private val _nowPlaying = MutableStateFlow(NowPlayingInfo())
    val nowPlaying: StateFlow<NowPlayingInfo> = _nowPlaying.asStateFlow()

    fun updateFromNotification(
        title: String,
        artist: String,
        appPackage: String,
        isPlaying: Boolean
    ) {
        val suggested = classifyTrackMotion(title, artist)
        _nowPlaying.value = NowPlayingInfo(
            isAudioPlaying = isPlaying,
            isFromNotificationAccess = true,
            trackTitle = title,
            artistName = artist,
            appPackage = appPackage,
            suggestedMotion = suggested
        )
    }

    fun clearNotificationTrack() {
        _nowPlaying.value = _nowPlaying.value.copy(
            isFromNotificationAccess = false,
            trackTitle = "",
            artistName = "",
            appPackage = ""
        )
    }

    fun pollAudioManager(context: Context) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val active = audioManager.isMusicActive
        val current = _nowPlaying.value
        if (current.isAudioPlaying != active || (!active && current.isFromNotificationAccess)) {
            _nowPlaying.value = current.copy(
                isAudioPlaying = active,
                suggestedMotion = if (current.trackTitle.isNotBlank() || current.artistName.isNotBlank()) {
                    classifyTrackMotion(current.trackTitle, current.artistName)
                } else {
                    MotionMode.DANCE
                }
            )
        }
    }

    fun hasNotificationListenerAccess(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        val flat = ComponentName(context, MusicSessionListenerService::class.java).flattenToString()
        return enabled.contains(flat)
    }

    fun classifyTrackMotion(title: String, artist: String): MotionMode {
        val text = "$title $artist".lowercase()
        return when {
            listOf("guitar", "jubin", "zubeen", "garg", "acoustic", "unplugged", "rock", "band", "live", "sing").any { it in text } -> MotionMode.GUITAR_PLAY
            listOf("spider", "hero", "web", "marvel", "avenger", "super", "fly").any { it in text } -> MotionMode.WEB_SWING
            listOf("ronaldo", "suu", "siu", "football", "soccer", "goal", "world cup", "fifa", "stadium").any { it in text } -> MotionMode.SIUU_GOAL
            listOf("epic", "entry", "power", "bass", "drop", "anthem").any { it in text } -> MotionMode.HERO_ENTRY
            else -> MotionMode.DANCE
        }
    }
}
