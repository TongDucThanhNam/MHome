package com.eragear.mhome.ui.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** MHome's own line icons on a 24-unit grid. Tint them with `Icon`. */
object HomeIcons {
    val Search = stroke("Search", "M17 10.5a6.5 6.5 0 1 1-13 0a6.5 6.5 0 1 1 13 0z", "M15.2 15.2L20 20")
    val Input = stroke(
        "Input",
        "M5 5h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z",
        "M8 21h8M12 17v4M10 9l2 2 2-2",
    )
    val Settings = stroke(
        "Settings",
        "M15 12a3 3 0 1 1-6 0a3 3 0 1 1 6 0z",
        "M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21" +
            "a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 " +
            ".3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 " +
            "2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 " +
            "1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 " +
            "0 0 0-1.5 1z",
    )
    val Plus = stroke("Plus", "M12 5v14M5 12h14")
    /** Two opposed arrows: "rearrange". */
    val Reorder = stroke("Reorder", "M4 8h14M14 4l4 4-4 4", "M20 16H6M10 12l-4 4 4 4")
    val ChevronUp = stroke("ChevronUp", "M6 15l6-6 6 6")
    val ChevronDown = stroke("ChevronDown", "M6 9l6 6 6-6")
    val ChevronLeft = stroke("ChevronLeft", "M15 6l-6 6 6 6")
    val ChevronRight = stroke("ChevronRight", "M9 6l6 6-6 6")
    val Check = stroke("Check", "M5 12.5l4.5 4.5L19 7.5")
    val History = stroke("History", "M3 12a9 9 0 1 0 3-6.7L3 8", "M3 3v5h5", "M12 7v5l3 2")
    val Subscriptions = stroke("Subscriptions", "M4 10h16a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2v-6a2 2 0 0 1 2-2z", "M6 6h12", "M9 3h6", "M10.5 13l4.5 2.5-4.5 2.5z")

    private fun stroke(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach { d ->
                addPath(
                    pathData = addPathNodes(d),
                    stroke = SolidColor(Color.White),
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}
