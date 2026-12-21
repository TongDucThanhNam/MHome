package com.eragear.mhome.data.tv

/** A row an app published with the standard preview-channel API (TvContract.Channels, TYPE_PREVIEW). */
data class PreviewChannel(
    val id: Long,
    val packageName: String,
    val displayName: String,
    /** Set by the *system* launcher after user approval. Google TV never approves, so do not filter on it. */
    val browsable: Boolean,
    val appLinkUri: String?,
    /** The app's own id for the channel, if it set one; survives the app re-creating its channels. */
    val internalProviderId: String? = null,
)

/**
 * The two images a program can carry. They are kept apart on purpose: the hero prefers the 16:9
 * thumbnail as a backdrop while cards use the poster (docs/design/design-language.md, "Backdrop and hero").
 */
data class Artwork(
    val posterUri: String? = null,
    /** TvContract ASPECT_RATIO_* or null when the app did not say. */
    val posterAspectRatio: Int? = null,
    val thumbnailUri: String? = null,
    val thumbnailAspectRatio: Int? = null,
)

/** One card inside a [PreviewChannel] (TvContract.PreviewPrograms). */
data class PreviewProgram(
    val id: Long,
    val packageName: String,
    val channelId: Long,
    val title: String,
    /** TvContract.PreviewPrograms.TYPE_* or null. */
    val type: Int? = null,
    val shortDescription: String? = null,
    val longDescription: String? = null,
    val durationMs: Long = 0,
    val art: Artwork = Artwork(),
    val intentUri: String? = null,
    val weight: Int = 0,
    /** False once the user removed the card; the publishing app should delete it. */
    val browsable: Boolean = true,
)

/** A "continue watching" entry (TvContract.WatchNextPrograms). */
data class WatchNextProgram(
    val id: Long,
    val packageName: String,
    val title: String,
    val episodeTitle: String? = null,
    val type: Int? = null,
    /** TvContract.WatchNextPrograms.WATCH_NEXT_TYPE_*. */
    val watchNextType: Int = 0,
    val lastEngagementUtcMs: Long = 0,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val shortDescription: String? = null,
    val longDescription: String? = null,
    val art: Artwork = Artwork(),
    val intentUri: String? = null,
    val browsable: Boolean = true,
)

/** Everything the launcher could read from TvProvider in one pass. */
data class TvSnapshot(
    val channels: List<PreviewChannel>,
    val programs: List<PreviewProgram>,
    val watchNext: List<WatchNextProgram>,
)

data class ChannelRow(
    val channel: PreviewChannel,
    val programs: List<PreviewProgram>,
)
