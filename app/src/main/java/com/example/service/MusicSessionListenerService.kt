package com.example.service

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Optional Android NotificationListenerService that reads active music player track title,
 * artist, and playback state from other apps (Spotify, YouTube Music, local players, etc.).
 */
class MusicSessionListenerService : NotificationListenerService() {

    private var sessionManager: MediaSessionManager? = null
    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        syncFromControllers(controllers)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        val mgr = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
        sessionManager = mgr
        val component = ComponentName(this, MusicSessionListenerService::class.java)
        runCatching {
            mgr.addOnActiveSessionsChangedListener(sessionsListener, component)
            syncFromControllers(mgr.getActiveSessions(component))
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshActiveSessions()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshActiveSessions()
    }

    override fun onListenerDisconnected() {
        runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
        MusicReactorState.clearNotificationTrack()
        super.onListenerDisconnected()
    }

    private fun refreshActiveSessions() {
        val mgr = sessionManager ?: return
        val component = ComponentName(this, MusicSessionListenerService::class.java)
        runCatching {
            syncFromControllers(mgr.getActiveSessions(component))
        }
    }

    private fun syncFromControllers(controllers: List<MediaController>?) {
        if (controllers.isNullOrEmpty()) {
            MusicReactorState.clearNotificationTrack()
            return
        }
        val active = controllers.firstOrNull { controller ->
            controller.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull()

        if (active == null) {
            MusicReactorState.clearNotificationTrack()
            return
        }
        val isPlaying = active.playbackState?.state == PlaybackState.STATE_PLAYING
        val meta = active.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()

        MusicReactorState.updateFromNotification(
            title = title,
            artist = artist,
            appPackage = active.packageName.orEmpty(),
            isPlaying = isPlaying
        )
    }
}
