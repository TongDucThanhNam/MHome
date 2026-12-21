package com.eragear.mhome.data.youtube

import com.eragear.mhome.data.tv.Artwork
import com.eragear.mhome.data.tv.WatchNextProgram
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Pure rules for turning local YouTube TV MediaSession snapshots into MHome Continue watching
 * rows (docs/decisions/0004-youtube-media-session-watch-next.md). Unit tested on the JVM.
 */
object YouTubeWatchRules {
    const val PackageName = "com.google.android.youtube.tv"
    const val HistoryUrl = "https://www.youtube.com/feed/history"
    const val SubscriptionsUrl = "https://www.youtube.com/feed/subscriptions"

    /** Skip Shorts and short bumpers (65 s covers 60 s Shorts with margin). */
    const val MinDurationMs = 65_000L

    /** Ignore accidental opens before the user actually started watching. */
    const val MinPositionMs = 15_000L
    const val MinProgressFraction = 0.03f

    /** Treat videos past 90% (or within the last 20 s) as finished and drop them. */
    const val FinishedFraction = 0.90f
    const val FinishedTailMs = 20_000L

    /** Back off a few seconds on resume so the user gets context. */
    const val ResumeBackoffSec = 3L
    const val MaxEntries = 15
    const val MaxResolveAttempts = 2

    private const val TypeClip = 4
    private const val WatchNextContinue = 0

    /**
     * Extrapolates a PlaybackState's position to [nowElapsedMs] while playing, clamped to
     * `0..durationMs` (or `>= 0` when duration is unknown).
     */
    fun effectivePositionMs(
        positionMs: Long,
        speed: Float,
        updatedElapsedMs: Long,
        nowElapsedMs: Long,
        isPlaying: Boolean,
        durationMs: Long,
    ): Long {
        val base = positionMs.coerceAtLeast(0L)
        val live = if (isPlaying && speed > 0f && updatedElapsedMs > 0L && nowElapsedMs > updatedElapsedMs) {
            base + ((nowElapsedMs - updatedElapsedMs) * speed).toLong()
        } else {
            base
        }
        return if (durationMs > 0L) live.coerceIn(0L, durationMs) else live
    }

    /** Stable identity key from title + channel so updates deduplicate before videoId is resolved. */
    fun entryKey(title: String, channel: String?): String =
        normalize(title) + "|" + normalize(channel.orEmpty())

    /**
     * Applies one playback observation to [existing].
     * - Drops Shorts / invalid metadata.
     * - Removes the entry when finished.
     * - Ignores barely-started clicks unless an entry already exists at a further position.
     * - Preserves previously resolved videoId / thumbnailUrl / localThumbPath.
     */
    fun recordPlayback(
        existing: List<YouTubeHistoryEntry>,
        title: String,
        channel: String?,
        durationMs: Long,
        positionMs: Long,
        nowUtcMs: Long,
        localThumbPath: String? = null,
    ): List<YouTubeHistoryEntry> {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank() || durationMs < MinDurationMs) return existing
        val cleanChannel = channel?.trim()?.takeIf { it.isNotBlank() }
        val key = entryKey(cleanTitle, cleanChannel)
        val pos = positionMs.coerceIn(0L, durationMs)
        val prev = existing.firstOrNull { it.key == key }
        val others = existing.filterNot { it.key == key }

        val remaining = durationMs - pos
        val fraction = pos.toFloat() / durationMs
        if (fraction >= FinishedFraction || remaining <= FinishedTailMs) {
            return others
        }

        if (pos < MinPositionMs && fraction < MinProgressFraction) {
            // Do not add a brand-new card for a 2-second peek, and do not wipe an earlier saved
            // resume point if YouTube momentarily reports position=0 during buffering.
            return existing
        }

        val updated = YouTubeHistoryEntry(
            key = key,
            title = cleanTitle,
            channel = cleanChannel ?: prev?.channel,
            durationMs = durationMs,
            positionMs = pos,
            lastEngagementUtcMs = nowUtcMs,
            videoId = prev?.videoId,
            thumbnailUrl = prev?.thumbnailUrl,
            localThumbPath = localThumbPath ?: prev?.localThumbPath,
            resolveAttempts = prev?.resolveAttempts ?: 0,
        )
        return (listOf(updated) + others)
            .sortedByDescending { it.lastEngagementUtcMs }
            .take(MaxEntries)
    }

    /** Records the outcome of resolving [entryKey] against YouTube's public search page. */
    fun applyResolved(
        existing: List<YouTubeHistoryEntry>,
        entryKey: String,
        candidate: YouTubeSearchCandidate?,
    ): List<YouTubeHistoryEntry> = existing.map { entry ->
        if (entry.key != entryKey) {
            entry
        } else if (candidate != null) {
            entry.copy(
                videoId = candidate.videoId,
                thumbnailUrl = candidate.thumbnailUrl ?: defaultThumbUrl(candidate.videoId),
                resolveAttempts = entry.resolveAttempts + 1,
            )
        } else {
            entry.copy(resolveAttempts = entry.resolveAttempts + 1)
        }
    }

    /** Entries that still need a one-time videoId lookup. */
    fun needsResolve(entries: List<YouTubeHistoryEntry>): List<YouTubeHistoryEntry> =
        entries.filter { it.videoId == null && it.resolveAttempts < MaxResolveAttempts }

    /**
     * Converts local YouTube entries into standard [WatchNextProgram] models so MHome's hero,
     * progress bar, remaining time and ContentLauncher work without special cases.
     */
    fun toWatchNextPrograms(entries: List<YouTubeHistoryEntry>): List<WatchNextProgram> =
        entries.map { entry ->
            val poster = entry.thumbnailUrl
                ?: entry.videoId?.let(::defaultThumbUrl)
                ?: entry.localThumbPath?.let { if (it.startsWith("file://")) it else "file://$it" }
            val intentUri = entry.videoId?.let { watchUrl(it, entry.positionMs) }
                ?: searchUrl(entry.title, entry.channel)
            WatchNextProgram(
                id = stableNegativeId(entry.key),
                packageName = PackageName,
                title = entry.title,
                episodeTitle = entry.channel,
                type = TypeClip,
                watchNextType = WatchNextContinue,
                lastEngagementUtcMs = entry.lastEngagementUtcMs,
                positionMs = entry.positionMs,
                durationMs = entry.durationMs,
                art = Artwork(posterUri = poster),
                intentUri = intentUri,
                browsable = true,
            )
        }

    /**
     * Merges TvProvider Watch Next rows with local YouTube rows, newest first. If YouTube ever
     * starts publishing native TvProvider rows for the same title, the native row wins.
     */
    fun mergeWatchNext(
        tvProvider: List<WatchNextProgram>,
        youtube: List<WatchNextProgram>,
        max: Int = 20,
    ): List<WatchNextProgram> {
        val nativeYouTubeTitles = tvProvider
            .asSequence()
            .filter { it.packageName == PackageName }
            .map { normalize(it.title) }
            .toSet()
        val extra = youtube.filterNot { normalize(it.title) in nativeYouTubeTitles }
        return (tvProvider + extra)
            .sortedByDescending { it.lastEngagementUtcMs }
            .take(max)
    }

    /**
     * Verified on Xiaomi MiTV-MZTU0 (YouTube TV v5.30.340, 2026-12-13): `watch?v=<id>` without
     * `&t=` restarts from 0:00, while `&t=<sec>s` jumps straight to the saved playback position.
     */
    fun watchUrl(videoId: String, positionMs: Long): String {
        val rawSec = (positionMs / 1000L).coerceAtLeast(0L)
        val resumeSec = if (rawSec >= 8L) rawSec - ResumeBackoffSec else rawSec
        return if (resumeSec >= 5L) {
            "https://www.youtube.com/watch?v=$videoId&t=${resumeSec}s"
        } else {
            "https://www.youtube.com/watch?v=$videoId"
        }
    }

    /** Verified fallback on YouTube TV v5.30.340: opens native search results directly. */
    fun searchUrl(title: String, channel: String?): String {
        val query = listOfNotNull(title.trim().takeIf { it.isNotBlank() }, channel?.trim()?.takeIf { it.isNotBlank() })
            .joinToString(" ")
        return "https://www.youtube.com/results?search_query=${URLEncoder.encode(query, StandardCharsets.UTF_8.name())}"
    }

    fun defaultThumbUrl(videoId: String): String = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

    /** Negative IDs cannot collide with TvProvider's positive autoincrement `_id` values. */
    fun stableNegativeId(key: String): Long {
        var h = 0x811c9dc5L
        for (ch in key) {
            h = (h xor ch.code.toLong()) * 0x01000193L
            h = h and 0xFFFF_FFFFL
        }
        return -1_000_000L - (h and 0x7FFF_FFFFL)
    }

    internal fun normalize(text: String): String = buildString(text.length) {
        var prevSpace = true
        for (ch in text.lowercase()) {
            if (ch.isLetterOrDigit()) {
                append(ch)
                prevSpace = false
            } else if (!prevSpace) {
                append(' ')
                prevSpace = true
            }
        }
    }.trim()
}