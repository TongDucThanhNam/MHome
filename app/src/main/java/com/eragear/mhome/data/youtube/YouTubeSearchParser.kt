package com.eragear.mhome.data.youtube

/**
 * Extracts video candidates from YouTube's public search HTML (`ytInitialData`) without parsing
 * the entire ~680 KB JSON document into a DOM tree (light on 2 GB TVs, zero external JSON deps,
 * pure JVM so it is unit tested directly).
 */
object YouTubeSearchParser {
    private const val Marker = "\"videoRenderer\":{"
    private const val MaxCandidates = 15
    private const val MaxRendererChars = 12_000
    private const val MinConfidenceScore = 60

    private val VideoIdRe = Regex("\"videoId\"\\s*:\\s*\"([A-Za-z0-9_-]{11})\"")
    private val TitleRe = Regex("\"title\"\\s*:\\s*\\{\"runs\"\\s*:\\s*\\[\\{\"text\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
    private val ChannelRe = Regex("\"(?:longBylineText|ownerText)\"\\s*:\\s*\\{\"runs\"\\s*:\\s*\\[\\{\"text\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
    private val LengthRe = Regex("\"lengthText\"\\s*:\\s*\\{[^}]*?\"simpleText\"\\s*:\\s*\"([0-9:]+)\"")
    private val ThumbSectionRe = Regex("\"thumbnail\"\\s*:\\s*\\{\"thumbnails\"\\s*:\\s*\\[(.*?)\\]")
    private val UrlRe = Regex("\"url\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")

    /** Extracts up to [MaxCandidates] candidates from raw YouTube search HTML or ytInitialData JSON. */
    fun extractCandidates(html: String): List<YouTubeSearchCandidate> {
        val out = ArrayList<YouTubeSearchCandidate>(MaxCandidates)
        val seen = HashSet<String>()
        var searchFrom = 0
        while (out.size < MaxCandidates) {
            val start = html.indexOf(Marker, searchFrom)
            if (start < 0) break
            val blockStart = start + Marker.length - 1
            val next = html.indexOf(Marker, blockStart + 1)
            val blockEnd = minOf(
                html.length,
                if (next > blockStart) next else html.length,
                blockStart + MaxRendererChars,
            )
            val chunk = html.substring(blockStart, blockEnd)
            searchFrom = blockStart + 1

            val videoId = VideoIdRe.find(chunk)?.groupValues?.get(1) ?: continue
            if (!seen.add(videoId)) continue
            val title = TitleRe.find(chunk)?.groupValues?.get(1)?.let(::unescapeJson)?.trim() ?: continue
            if (title.isBlank()) continue
            val channel = ChannelRe.find(chunk)?.groupValues?.get(1)?.let(::unescapeJson)?.trim()?.takeIf { it.isNotBlank() }
            val durationMs = LengthRe.find(chunk)?.groupValues?.get(1)?.let(::parseDurationMs) ?: 0L
            val thumb = ThumbSectionRe.find(chunk)?.groupValues?.get(1)?.let { section ->
                UrlRe.findAll(section).lastOrNull()?.groupValues?.get(1)?.let(::unescapeJson)
                    ?.takeIf { it.startsWith("https://") }
            }
            out += YouTubeSearchCandidate(
                videoId = videoId,
                title = title,
                channel = channel,
                durationMs = durationMs,
                thumbnailUrl = thumb,
            )
        }
        return out
    }

    /** Picks the highest-scoring candidate matching [targetTitle], [targetChannel] and [targetDurationMs]. */
    fun resolve(
        html: String,
        targetTitle: String,
        targetChannel: String?,
        targetDurationMs: Long,
    ): YouTubeSearchCandidate? = pickBest(
        candidates = extractCandidates(html),
        targetTitle = targetTitle,
        targetChannel = targetChannel,
        targetDurationMs = targetDurationMs,
    )

    fun pickBest(
        candidates: List<YouTubeSearchCandidate>,
        targetTitle: String,
        targetChannel: String?,
        targetDurationMs: Long,
    ): YouTubeSearchCandidate? {
        val normTitle = YouTubeWatchRules.normalize(targetTitle)
        if (normTitle.isBlank()) return null
        val titleTokens = normTitle.split(' ').filter { it.isNotEmpty() }.toSet()
        val normChannel = targetChannel?.let(YouTubeWatchRules::normalize)?.takeIf { it.isNotBlank() }

        var best: YouTubeSearchCandidate? = null
        var bestScore = Int.MIN_VALUE
        for (c in candidates) {
            val s = score(c, normTitle, titleTokens, normChannel, targetDurationMs)
            if (s > bestScore) {
                bestScore = s
                best = c
            }
        }
        return if (bestScore >= MinConfidenceScore) best else null
    }

    private fun score(
        candidate: YouTubeSearchCandidate,
        normTitle: String,
        titleTokens: Set<String>,
        normChannel: String?,
        targetDurationMs: Long,
    ): Int {
        var score = 0
        val cTitle = YouTubeWatchRules.normalize(candidate.title)
        score += when {
            cTitle == normTitle -> 100
            cTitle.contains(normTitle) || normTitle.contains(cTitle) -> 75
            else -> {
                val cTokens = cTitle.split(' ').filter { it.isNotEmpty() }.toSet()
                val inter = titleTokens.intersect(cTokens).size
                val union = titleTokens.union(cTokens).size.coerceAtLeast(1)
                (inter * 60) / union
            }
        }

        if (normChannel != null && candidate.channel != null) {
            val cChannel = YouTubeWatchRules.normalize(candidate.channel)
            score += when {
                cChannel == normChannel -> 40
                cChannel.contains(normChannel) || normChannel.contains(cChannel) -> 25
                else -> -10
            }
        }

        if (targetDurationMs > 0L && candidate.durationMs > 0L) {
            val diffSec = kotlin.math.abs(targetDurationMs - candidate.durationMs) / 1000L
            score += when {
                diffSec <= 3L -> 50
                diffSec <= 15L -> 20
                diffSec > 60L -> -40
                else -> 0
            }
        }
        return score
    }

    /** Parses `"18:40"` or `"1:04:32"` into milliseconds; returns 0 on malformed text. */
    fun parseDurationMs(text: String): Long {
        val parts = text.trim().split(':').mapNotNull { it.toLongOrNull() }
        val seconds = when (parts.size) {
            2 -> parts[0] * 60L + parts[1]
            3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
            else -> return 0L
        }
        return seconds * 1000L
    }

    internal fun unescapeJson(raw: String): String = buildString(raw.length) {
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '\\' && i + 1 < raw.length) {
                when (val next = raw[i + 1]) {
                    '"', '\\', '/' -> { append(next); i += 2 }
                    'n' -> { append('\n'); i += 2 }
                    'r' -> { append('\r'); i += 2 }
                    't' -> { append('\t'); i += 2 }
                    'u' -> if (i + 5 < raw.length) {
                        val code = raw.substring(i + 2, i + 6).toIntOrNull(16)
                        if (code != null) {
                            append(code.toChar())
                            i += 6
                        } else {
                            append(ch); i++
                        }
                    } else {
                        append(ch); i++
                    }
                    else -> { append(next); i += 2 }
                }
            } else {
                append(ch)
                i++
            }
        }
    }
}