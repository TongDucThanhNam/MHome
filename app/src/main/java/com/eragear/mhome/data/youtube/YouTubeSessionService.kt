package com.eragear.mhome.data.youtube

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.util.Log

/**
 * Passively watches YouTube TV's MediaSession (`com.google.android.youtube.tv/starboard`) and
 * records partially-watched videos into [YouTubeHistoryStore]. Requires notification listener
 * access (grantable on TV with `adb shell cmd notification allow_listener ...`).
 *
 * Does no polling when idle: reacts only to YouTube MediaController callbacks and session exit,
 * plus an on-demand [snapshotNow] when MHome resumes.
 */
class YouTubeSessionService : NotificationListenerService() {

    private var manager: MediaSessionManager? = null
    private var activeController: MediaController? = null
    private var tracked: TrackedPlayback? = null
    private val store by lazy { YouTubeHistoryStore(this) }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        syncControllers(controllers.orEmpty())
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            val controller = activeController ?: return
            val prev = tracked
            val next = capture(controller, metadata, controller.playbackState)
            // When YouTube switches to a different video, flush the previous video's live position first.
            if (prev != null && next != null && prev.key != next.key) {
                persist(prev, nowElapsedMs = SystemClock.elapsedRealtime())
            }
            tracked = next
            if (next != null) persist(next, nowElapsedMs = SystemClock.elapsedRealtime())
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            val controller = activeController ?: return
            val prev = tracked
            val next = capture(controller, controller.metadata, state)
            // YouTube TV (Cobalt) never advances its PlaybackState while playing, and reports
            // position=0, state=NONE when exiting (verified 2026-12-21, MiTV-MZTU0, YouTube TV
            // v5.30.340). The extrapolated playing state is the only truthful position, so a
            // not-playing capture at position 0 flushes that instead of overwriting it with 0.
            if (next != null && prev != null && !next.isPlaying && prev.isPlaying && next.positionMs <= 0L) {
                persist(prev, nowElapsedMs = SystemClock.elapsedRealtime())
                tracked = null
                return
            }
            if (next != null) {
                tracked = next
                persist(next, nowElapsedMs = SystemClock.elapsedRealtime())
            } else if (prev != null) {
                persist(prev, nowElapsedMs = SystemClock.elapsedRealtime())
            }
        }

        override fun onSessionDestroyed() {
            tracked?.let { persist(it, nowElapsedMs = SystemClock.elapsedRealtime()) }
            detachController()
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        val mgr = getSystemService(MediaSessionManager::class.java) ?: return
        manager = mgr
        val component = ComponentName(this, YouTubeSessionService::class.java)
        runCatching {
            mgr.addOnActiveSessionsChangedListener(sessionsListener, component)
            syncControllers(mgr.getActiveSessions(component))
            Log.i(Tag, "YouTubeSessionService connected")
        }.onFailure {
            Log.w(Tag, "Could not attach MediaSessionManager listener", it)
        }
    }

    override fun onListenerDisconnected() {
        tracked?.let { persist(it, nowElapsedMs = SystemClock.elapsedRealtime()) }
        detachController()
        runCatching { manager?.removeOnActiveSessionsChangedListener(sessionsListener) }
        manager = null
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        tracked?.let { persist(it, nowElapsedMs = SystemClock.elapsedRealtime()) }
        detachController()
        runCatching { manager?.removeOnActiveSessionsChangedListener(sessionsListener) }
        super.onDestroy()
    }

    private fun syncControllers(controllers: List<MediaController>) {
        Log.i(Tag, "yt sessions: n=${controllers.size} [${controllers.joinToString { it.packageName }}]")
        val yt = controllers.firstOrNull { it.packageName == YouTubeWatchRules.PackageName }
        if (yt == null) {
            tracked?.let { persist(it, nowElapsedMs = SystemClock.elapsedRealtime()) }
            detachController()
            return
        }
        if (activeController?.sessionToken == yt.sessionToken) {
            capture(yt, yt.metadata, yt.playbackState)?.let {
                tracked = it
                persist(it, nowElapsedMs = SystemClock.elapsedRealtime())
            }
            return
        }
        tracked?.let { persist(it, nowElapsedMs = SystemClock.elapsedRealtime()) }
        detachController()
        activeController = yt
        yt.registerCallback(controllerCallback)
        capture(yt, yt.metadata, yt.playbackState)?.let {
            tracked = it
            persist(it, nowElapsedMs = SystemClock.elapsedRealtime())
        }
    }

    private fun detachController() {
        runCatching { activeController?.unregisterCallback(controllerCallback) }
        activeController = null
        tracked = null
    }

    private fun persist(playback: TrackedPlayback, nowElapsedMs: Long) {
        val livePos = YouTubeWatchRules.effectivePositionMs(
            positionMs = playback.positionMs,
            speed = playback.speed,
            updatedElapsedMs = playback.updatedElapsedMs,
            nowElapsedMs = nowElapsedMs,
            isPlaying = playback.isPlaying,
            durationMs = playback.durationMs,
        )
        val thumbPath = playback.thumbPath
        val before = store.entries().size
        val updated = store.update { current ->
            YouTubeWatchRules.recordPlayback(
                existing = current,
                title = playback.title,
                channel = playback.channel,
                durationMs = playback.durationMs,
                positionMs = livePos,
                nowUtcMs = System.currentTimeMillis(),
                localThumbPath = thumbPath,
            )
        }
        Log.i(Tag, "yt persist: dur=${playback.durationMs} pos=$livePos playing=${playback.isPlaying} entries $before->${updated.size}")
        if (YouTubeWatchRules.needsResolve(updated).isNotEmpty()) {
            YouTubeVideoResolver.resolvePending(this)
        }
    }

    private fun capture(
        controller: MediaController,
        metadata: MediaMetadata?,
        state: PlaybackState?,
    ): TrackedPlayback? {
        val meta = metadata
        if (meta == null) {
            Log.i(Tag, "yt capture: no metadata")
            return null
        }
        val title = meta.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim()?.takeIf { it.isNotBlank() }
        if (title == null) {
            Log.i(Tag, "yt capture: blank title")
            return null
        }
        val channel = (meta.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE))
            ?.trim()?.takeIf { it.isNotBlank() }
        val durationMs = meta.getLong(MediaMetadata.METADATA_KEY_DURATION)
        val key = YouTubeWatchRules.entryKey(title, channel)
        val bitmap = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val thumbPath = bitmap?.let { store.saveThumbnailIfMissing(key, it) }
        val playState = state ?: controller.playbackState
        Log.i(
            Tag,
            "yt capture: \"$title\" dur=$durationMs pos=${playState?.position} updated=${playState?.lastPositionUpdateTime} state=${playState?.state} speed=${playState?.playbackSpeed}",
        )
        return TrackedPlayback(
            key = key,
            title = title,
            channel = channel,
            durationMs = durationMs,
            positionMs = playState?.position ?: 0L,
            speed = playState?.playbackSpeed ?: 0f,
            updatedElapsedMs = playState?.lastPositionUpdateTime ?: 0L,
            isPlaying = playState?.state == PlaybackState.STATE_PLAYING,
            thumbPath = thumbPath,
        )
    }

    private data class TrackedPlayback(
        val key: String,
        val title: String,
        val channel: String?,
        val durationMs: Long,
        val positionMs: Long,
        val speed: Float,
        val updatedElapsedMs: Long,
        val isPlaying: Boolean,
        val thumbPath: String?,
    )

    companion object {
        private const val Tag = "MHome"

        fun componentName(context: Context): ComponentName =
            ComponentName(context.applicationContext, YouTubeSessionService::class.java)

        fun isListenerEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ).orEmpty()
            val flat = componentName(context).flattenToString()
            val shortFlat = componentName(context).flattenToShortString()
            return enabled.split(':').any { it == flat || it == shortFlat }
        }

        /**
         * Reads YouTube's currently active MediaSession on demand (called on HomeActivity resume
         * so pressing Home mid-video captures the exact second immediately).
         */
        fun snapshotNow(context: Context) {
            if (!isListenerEnabled(context)) return
            val mgr = context.getSystemService(MediaSessionManager::class.java) ?: return
            val controllers = runCatching { mgr.getActiveSessions(componentName(context)) }
                .onFailure { Log.w(Tag, "yt snapshot: getActiveSessions failed", it) }
                .getOrNull() ?: return
            Log.i(Tag, "yt snapshot: n=${controllers.size} [${controllers.joinToString { it.packageName }}]")
            val yt = controllers.firstOrNull { it.packageName == YouTubeWatchRules.PackageName } ?: return
            val meta = yt.metadata
            if (meta == null) {
                Log.i(Tag, "yt snapshot: no metadata")
                return
            }
            val title = meta.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim()?.takeIf { it.isNotBlank() }
            if (title == null) {
                Log.i(Tag, "yt snapshot: blank title")
                return
            }
            val channel = (meta.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE))
                ?.trim()?.takeIf { it.isNotBlank() }
            val durationMs = meta.getLong(MediaMetadata.METADATA_KEY_DURATION)
            val state = yt.playbackState
            val livePos = YouTubeWatchRules.effectivePositionMs(
                positionMs = state?.position ?: 0L,
                speed = state?.playbackSpeed ?: 0f,
                updatedElapsedMs = state?.lastPositionUpdateTime ?: 0L,
                nowElapsedMs = SystemClock.elapsedRealtime(),
                isPlaying = state?.state == PlaybackState.STATE_PLAYING,
                durationMs = durationMs,
            )
            val store = YouTubeHistoryStore(context)
            val key = YouTubeWatchRules.entryKey(title, channel)
            val bitmap = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: meta.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: meta.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            val thumbPath = bitmap?.let { store.saveThumbnailIfMissing(key, it) }
            val before = store.entries().size
            val updated = store.update { current ->
                YouTubeWatchRules.recordPlayback(
                    existing = current,
                    title = title,
                    channel = channel,
                    durationMs = durationMs,
                    positionMs = livePos,
                    nowUtcMs = System.currentTimeMillis(),
                    localThumbPath = thumbPath,
                )
            }
            Log.i(Tag, "yt snapshot \"$title\": dur=$durationMs pos=$livePos entries $before->${updated.size}")
        }
    }
}