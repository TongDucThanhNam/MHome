package com.eragear.mhome.data.tv

/** Card shapes from docs/design/design-language.md; the size table lives there. */
enum class CardShape { Thumb, Poster, Square }

/** What the hero draws behind its text. */
sealed interface Backdrop {
    /** 16:9-ish art that can fill the screen. */
    data class Full(val uri: String) : Backdrop

    /** Square or poster art: blurred into a color field, plus a crisp cover of [shape]. */
    data class Soft(val uri: String, val shape: CardShape) : Backdrop

    /** Nothing to show: the neutral brand backdrop. */
    data object Ambient : Backdrop
}

/**
 * Picks art and card shapes from TvContract aspect ratios. Pure, so it is unit tested; the
 * aspect-ratio constants are listed in docs/platform/tvprovider.md ("Constants worth knowing").
 */
object TvArt {
    private const val RATIO_1_1 = 3
    private const val RATIO_2_3 = 4
    private const val RATIO_MOVIE_POSTER = 5
    private const val RATIO_3_4 = 6

    fun shapeOf(aspectRatio: Int?): CardShape = when (aspectRatio) {
        RATIO_2_3, RATIO_MOVIE_POSTER, RATIO_3_4 -> CardShape.Poster
        RATIO_1_1 -> CardShape.Square
        else -> CardShape.Thumb
    }

    /** Image and shape for a channel card: the poster if there is one, else the thumbnail. */
    fun card(art: Artwork): Pair<String?, CardShape> = when {
        art.posterUri != null -> art.posterUri to shapeOf(art.posterAspectRatio)
        art.thumbnailUri != null -> art.thumbnailUri to shapeOf(art.thumbnailAspectRatio)
        else -> null to shapeOf(art.posterAspectRatio)
    }

    /** Image for the always-16:9 Continue watching card: prefer art that is already wide. */
    fun wide(art: Artwork): String? = wideOnly(art) ?: art.posterUri ?: art.thumbnailUri

    /** Never stretch square or poster art across a 16:9 screen. */
    fun backdrop(art: Artwork): Backdrop {
        wideOnly(art)?.let { return Backdrop.Full(it) }
        art.posterUri?.let { return Backdrop.Soft(it, shapeOf(art.posterAspectRatio)) }
        art.thumbnailUri?.let { return Backdrop.Soft(it, shapeOf(art.thumbnailAspectRatio)) }
        return Backdrop.Ambient
    }

    /** A missing aspect ratio counts as 16:9, the TvContract default. */
    private fun wideOnly(art: Artwork): String? =
        art.thumbnailUri?.takeIf { shapeOf(art.thumbnailAspectRatio) == CardShape.Thumb }
            ?: art.posterUri?.takeIf { shapeOf(art.posterAspectRatio) == CardShape.Thumb }
}
