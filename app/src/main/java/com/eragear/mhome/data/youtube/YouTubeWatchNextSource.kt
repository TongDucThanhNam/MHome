package com.eragear.mhome.data.youtube

import android.content.Context
import com.eragear.mhome.data.tv.WatchNextProgram
import kotlinx.coroutines.flow.SharedFlow

/**
 * Data source for local YouTube Continue watching rows (ADR 0004). Keeps Android calls out of
 * HomeViewModel and lets the ViewModel observe background videoId resolutions via [changes].
 */
class YouTubeWatchNextSource(context: Context) {
    private val appContext = context.applicationContext
    private val store = YouTubeHistoryStore(appContext)

    val changes: SharedFlow<Unit> get() = YouTubeHistoryStore.changes

    fun load(): List<WatchNextProgram> {
        YouTubeSessionService.snapshotNow(appContext)
        YouTubeVideoResolver.resolvePending(appContext)
        return YouTubeWatchRules.toWatchNextPrograms(store.entries())
    }

    fun statusSummary(): String {
        val entries = store.entries()
        val resolved = entries.count { it.videoId != null }
        val enabled = YouTubeSessionService.isListenerEnabled(appContext)
        return "ytListener=$enabled, ytSaved=${entries.size}, ytResolved=$resolved"
    }
}