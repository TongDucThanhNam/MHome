package com.eragear.mhome.data.tv

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import androidx.tvprovider.media.tv.TvContractCompat

/**
 * Reads the standard home-screen data every TV app can publish. Requires READ_TV_LISTINGS;
 * without it TvProvider silently returns only rows owned by this package (i.e. nothing).
 */
class TvProviderSource(private val resolver: ContentResolver) {

    fun snapshot(): TvSnapshot = TvSnapshot(
        channels = readChannels(),
        programs = readPrograms(),
        watchNext = readWatchNext(),
    )

    private fun readChannels(): List<PreviewChannel> =
        resolver.queryAll(TvContractCompat.Channels.CONTENT_URI, ChannelProjection) { c ->
            // The same table also holds tuner/EPG channels from TV inputs; keep app rows only.
            if (c.string(Col.TYPE) != TvContractCompat.Channels.TYPE_PREVIEW) return@queryAll null
            PreviewChannel(
                id = c.long(Col.ID) ?: return@queryAll null,
                packageName = c.string(Col.PACKAGE) ?: return@queryAll null,
                displayName = c.string(Col.DISPLAY_NAME).orEmpty(),
                browsable = c.int(Col.BROWSABLE) == 1,
                appLinkUri = c.string(Col.APP_LINK_URI),
                internalProviderId = c.string(Col.INTERNAL_PROVIDER_ID),
            )
        }

    private fun readPrograms(): List<PreviewProgram> =
        resolver.queryAll(TvContractCompat.PreviewPrograms.CONTENT_URI, ProgramProjection) { c ->
            PreviewProgram(
                id = c.long(Col.ID) ?: return@queryAll null,
                packageName = c.string(Col.PACKAGE) ?: return@queryAll null,
                channelId = c.long(Col.CHANNEL_ID) ?: return@queryAll null,
                title = c.string(Col.TITLE).orEmpty(),
                type = c.int(Col.TYPE),
                shortDescription = c.string(Col.SHORT_DESCRIPTION),
                longDescription = c.string(Col.LONG_DESCRIPTION),
                durationMs = c.long(Col.DURATION) ?: 0L,
                art = c.artwork(),
                intentUri = c.string(Col.INTENT_URI),
                weight = c.int(Col.WEIGHT) ?: 0,
                browsable = c.int(Col.BROWSABLE) != 0,
            )
        }

    private fun readWatchNext(): List<WatchNextProgram> =
        resolver.queryAll(TvContractCompat.WatchNextPrograms.CONTENT_URI, WatchNextProjection) { c ->
            WatchNextProgram(
                id = c.long(Col.ID) ?: return@queryAll null,
                packageName = c.string(Col.PACKAGE) ?: return@queryAll null,
                title = c.string(Col.TITLE).orEmpty(),
                episodeTitle = c.string(Col.EPISODE_TITLE),
                type = c.int(Col.TYPE),
                watchNextType = c.int(Col.WATCH_NEXT_TYPE) ?: TvContractCompat.WatchNextPrograms.WATCH_NEXT_TYPE_CONTINUE,
                lastEngagementUtcMs = c.long(Col.LAST_ENGAGEMENT) ?: 0L,
                positionMs = c.long(Col.LAST_POSITION) ?: 0L,
                durationMs = c.long(Col.DURATION) ?: 0L,
                shortDescription = c.string(Col.SHORT_DESCRIPTION),
                longDescription = c.string(Col.LONG_DESCRIPTION),
                art = c.artwork(),
                intentUri = c.string(Col.INTENT_URI),
                browsable = c.int(Col.BROWSABLE) != 0,
            )
        }

    /** Column names are part of the public android.media.tv.TvContract API. */
    private object Col {
        const val ID = "_id"
        const val PACKAGE = "package_name"
        const val TYPE = "type"
        const val DISPLAY_NAME = "display_name"
        const val BROWSABLE = "browsable"
        const val APP_LINK_URI = "app_link_intent_uri"
        const val INTERNAL_PROVIDER_ID = "internal_provider_id"
        const val CHANNEL_ID = "channel_id"
        const val TITLE = "title"
        const val EPISODE_TITLE = "episode_title"
        const val SHORT_DESCRIPTION = "short_description"
        const val LONG_DESCRIPTION = "long_description"
        const val POSTER_ART_URI = "poster_art_uri"
        const val THUMBNAIL_URI = "thumbnail_uri"
        const val POSTER_ART_ASPECT_RATIO = "poster_art_aspect_ratio"
        const val THUMBNAIL_ASPECT_RATIO = "thumbnail_aspect_ratio"
        const val INTENT_URI = "intent_uri"
        const val WEIGHT = "weight"
        const val WATCH_NEXT_TYPE = "watch_next_type"
        const val LAST_ENGAGEMENT = "last_engagement_time_utc_millis"
        const val LAST_POSITION = "last_playback_position_millis"
        const val DURATION = "duration_millis"
    }

    private companion object {
        val ChannelProjection = arrayOf(Col.ID, Col.PACKAGE, Col.TYPE, Col.DISPLAY_NAME, Col.BROWSABLE, Col.APP_LINK_URI, Col.INTERNAL_PROVIDER_ID)
        val ArtColumns = arrayOf(Col.POSTER_ART_URI, Col.POSTER_ART_ASPECT_RATIO, Col.THUMBNAIL_URI, Col.THUMBNAIL_ASPECT_RATIO)
        val ProgramProjection = arrayOf(
            Col.ID, Col.PACKAGE, Col.CHANNEL_ID, Col.TITLE, Col.TYPE, Col.SHORT_DESCRIPTION, Col.LONG_DESCRIPTION,
            Col.DURATION, Col.INTENT_URI, Col.WEIGHT, Col.BROWSABLE, *ArtColumns,
        )
        val WatchNextProjection = arrayOf(
            Col.ID, Col.PACKAGE, Col.TITLE, Col.EPISODE_TITLE, Col.TYPE, Col.WATCH_NEXT_TYPE, Col.LAST_ENGAGEMENT,
            Col.LAST_POSITION, Col.DURATION, Col.SHORT_DESCRIPTION, Col.LONG_DESCRIPTION, Col.INTENT_URI,
            Col.BROWSABLE, *ArtColumns,
        )
    }

    private fun Cursor.artwork() = Artwork(
        posterUri = string(Col.POSTER_ART_URI)?.takeIf { it.isNotBlank() },
        posterAspectRatio = int(Col.POSTER_ART_ASPECT_RATIO),
        thumbnailUri = string(Col.THUMBNAIL_URI)?.takeIf { it.isNotBlank() },
        thumbnailAspectRatio = int(Col.THUMBNAIL_ASPECT_RATIO),
    )
}

// TvProvider throws SecurityException for any selection from callers without ACCESS_ALL_EPG_DATA
// (system launchers only), so always query unfiltered and filter in memory.
private inline fun <T : Any> ContentResolver.queryAll(
    uri: Uri,
    projection: Array<String>,
    map: (Cursor) -> T?,
): List<T> = query(uri, projection, null, null, null)?.use { cursor ->
    buildList { while (cursor.moveToNext()) map(cursor)?.let(::add) }
}.orEmpty()

private fun Cursor.index(name: String): Int? = getColumnIndex(name).takeIf { it >= 0 && !isNull(it) }
private fun Cursor.string(name: String): String? = index(name)?.let(::getString)
private fun Cursor.long(name: String): Long? = index(name)?.let(::getLong)
private fun Cursor.int(name: String): Int? = index(name)?.let(::getInt)
