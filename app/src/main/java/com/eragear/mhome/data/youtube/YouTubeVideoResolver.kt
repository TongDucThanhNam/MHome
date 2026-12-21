package com.eragear.mhome.data.youtube

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Resolves a captured `(title, channel, durationMs)` to a YouTube `videoId` once per video using
 * an anonymous GET to YouTube's public search page (no API key, no cookies, no Google login).
 */
object YouTubeVideoResolver {
    private const val Tag = "MHome"
    private const val TimeoutMs = 6_000
    private const val MaxResponseBytes = 2_000_000
    private const val UserAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlight = HashSet<String>()

    /** Queues one-time background lookups for any stored entries still missing a videoId. */
    fun resolvePending(context: Context) {
        val store = YouTubeHistoryStore(context)
        val pending = YouTubeWatchRules.needsResolve(store.entries())
        pending.forEach { entry -> resolveOneAsync(store, entry) }
    }

    private fun resolveOneAsync(store: YouTubeHistoryStore, entry: YouTubeHistoryEntry) {
        synchronized(inFlight) {
            if (!inFlight.add(entry.key)) return
        }
        scope.launch {
            try {
                val match = fetchAndParse(entry.title, entry.channel, entry.durationMs)
                store.update { current -> YouTubeWatchRules.applyResolved(current, entry.key, match) }
                if (match != null) {
                    Log.i(Tag, "YouTube resolved '${entry.title.take(36)}' -> ${match.videoId}")
                } else {
                    Log.i(Tag, "YouTube resolve miss for '${entry.title.take(36)}'")
                }
            } catch (e: Exception) {
                Log.w(Tag, "YouTube resolve failed for '${entry.title.take(36)}': ${e.message}")
            } finally {
                synchronized(inFlight) { inFlight.remove(entry.key) }
            }
        }
    }

    private fun fetchAndParse(title: String, channel: String?, durationMs: Long): YouTubeSearchCandidate? {
        val url = URL(YouTubeWatchRules.searchUrl(title, channel))
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TimeoutMs
            readTimeout = TimeoutMs
            instanceFollowRedirects = true
            useCaches = false
            setRequestProperty("User-Agent", UserAgent)
            setRequestProperty("Accept-Language", "vi-VN,vi;q=0.9,en;q=0.8")
            setRequestProperty("Accept", "text/html")
        }
        return try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            val bytes = readBounded(conn)
            val html = bytes.toString(Charsets.UTF_8)
            YouTubeSearchParser.resolve(html, title, channel, durationMs)
        } finally {
            conn.disconnect()
        }
    }

    private fun readBounded(conn: HttpURLConnection): ByteArray {
        val out = ByteArrayOutputStream(65_536)
        val buf = ByteArray(16_384)
        BufferedInputStream(conn.inputStream).use { input ->
            while (out.size() < MaxResponseBytes) {
                val n = input.read(buf)
                if (n < 0) break
                val take = minOf(n, MaxResponseBytes - out.size())
                out.write(buf, 0, take)
            }
        }
        return out.toByteArray()
    }
}