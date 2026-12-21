package com.eragear.mhome.data.apps

import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap

data class LaunchableApp(
    val packageName: String,
    val label: String,
    val component: ComponentName,
    /** The 16:9 TV banner the app ships, sized for an app card. Null when the app has none. */
    val banner: Bitmap?,
    /**
     * Square, unmasked icon for the round app tiles: adaptive icons are drawn edge to edge so the
     * UI's circle crop shows the app's own background (docs/design/design-language.md, "Apps row").
     */
    val icon: Bitmap?,
)

/**
 * Apps that declare a TV launcher entry (the same set the stock launcher shows), sorted by label.
 * The user's own order is applied on top by [com.eragear.mhome.data.prefs.SavedOrder].
 *
 * Banners and icons are rasterized once at card size and cached per package version, because
 * `refresh()` runs on every resume and decoding every app's drawables each time is wasted work.
 */
class LaunchableAppsSource(
    private val packageManager: PackageManager,
    private val selfPackage: String,
    private val bannerSizePx: Pair<Int, Int>,
    private val iconSizePx: Int,
) {
    private val artCache = HashMap<String, CachedArt>()

    fun load(): List<LaunchableApp> =
        packageManager.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
            0,
        )
            .asSequence()
            .map { it.activityInfo }
            .filter { it.packageName != selfPackage }
            .distinctBy { it.packageName }
            .map { info ->
                val art = artFor(info)
                LaunchableApp(
                    packageName = info.packageName,
                    label = info.loadLabel(packageManager).toString(),
                    component = ComponentName(info.packageName, info.name),
                    banner = art.banner,
                    icon = art.icon,
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()

    private fun artFor(info: ActivityInfo): CachedArt {
        val version = runCatching { packageManager.getPackageInfo(info.packageName, 0).lastUpdateTime }.getOrDefault(0L)
        artCache[info.packageName]?.takeIf { it.version == version && it.activity == info.name }?.let { return it }
        // A broken drawable in someone else's APK must not take the home screen down with it.
        val banner = runCatching {
            info.loadBanner(packageManager)?.toBitmap(bannerSizePx.first, bannerSizePx.second, Bitmap.Config.RGB_565)
        }.getOrNull()
        val icon = runCatching { info.loadIcon(packageManager)?.let { roundIcon(it, iconSizePx) } }.getOrNull()
        return CachedArt(version, info.name, banner, icon).also { artCache[info.packageName] = it }
    }

    /**
     * Adaptive icon layers are 108 units with the visible icon in the middle 72, so drawing them
     * 25% past each edge fills the square the way a launcher's circle mask would. Legacy icons
     * whose shape covers the circle (square or round icons) are scaled up to fill it ([IconFit]);
     * other legacy icons keep a margin and sit on the UI's neutral disc.
     */
    private fun roundIcon(drawable: Drawable, size: Int): Bitmap {
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)
        if (drawable is AdaptiveIconDrawable) {
            val bleed = size / 4
            listOfNotNull(drawable.background, drawable.foreground).forEach { layer ->
                layer.setBounds(-bleed, -bleed, size + bleed, size + bleed)
                layer.draw(canvas)
            }
            return bitmap
        }
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        val pixels = IntArray(size * size)
        bitmap.getPixels(pixels, 0, size, 0, 0, size, size)
        val box = IconFit.fillBox(IntArray(pixels.size) { pixels[it] ushr 24 }, size)
        bitmap.eraseColor(Color.TRANSPARENT)
        if (box != null) {
            // Redraw rather than upscale the pixels, so the icon stays sharp. A 3% overscan hides
            // the anti-aliased edge where the square touches the circle.
            val over = size * 0.03f
            val scale = (size + 2 * over) / (box[2] - box[0])
            val left = -over - box[0] * scale
            val top = -over - box[1] * scale
            drawable.setBounds(left.toInt(), top.toInt(), (left + size * scale).toInt(), (top + size * scale).toInt())
        } else {
            val pad = (size * 0.18f).toInt()
            drawable.setBounds(pad, pad, size - pad, size - pad)
        }
        drawable.draw(canvas)
        return bitmap
    }

    private class CachedArt(val version: Long, val activity: String, val banner: Bitmap?, val icon: Bitmap?)
}
