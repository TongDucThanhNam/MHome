package com.eragear.mhome.ui.image

import android.content.Context
import android.graphics.Bitmap
import androidx.core.graphics.scale
import coil.imageLoader
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Size
import coil.transform.Transformation
import com.eragear.mhome.data.tv.Backdrop

/**
 * Image requests whose decode size is capped to what the TV displays. Combined with RGB_565 in
 * MHomeApp, this cuts texture memory and GPU upload bandwidth drastically on 2 GB TVs.
 */
object HomeImages {

    /** Top-right art box (690 x 388 dp behind fades). 960 x 540 RGB_565 is ~1 MB vs 3.7 MB ARGB. */
    fun backdrop(context: Context, uri: String): ImageRequest = ImageRequest.Builder(context)
        .data(uri)
        .size(960, 540)
        .precision(Precision.INEXACT)
        .build()

    /** Card art capped to the card's actual pixel dimensions so 720p/1500px posters never bloat RAM. */
    fun card(context: Context, uri: String, widthPx: Int, heightPx: Int): ImageRequest =
        ImageRequest.Builder(context)
            .data(uri)
            .size(widthPx.coerceAtLeast(64), heightPx.coerceAtLeast(64))
            .precision(Precision.INEXACT)
            .build()

    /**
     * Square or poster art as a color field: decoded tiny and blurred once on the CPU. Scaling a
     * 24 px image up to the screen is far cheaper than a live full-screen blur on a TV GPU.
     */
    fun soft(context: Context, uri: String): ImageRequest = ImageRequest.Builder(context)
        .data(uri)
        .size(96, 96)
        .precision(Precision.INEXACT)
        .allowHardware(false)
        .transformations(SoftField)
        .build()

    /** Poster or square art standing sharp at the header's right edge (~388 dp tall). */
    fun cover(context: Context, uri: String): ImageRequest = ImageRequest.Builder(context)
        .data(uri)
        .size(540, 780)
        .precision(Precision.INEXACT)
        .build()

    suspend fun preload(context: Context, backdrop: Backdrop) {
        when (backdrop) {
            is Backdrop.Full -> context.imageLoader.execute(backdrop(context, backdrop.uri))
            is Backdrop.Soft -> {
                context.imageLoader.execute(soft(context, backdrop.uri))
                context.imageLoader.execute(cover(context, backdrop.uri))
            }
            Backdrop.Ambient -> Unit
        }
    }

    private object SoftField : Transformation {
        override val cacheKey = "mhome.softField.v1"

        override suspend fun transform(input: Bitmap, size: Size): Bitmap {
            val w = FieldSize
            val h = (FieldSize * input.height / input.width.coerceAtLeast(1)).coerceIn(8, FieldSize * 2)
            val small = input.scale(w, h, filter = true).copy(Bitmap.Config.ARGB_8888, true)
            val pixels = IntArray(w * h)
            small.getPixels(pixels, 0, w, 0, 0, w, h)
            repeat(2) { boxBlur(pixels, w, h, radius = 3) }
            small.setPixels(pixels, 0, w, 0, 0, w, h)
            return small
        }

        private const val FieldSize = 24

        /** Separable box blur over packed ARGB pixels; two passes approximate a Gaussian. */
        private fun boxBlur(px: IntArray, w: Int, h: Int, radius: Int) {
            val tmp = IntArray(px.size)
            pass(px, tmp, w, h, radius, horizontal = true)
            pass(tmp, px, w, h, radius, horizontal = false)
        }

        private fun pass(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int, horizontal: Boolean) {
            val lines = if (horizontal) h else w
            val len = if (horizontal) w else h
            for (line in 0 until lines) {
                for (i in 0 until len) {
                    var a = 0; var red = 0; var g = 0; var b = 0; var n = 0
                    for (k in -r..r) {
                        val j = (i + k).coerceIn(0, len - 1)
                        val c = if (horizontal) src[line * w + j] else src[j * w + line]
                        a += c ushr 24; red += c shr 16 and 0xFF; g += c shr 8 and 0xFF; b += c and 0xFF; n++
                    }
                    val out = (a / n shl 24) or (red / n shl 16) or (g / n shl 8) or (b / n)
                    if (horizontal) dst[line * w + i] = out else dst[i * w + line] = out
                }
            }
        }
    }
}