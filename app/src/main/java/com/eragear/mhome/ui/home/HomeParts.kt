package com.eragear.mhome.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.eragear.mhome.data.apps.LaunchableApp
import com.eragear.mhome.ui.theme.HomeColors
import com.eragear.mhome.ui.theme.HomeMotion

/**
 * A focusable card: grows when focused and gets a light ring with a small gap around it, as on the
 * stock Google TV home. Built directly on Box + combinedClickable (not tv-material Surface) and
 * reads [progress] only inside graphicsLayer / drawWithContent so focus animation triggers zero
 * recompositions and zero relayouts.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FocusCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(HomeLayout.CardRadius),
    cornerRadius: Dp = HomeLayout.CardRadius,
    focusedScale: Float = 1.08f,
    container: Color = HomeColors.Placeholder,
    onLongClick: (() -> Unit)? = null,
    onFocusChange: (Boolean) -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val progress = animateFloatAsState(
        if (focused) 1f else 0f,
        tween(HomeMotion.FocusMs, easing = HomeMotion.Ease),
        label = "focus",
    )
    val interaction = remember { MutableInteractionSource() }
    val round = shape == CircleShape
    Box(
        modifier = modifier
            .onFocusChanged {
                if (it.isFocused != focused) {
                    focused = it.isFocused
                    onFocusChange(it.isFocused)
                }
            }
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .graphicsLayer {
                val p = progress.value
                val s = 1f + (focusedScale - 1f) * p
                scaleX = s
                scaleY = s
            }
            .drawWithContent {
                drawContent()
                val p = progress.value
                if (p <= 0.001f) return@drawWithContent
                val stroke = HomeLayout.Ring.toPx()
                val out = HomeLayout.RingGap.toPx() + stroke / 2
                val color = HomeColors.FocusRing.copy(alpha = p)
                if (round) {
                    drawCircle(color, radius = size.minDimension / 2 + out, style = Stroke(stroke))
                } else {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(-out, -out),
                        size = Size(size.width + 2 * out, size.height + 2 * out),
                        cornerRadius = CornerRadius(cornerRadius.toPx() + out),
                        style = Stroke(stroke),
                    )
                }
            },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(shape)
                .background(container),
            content = content,
        )
    }
}
/** Light pill when focused, translucent otherwise: hero button, menu entries. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    fontSize: Float = 17f,
    idle: Color = HomeColors.Pill,
    focusedScale: Float = 1.04f,
    startPadding: Dp = 22.dp,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(height),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(50)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = focusedScale),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = idle,
            contentColor = HomeColors.TextPrimary,
            focusedContainerColor = HomeColors.FocusFill,
            focusedContentColor = HomeColors.OnFocus,
            pressedContainerColor = HomeColors.FocusFill,
            pressedContentColor = HomeColors.OnFocus,
        ),
    ) {
        Text(
            text,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = startPadding, end = 22.dp),
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** An app's icon filling a circle (the bitmap is already unmasked, LaunchableAppsSource). */
@Composable
fun AppIcon(app: LaunchableApp?, modifier: Modifier = Modifier) {
    val icon = app?.icon
    Box(modifier.clip(CircleShape).background(HomeColors.IconBackdrop)) {
        if (icon != null) {
            val image = remember(icon) { icon.asImageBitmap() }
            Image(image, contentDescription = app.label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            BrandMark(Modifier.fillMaxSize())
        }
    }
}

/** The app's TV banner, or its icon on a quiet tile when it ships none. */
@Composable
fun AppBanner(app: LaunchableApp, modifier: Modifier = Modifier) {
    val banner = app.banner
    Box(modifier.background(HomeColors.IconBackdrop), contentAlignment = Alignment.Center) {
        if (banner != null) {
            val image = remember(banner) { banner.asImageBitmap() }
            Image(image, contentDescription = app.label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            AppIcon(app, Modifier.size(56.dp))
        }
    }
}

/** MHome's mark: a gradient disc with a dark triangle, drawn rather than shipped as an asset. */
@Composable
fun BrandMark(modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(CircleShape)
            .background(HomeColors.Background)
            .drawBehind {
                val w = size.width
                val h = size.height
                drawCircle(
                    Brush.linearGradient(listOf(HomeColors.BrandStart, HomeColors.BrandEnd), Offset.Zero, Offset(w, h)),
                    radius = w * 0.28f,
                )
                val path = Path().apply {
                    moveTo(w * 0.5f, h * 0.333f)
                    lineTo(w * 0.63f, h * 0.63f)
                    lineTo(w * 0.37f, h * 0.63f)
                    close()
                }
                drawPath(path, HomeColors.Background)
            },
    )
}

/**
 * A height read at layout time. An animated height passed this way relayouts its node each frame
 * without recomposing anything, which matters on TV CPUs (docs/design/design-language.md, "Motion").
 */
fun Modifier.animatedHeight(height: () -> Dp): Modifier = layout { measurable, constraints ->
    val h = height().roundToPx().coerceAtLeast(0)
    val placeable = measurable.measure(constraints.copy(minHeight = h, maxHeight = h))
    layout(placeable.width, h) { placeable.place(0, 0) }
}

/**
 * Takes [height] of room in its parent while its content keeps its own height, drawn from the top
 * and allowed to overflow. The content is measured with the same constraints every frame, so a
 * LazyRow inside is not measured again while the room animates (that was the largest cost per
 * frame on the dev TV). Content that must not show outside needs its own fade or clip.
 */
fun Modifier.revealHeight(height: () -> Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    val h = height().roundToPx().coerceAtLeast(0)
    layout(placeable.width, h) { placeable.place(0, 0) }
}

/** [animatedHeight] for widths. */
fun Modifier.animatedWidth(width: () -> Dp): Modifier = layout { measurable, constraints ->
    val w = width().roundToPx().coerceAtLeast(0)
    val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
    layout(w, placeable.height) { placeable.place(0, 0) }
}
