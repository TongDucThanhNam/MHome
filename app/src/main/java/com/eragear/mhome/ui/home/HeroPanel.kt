package com.eragear.mhome.ui.home

import androidx.compose.ui.unit.IntSize
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.eragear.mhome.data.apps.LaunchableApp
import com.eragear.mhome.ui.theme.HomeColors
import com.eragear.mhome.ui.theme.HomeMotion

/**
 * The hero carousel's text and button. Anchored by its bottom edge (the button), so slides with
 * more or less text all keep the button in place. [compact] (nav focused) folds away the
 * description and button, like the stock home.
 */
@Composable
fun HeroPanel(
    slide: HeroSlide,
    appOf: (String) -> LaunchableApp?,
    cta: FocusRequester,
    compact: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fold = tween<IntSize>(HomeMotion.RowsMs, easing = HomeMotion.Ease)
    val fade = tween<Float>(HomeMotion.TextMs, easing = HomeMotion.Ease)
    Column(modifier.padding(start = HomeLayout.Margin)) {
        AnimatedContent(
            targetState = slide.model,
            transitionSpec = {
                fadeIn(tween(HomeMotion.TextMs * 2, delayMillis = 80, easing = HomeMotion.Ease))
                    .togetherWith(fadeOut(tween(HomeMotion.TextMs)))
            },
            contentAlignment = Alignment.BottomStart,
            label = "heroText",
        ) { model ->
            Column(Modifier.width(HomeLayout.HeroTextWidth)) {
                ProviderLine(model, model.appPackage?.let(appOf))
                Text(
                    model.title,
                    modifier = Modifier.padding(top = 12.dp),
                    style = TextStyle(
                        fontSize = if (model.title.length > 22) 36.sp else 46.sp,
                        lineHeight = 1.15.em,
                        letterSpacing = (-0.01).em,
                    ),
                    color = HomeColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (model.meta.isNotEmpty()) {
                    Text(
                        model.meta.joinToString(" • "),
                        modifier = Modifier.padding(top = 14.dp),
                        fontSize = 16.sp,
                        color = HomeColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                model.description?.let {
                    AnimatedVisibility(
                        visible = !compact,
                        enter = expandVertically(fold, expandFrom = Alignment.Top) + fadeIn(fade),
                        exit = shrinkVertically(fold, shrinkTowards = Alignment.Top) + fadeOut(fade),
                    ) {
                        Text(
                            it,
                            modifier = Modifier.padding(top = 14.dp),
                            style = TextStyle(fontSize = 14.sp, lineHeight = 18.sp),
                            color = HomeColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = !compact,
            enter = expandVertically(fold, expandFrom = Alignment.Top) + fadeIn(fade),
            exit = shrinkVertically(fold, shrinkTowards = Alignment.Top) + fadeOut(fade),
        ) {
            Column {
                Spacer(Modifier.height(26.dp))
                // The pill sits 10 dp left of the margin so its text lines up with the text above.
                PillButton(
                    text = slide.model.cta,
                    onClick = onClick,
                    modifier = Modifier
                        .offset(x = (-10).dp)
                        .focusRequester(cta)
                        .onFocusChanged { if (it.isFocused) onFocused() },
                )
            }
        }
    }
}

/** Page dots at the right edge, level with the hero button. */
@Composable
fun HeroDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    if (count < 2) return
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) { i ->
            val color by animateColorAsState(
                if (i == current) HomeColors.TextPrimary else Color20,
                tween(HomeMotion.TextMs),
                label = "dot",
            )
            Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        }
    }
}

/**
 * The first row's focused card, shown in the header: title, the app that published it, its
 * description and meta, like the stock home's "top picks" row.
 */
@Composable
fun ImmersivePanel(model: HeroModel?, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = model,
        transitionSpec = {
            fadeIn(tween(HomeMotion.TextMs * 2, easing = HomeMotion.Ease)).togetherWith(fadeOut(tween(HomeMotion.TextMs)))
        },
        contentAlignment = Alignment.BottomStart,
        label = "immersive",
        modifier = modifier.padding(start = HomeLayout.Margin),
    ) { m ->
        if (m == null) {
            Box(Modifier.size(1.dp))
            return@AnimatedContent
        }
        Column(Modifier.width(HomeLayout.ImmersiveTextWidth)) {
            Text(
                m.title,
                style = TextStyle(fontSize = if (m.title.length > 26) 28.sp else 34.sp, lineHeight = 1.15.em),
                fontWeight = FontWeight.Medium,
                color = HomeColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                m.provider,
                modifier = Modifier.padding(top = 6.dp),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = HomeColors.TextPrimary,
                maxLines = 1,
            )
            m.description?.let {
                Text(
                    it,
                    modifier = Modifier.padding(top = 12.dp),
                    style = TextStyle(fontSize = 15.sp, lineHeight = 20.sp),
                    color = HomeColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (m.meta.isNotEmpty()) {
                Text(
                    buildAnnotatedString {
                        m.meta.forEachIndexed { i, part ->
                            if (i > 0) withStyle(SpanStyle(color = HomeColors.TextTertiary)) { append("  •  ") }
                            append(part)
                        }
                    },
                    modifier = Modifier.padding(top = 12.dp),
                    fontSize = 15.sp,
                    color = HomeColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** App icon and name above the hero title, where the stock home shows a provider logo. */
@Composable
private fun ProviderLine(model: HeroModel, app: LaunchableApp?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (app != null) AppIcon(app, Modifier.size(26.dp)) else BrandMark(Modifier.size(26.dp))
        Text(
            model.provider,
            fontSize = 19.sp,
            fontWeight = FontWeight.Medium,
            color = HomeColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private val Color20 = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.2f)
