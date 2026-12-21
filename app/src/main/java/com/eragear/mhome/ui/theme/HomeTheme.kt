package com.eragear.mhome.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.ProvideTextStyle
import androidx.tv.material3.darkColorScheme
import com.eragear.mhome.R

/**
 * Colors sampled from the stock Google TV home on the dev TV (docs/design/design-language.md,
 * "Palette"). Surfaces are translucent white so they pick up the ambient tint behind them.
 */
object HomeColors {
    val Background = Color(0xFF0E0E0F)

    /** Titles, focused labels, the CTA and focused pills. A very light blue, not pure white. */
    val TextPrimary = Color(0xFFE4F3FF)
    /** Descriptions and card subtitles. */
    val TextSecondary = Color(0xFFB6C2CC)
    /** Row titles, idle labels and the clock. */
    val TextTertiary = Color(0xFF8F99A1)
    /** Idle tab text in the navigation pill. */
    val TextTab = Color(0xFFB0B4B6)
    /** Text on a focused (light) pill or button. */
    val OnFocus = Color(0xFF001222)

    val FocusFill = TextPrimary
    val FocusRing = Color(0xFFC6C9D0)
    val Pill = Color.White.copy(alpha = 0.10f)
    val PillSelected = Color.White.copy(alpha = 0.18f)
    val Tile = Color.White.copy(alpha = 0.07f)
    val MenuItem = Color.White.copy(alpha = 0.05f)
    val Placeholder = Color(0xFF1D1E21)
    val IconBackdrop = Color(0xFF2B2D31)

    /** MHome's own mark (ic_launcher.xml gradient). */
    val BrandStart = Color(0xFF7B8CFF)
    val BrandEnd = Color(0xFFC46CFF)
}

/** Motion tokens from the design doc's "Motion" table. */
object HomeMotion {
    val Ease = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    const val FocusMs = 120
    const val RowsMs = 260
    const val TextMs = 140
    const val BackdropMs = 280
    const val HeroDebounceMs = 110L
    /** How long the header waits for new art before switching anyway. */
    const val ArtWaitMs = 600L
    /** The hero carousel advances on its own while it is on screen and untouched. */
    const val CarouselMs = 9_000L
}

/**
 * Google Sans (SIL OFL 1.1, see assets/licenses/GoogleSans-OFL.txt): the face the stock Google TV
 * home uses. Bundled as three subset static weights, about 128 KB each.
 */
val GoogleSans = FontFamily(
    Font(R.font.google_sans_regular, FontWeight.Normal),
    Font(R.font.google_sans_medium, FontWeight.Medium),
    Font(R.font.google_sans_bold, FontWeight.Bold),
)

@Composable
fun HomeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = HomeColors.TextPrimary,
            onPrimary = HomeColors.OnFocus,
            background = HomeColors.Background,
            surface = HomeColors.Background,
            onBackground = HomeColors.TextPrimary,
            onSurface = HomeColors.TextPrimary,
        ),
    ) {
        // Color goes through LocalContentColor, not the text style: a style color would override
        // the dark text that focused pills and tabs set for their light fill.
        CompositionLocalProvider(LocalContentColor provides HomeColors.TextPrimary) {
            ProvideTextStyle(TextStyle(fontFamily = GoogleSans), content)
        }
    }
}
