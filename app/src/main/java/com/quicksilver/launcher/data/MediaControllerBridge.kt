package com.quicksilver.launcher.data

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import com.quicksilver.launcher.model.MediaState
import com.quicksilver.launcher.service.QuicksilverNotificationListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Observes Android active MediaSessions and exposes real-time track metadata
 * and transport controls for Quicksilver's Winamp-inspired Inline Media HUD.
 */
class MediaControllerBridge(private val context: Context) {

    private val sessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    private val listenerComponent =
        ComponentName(context, QuicksilverNotificationListener::class.java)

    private val _mediaState = MutableStateFlow(MediaState())
    val mediaState: StateFlow<MediaState> = _mediaState.asStateFlow()

    private var activeController: MediaController? = null
    private var isListening = false

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishFromController(activeController)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishFromController(activeController)
        }

        override fun onSessionDestroyed() {
            refreshSessions()
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindPrimaryController(controllers.orEmpty())
    }

    fun hasNotificationListenerPermission(): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        return enabled.contains(listenerComponent.flattenToString()) ||
            enabled.contains(context.packageName)
    }

    fun start() {
        val permitted = hasNotificationListenerPermission()
        if (!permitted) {
            _mediaState.value = MediaState(hasPermission = false, hasActiveSession = false)
            return
        }
        if (!isListening) {
            try {
                sessionManager.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent)
                isListening = true
            } catch (_: SecurityException) {
                _mediaState.value = MediaState(hasPermission = false, hasActiveSession = false)
                return
            }
        }
        refreshSessions()
    }

    fun stop() {
        if (isListening) {
            try {
                sessionManager.removeOnActiveSessionsChangedListener(sessionsListener)
            } catch (_: Throwable) {
            }
            isListening = false
        }
        detachController()
    }

    fun refreshSessions() {
        if (!hasNotificationListenerPermission()) {
            detachController()
            _mediaState.value = MediaState(hasPermission = false, hasActiveSession = false)
            return
        }
        try {
            val controllers = sessionManager.getActiveSessions(listenerComponent)
            bindPrimaryController(controllers)
        } catch (_: SecurityException) {
            detachController()
            _mediaState.value = MediaState(hasPermission = false, hasActiveSession = false)
        }
    }

    private fun bindPrimaryController(controllers: List<MediaController>) {
        // Prefer currently playing session, otherwise first available paused/buffering session
        val preferred = controllers.firstOrNull { controller ->
            controller.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull { controller ->
            val st = controller.playbackState?.state
            st == PlaybackState.STATE_PAUSED || st == PlaybackState.STATE_BUFFERING
        }

        if (preferred?.sessionToken != activeController?.sessionToken) {
            detachController()
            activeController = preferred
            activeController?.registerCallback(controllerCallback)
        }
        publishFromController(activeController)
    }

    private fun detachController() {
        try {
            activeController?.unregisterCallback(controllerCallback)
        } catch (_: Throwable) {
        }
        activeController = null
    }

    private fun publishFromController(controller: MediaController?) {
        if (controller == null) {
            _mediaState.value = MediaState(
                hasPermission = true,
                hasActiveSession = false
            )
            return
        }

        val metadata = controller.metadata
        val state = controller.playbackState
        val isPlaying = state?.state == PlaybackState.STATE_PLAYING ||
            state?.state == PlaybackState.STATE_BUFFERING

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ""

        _mediaState.value = MediaState(
            hasPermission = true,
            hasActiveSession = true,
            isPlaying = isPlaying,
            title = title,
            artist = artist,
            packageName = controller.packageName
        )
    }

    fun togglePlayPause() {
        val controller = activeController ?: return
        val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        if (playing) {
            controller.transportControls.pause()
        } else {
            controller.transportControls.play()
        }
    }

    fun skipNext() {
        activeController?.transportControls?.skipToNext()
    }

    fun skipPrev() {
        activeController?.transportControls?.skipToPrevious()
    }
}
