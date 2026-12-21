package com.eragear.mhome.data.youtube

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.core.graphics.scale
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.io.File
import java.io.FileOutputStream

/**
 * Lightweight local store for YouTube Continue watching entries captured from MediaSession.
 * Plain TSV in filesDir (< 5 KB) plus tiny 320x180 JPEG fallbacks in cacheDir/yt_thumbs so the
 * launcher adds no database library or RAM overhead on 2 GB TVs.
 */
class YouTubeHistoryStore(context: Context) {
    private val appContext = context.applicationContext
    private val storeFile get() = File(appContext.filesDir, FileName)
    private val thumbDir get() = File(appContext.cacheDir, ThumbDirName)

    fun entries(): List<YouTubeHistoryEntry> = synchronized(Lock) { readLocked() }

    fun update(transform: (List<YouTubeHistoryEntry>) -> List<YouTubeHistoryEntry>): List<YouTubeHistoryEntry> {
        val next = synchronized(Lock) {
            val current = readLocked()
            val updated = transform(current)
            if (updated != current) {
                writeLocked(updated)
                pruneThumbsLocked(updated)
                true to updated
            } else {
                false to current
            }
        }
        if (next.first) _changes.tryEmit(Unit)
        return next.second
    }

    /**
     * Saves a downscaled copy of YouTube's MediaMetadata bitmap once per entry key so cards have
     * art immediately, even offline before videoId resolution runs.
     */
    fun saveThumbnailIfMissing(entryKey: String, bitmap: Bitmap): String? {
        if (bitmap.width <= 0 || bitmap.height <= 0 || bitmap.isRecycled) return null
        val dir = thumbDir
        if (!dir.exists() && !dir.mkdirs()) return null
        val file = File(dir, "${thumbName(entryKey)}.jpg")
        if (file.exists() && file.length() > 0L) return file.absolutePath
        return runCatching {
            val maxW = 320
            val maxH = 180
            val scale = minOf(maxW.toFloat() / bitmap.width, maxH.toFloat() / bitmap.height, 1f)
            val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
            val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
            val scaled = if (scale < 1f) bitmap.scale(w, h, filter = true) else bitmap
            try {
                FileOutputStream(file).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
                }
            } finally {
                if (scaled !== bitmap) scaled.recycle()
            }
            file.absolutePath
        }.onFailure {
            Log.w(Tag, "Could not save YouTube thumbnail", it)
        }.getOrNull()
    }

    private fun readLocked(): List<YouTubeHistoryEntry> {
        val file = storeFile
        if (!file.exists()) return emptyList()
        return runCatching {
            file.readLines(Charsets.UTF_8).mapNotNull(::decodeLine)
        }.onFailure {
            Log.w(Tag, "Could not read YouTube history store", it)
        }.getOrDefault(emptyList())
    }

    private fun writeLocked(entries: List<YouTubeHistoryEntry>) {
        runCatching {
            val tmp = File(appContext.filesDir, "$FileName.tmp")
            tmp.writeText(entries.joinToString("\n", transform = ::encodeLine), Charsets.UTF_8)
            if (!tmp.renameTo(storeFile)) {
                storeFile.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
                tmp.delete()
            }
        }.onFailure {
            Log.w(Tag, "Could not write YouTube history store", it)
        }
    }

    private fun pruneThumbsLocked(entries: List<YouTubeHistoryEntry>) {
        val dir = thumbDir
        if (!dir.exists()) return
        val keep = entries.mapNotNull { it.localThumbPath }.map { File(it).name }.toSet()
        dir.listFiles()?.forEach { file ->
            if (file.name !in keep) file.delete()
        }
    }

    private fun encodeLine(e: YouTubeHistoryEntry): String = listOf(
        esc(e.key),
        esc(e.title),
        esc(e.channel.orEmpty()),
        e.durationMs.toString(),
        e.positionMs.toString(),
        e.lastEngagementUtcMs.toString(),
        esc(e.videoId.orEmpty()),
        esc(e.thumbnailUrl.orEmpty()),
        esc(e.localThumbPath.orEmpty()),
        e.resolveAttempts.toString(),
    ).joinToString("\t")

    private fun decodeLine(line: String): YouTubeHistoryEntry? {
        if (line.isBlank()) return null
        val c = line.split('\t')
        if (c.size < 10) return null
        val key = unesc(c[0])
        val title = unesc(c[1])
        if (key.isBlank() || title.isBlank()) return null
        return YouTubeHistoryEntry(
            key = key,
            title = title,
            channel = unesc(c[2]).takeIf { it.isNotBlank() },
            durationMs = c[3].toLongOrNull() ?: return null,
            positionMs = c[4].toLongOrNull() ?: return null,
            lastEngagementUtcMs = c[5].toLongOrNull() ?: return null,
            videoId = unesc(c[6]).takeIf { it.isNotBlank() },
            thumbnailUrl = unesc(c[7]).takeIf { it.isNotBlank() },
            localThumbPath = unesc(c[8]).takeIf { it.isNotBlank() },
            resolveAttempts = c[9].toIntOrNull() ?: 0,
        )
    }

    private fun esc(s: String): String =
        s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "")

    private fun unesc(s: String): String = buildString(s.length) {
        var i = 0
        while (i < s.length) {
            if (s[i] == '\\' && i + 1 < s.length) {
                when (s[i + 1]) {
                    't' -> append('\t')
                    'n' -> append('\n')
                    '\\' -> append('\\')
                    else -> append(s[i + 1])
                }
                i += 2
            } else {
                append(s[i])
                i++
            }
        }
    }

    private fun thumbName(key: String): String =
        java.lang.Long.toHexString(-YouTubeWatchRules.stableNegativeId(key))

    companion object {
        private const val Tag = "MHome"
        private const val FileName = "youtube_watch_next.tsv"
        private const val ThumbDirName = "yt_thumbs"
        private val Lock = Any()

        private val _changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val changes: SharedFlow<Unit> = _changes.asSharedFlow()
    }
}