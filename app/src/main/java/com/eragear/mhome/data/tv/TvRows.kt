package com.eragear.mhome.data.tv

/**
 * Turns raw TvProvider rows into launcher rows. Pure so it can be unit tested; see
 * docs/platform/tvprovider.md for why each rule exists.
 */
object TvRows {

    /**
     * @param launchable packages that are still installed with a TV launcher entry. Rows from
     *   uninstalled apps can linger in TvProvider, so anything else is dropped. Null keeps everything.
     */
    fun channelRows(snapshot: TvSnapshot, launchable: Set<String>? = null, maxProgramsPerRow: Int = 20): List<ChannelRow> {
        val programsByChannel = snapshot.programs
            .asSequence()
            .filter { it.browsable && it.title.isNotBlank() }
            .groupBy { it.channelId }

        return snapshot.channels
            .asSequence()
            .filter { launchable == null || it.packageName in launchable }
            .mapNotNull { channel ->
                val programs = programsByChannel[channel.id]
                    // A card always belongs to the app that owns its channel; ignore anything else.
                    ?.filter { it.packageName == channel.packageName }
                    ?.sortedByDescending { it.weight }
                    ?.take(maxProgramsPerRow)
                    .orEmpty()
                if (programs.isEmpty()) null else ChannelRow(channel, programs)
            }
            .sortedWith(compareBy({ it.channel.packageName }, { it.channel.id }))
            .toList()
    }

    fun continueWatching(snapshot: TvSnapshot, launchable: Set<String>? = null, max: Int = 20): List<WatchNextProgram> =
        snapshot.watchNext
            .asSequence()
            .filter { it.browsable && it.title.isNotBlank() }
            .filter { launchable == null || it.packageName in launchable }
            .sortedByDescending { it.lastEngagementUtcMs }
            .take(max)
            .toList()

    /** 0f..1f progress for a card's bar, or null when the app did not report a duration. */
    fun progress(item: WatchNextProgram): Float? =
        if (item.durationMs <= 0) null else (item.positionMs.toFloat() / item.durationMs).coerceIn(0f, 1f)
}
