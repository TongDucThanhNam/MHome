package com.eragear.mhome.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.eragear.mhome.data.tv.Backdrop
import com.eragear.mhome.data.tv.CardShape
import com.eragear.mhome.ui.image.HomeImages
import com.eragear.mhome.ui.theme.HomeColors
import com.eragear.mhome.ui.theme.HomeMotion

/**
 * The header art: a 16:9 box in the top-right corner that melts into the plain background to the
 * left (under the text) and toward the rows, like the first M1 look the owner preferred. Apps'
 * program art is often a small thumbnail with letterbox bars and text burned in; stretched across
 * the whole screen it turned blurry and fought the hero title (docs/design/design-language.md,
 * "Header states").
 *
 * The box is one offscreen layer: once a picture has settled it is a single cached texture, so
 * sliding rows or fading the header never re-renders it, and an idle home draws nothing.
 */
@Composable
fun ArtLayer(backdrop: Backdrop?, alpha: () -> Float) {
    // The picture on top fades in over the one below; older ones are dropped once it is opaque.
    val layers = remember { mutableStateListOf<Backdrop>() }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(backdrop) {
        val target = backdrop ?: return@LaunchedEffect
        if (layers.lastOrNull() == target) return@LaunchedEffect
        layers.remove(target)
        while (layers.size > 1) layers.removeAt(0)
        layers.add(target)
        fade.snapTo(if (layers.size == 1) 1f else 0f)
        fade.animateTo(1f, tween(HomeMotion.BackdropMs, easing = HomeMotion.Ease))
        while (layers.size > 1) layers.removeAt(0)
    }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .size(HomeLayout.ArtWidth, HomeLayout.ArtHeight)
                .drawWithContent { if (alpha() > 0.002f) drawContent() }
                .graphicsLayer {
                    val a = alpha()
                    this.alpha = a
                    compositingStrategy = if (a < 0.998f) CompositingStrategy.ModulateAlpha else CompositingStrategy.Auto
                },
        ) {
            layers.forEachIndexed { index, layer ->
                key(layer) {
                    val top = index == layers.lastIndex
                    ArtPicture(
                        layer,
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                this.alpha = if (top) fade.value else 1f
                                compositingStrategy = CompositingStrategy.ModulateAlpha
                            },
                    )
                }
            }
            Fades()
        }
    }
}

@Composable
private fun ArtPicture(backdrop: Backdrop, modifier: Modifier) {
    val context = LocalContext.current
    when (backdrop) {
        // Centered crop: a 4:3 thumbnail that letterboxes 16:9 video loses its bars evenly.
        is Backdrop.Full -> AsyncImage(
            model = remember(backdrop.uri) { HomeImages.backdrop(context, backdrop.uri) },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center,
            modifier = modifier,
        )
        // Poster or square art: never stretched. Its colors, blurred, fill the box, and the
        // picture itself stands sharp at the box's right edge, fading into them.
        is Backdrop.Soft -> Box(modifier) {
            AsyncImage(
                model = remember(backdrop.uri) { HomeImages.soft(context, backdrop.uri) },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = SoftFilter,
                filterQuality = FilterQuality.High,
                modifier = Modifier.fillMaxSize(),
            )
            Cover(backdrop)
        }
        Backdrop.Ambient -> Box(modifier)
    }
}

@Composable
private fun BoxScope.Cover(soft: Backdrop.Soft) {
    val context = LocalContext.current
    val height = HomeLayout.ArtHeight
    val width = if (soft.shape == CardShape.Poster) height * 2 / 3 else height
    AsyncImage(
        model = remember(soft.uri) { HomeImages.cover(context, soft.uri) },
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .align(Alignment.TopEnd)
            .size(width, height)
            // A small layer, drawn once per picture: the mask needs it.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val left = Brush.horizontalGradient(0f to Color.Transparent, 0.45f to Color.Black, endX = size.width)
                onDrawWithContent {
                    drawContent()
                    drawRect(left, blendMode = BlendMode.DstIn)
                }
            },
    )
}

/**
 * The box's edges, drawn in the background color: gone on the left (0 → 48% of the width) and at
 * the bottom (45% → 100% of the height), dimmed at the top under the clock.
 */
@Composable
private fun Fades() {
    Box(
        Modifier
            .fillMaxSize()
            .drawWithCache {
                val bg = HomeColors.Background
                val left = Brush.horizontalGradient(
                    0f to bg,
                    0.2f to bg.copy(alpha = 0.75f),
                    0.48f to Color.Transparent,
                    endX = size.width,
                )
                val bottom = Brush.verticalGradient(
                    0.45f to Color.Transparent,
                    0.8f to bg.copy(alpha = 0.75f),
                    1f to bg,
                    endY = size.height,
                )
                val topHeight = 96.dp.toPx()
                val top = Brush.verticalGradient(0f to bg.copy(alpha = 0.55f), 1f to Color.Transparent, endY = topHeight)
                onDrawBehind {
                    drawRect(left)
                    drawRect(bottom)
                    drawRect(top, size = Size(size.width, topHeight))
                }
            },
    )
}

/** Saturate 1.3, brightness 0.6: keeps the blurred field rich but dark. */
private val SoftFilter = ColorFilter.colorMatrix(
    ColorMatrix().apply {
        setToSaturation(1.3f)
        timesAssign(
            ColorMatrix(
                floatArrayOf(
                    0.6f, 0f, 0f, 0f, 0f,
                    0f, 0.6f, 0f, 0f, 0f,
                    0f, 0f, 0.6f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        )
    },
)
