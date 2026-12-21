package com.eragear.mhome.ui.home

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.eragear.mhome.data.tv.CardShape

/**
 * Layout numbers measured on the stock Google TV home of the dev TV (1920 × 1080 px = 960 × 540 dp),
 * see docs/design/design-language.md, "Layout". Positions are from the top of the screen.
 */
object HomeLayout {
    val Margin = 58.dp

    // Top navigation
    val NavTop = 32.dp
    val NavHeight = 43.dp
    val Avatar = 38.dp
    val NavButton = 35.dp
    val ClockEnd = 59.dp

    // Where the rows' title band starts in each state (title text is centered in the band).
    /** Hero showing: only the first row's title and the top of its cards peek in. */
    val RowsTopHero = 459.dp
    /** Nav focused: the hero folds to provider, title and meta, so the apps row shows too. */
    val RowsTopNav = 291.dp
    /** First row focused: the header shows that card above it. */
    val RowsTopImmersive = 322.dp
    /** Any other row focused: that row sits near the top. */
    val RowsTopFocused = 73.dp
    /** The button (40) and the space under it. */
    val FooterHeight = 64.dp

    val RowTitleBand = 24.dp
    val TitleToCards = 12.dp
    val TitleToCardsFocused = 23.dp
    val RowBottom = 25.dp
    val RowBottomFocused = 36.dp
    /** Under the first row while the nav has focus: the apps title tucks right under the cards. */
    val RowBottomCompact = 4.dp
    /** Two caption lines under cards of the focused row. */
    val Caption = 42.dp
    /** App name under round icons of the focused apps row. */
    val AppLabel = 28.dp

    val CardGap = 20.dp
    val AppGap = 15.dp
    val AppIcon = 76.dp
    val CardRadius = 12.dp
    val SmallCardRadius = 10.dp
    val Ring = 2.dp
    val RingGap = 2.dp

    // Header anchors: blocks grow upward from these bottom edges.
    val HeroBottom = 430.dp
    val HeroBottomCompact = 268.dp
    val ImmersiveBottom = 298.dp
    val HeroTextWidth = 430.dp
    val ImmersiveTextWidth = 470.dp

    /** The header art box in the top-right corner; poster or square art stands as tall as it. */
    val ArtWidth = 690.dp
    val ArtHeight = 388.dp

    /**
     * Space under the row just above the focused one (content bottom to the focused row's title
     * band), measured on the stock home. It is larger than between other rows and differs by kind.
     */
    fun rowBottomAboveFocus(kind: RowKind): Dp = when (kind) {
        RowKind.Immersive -> 53.dp
        RowKind.Apps -> 42.dp
        RowKind.Cards, RowKind.Footer -> 59.dp
    }

    fun cardSize(kind: RowKind, shape: CardShape): DpSize = when (kind) {
        RowKind.Immersive -> when (shape) {
            CardShape.Thumb -> DpSize(153.dp, 86.dp)
            CardShape.Poster -> DpSize(96.dp, 144.dp)
            CardShape.Square -> DpSize(110.dp, 110.dp)
        }
        else -> when (shape) {
            CardShape.Thumb -> DpSize(196.dp, 110.dp)
            CardShape.Poster -> DpSize(110.dp, 165.dp)
            CardShape.Square -> DpSize(130.dp, 130.dp)
        }
    }
}
