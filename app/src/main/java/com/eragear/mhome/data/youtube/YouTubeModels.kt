package com.eragear.mhome.data.youtube

/**
 * One partially-watched YouTube video captured locally from YouTube TV's MediaSession
 * (docs/decisions/0004-youtube-media-session-watch-next.md).
 */
data class YouTubeHistoryEntry(
    /** Stable key derived from normalized title + channel, or videoId once known. */
    val key: String,
    val title: String,
    val channel: String? = null,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val lastEngagementUtcMs: Long = 0L,
    val videoId: String? = null,
    val thumbnailUrl: String? = null,
    /** Fallback thumbnail saved from MediaMetadata's Bitmap while offline or before resolve. */
    val localThumbPath: String? = null,
    val resolveAttempts: Int = 0,
)

/** One video candidate extracted from YouTube's public search page (`ytInitialData`). */
data class YouTubeSearchCandidate(
    val videoId: String,
    val title: String,
    val channel: String? = null,
    val durationMs: Long = 0L,
    val thumbnailUrl: String? = null,
)