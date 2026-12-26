package com.quicksilver.launcher.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.quicksilver.launcher.model.IconColorMode
import com.quicksilver.launcher.ui.theme.QuicksilverColors
import java.util.Collections
import java.util.WeakHashMap

/**
 * Thread-safe weak cache of rasterized app icon bitmaps and shared color filters.
 * WeakHashMap ensures bitmaps are retained across LazyColumn recycling and drawer
 * open/close cycles, while automatically releasing memory when Drawables are GC'd.
 */
object AppGlyphCache {
    private val bitmapCache: MutableMap<Drawable, ImageBitmap> =
        Collections.synchronizedMap(WeakHashMap())

    private var cachedFilterMode: IconColorMode? = null
    private var cachedFilterAccent: Color = Color.Unspecified
    private var cachedFilterBase: Color = Color.Unspecified
    private var cachedFilter: ColorFilter? = null

    fun getOrCreateBitmap(drawable: Drawable?): ImageBitmap? {
        if (drawable == null) return null
        bitmapCache[drawable]?.let { return it }
        return try {
            val bmp = drawable.toBitmap(width = 96, height = 96).asImageBitmap()
            bitmapCache[drawable] = bmp
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    fun prewarm(drawables: List<Drawable?>) {
        for (drawable in drawables) {
            if (drawable != null && !bitmapCache.containsKey(drawable)) {
                getOrCreateBitmap(drawable)
            }
        }
    }

    fun getColorFilter(
        mode: IconColorMode,
        themeAccent: Color,
        themeBase: Color
    ): ColorFilter? {
        if (mode == IconColorMode.ORIGINAL) return null
        if (cachedFilterMode == mode &&
            cachedFilterAccent == themeAccent &&
            cachedFilterBase == themeBase &&
            cachedFilter != null
        ) {
            return cachedFilter
        }
        val computed = when (mode) {
            IconColorMode.ORIGINAL -> null
            IconColorMode.SILVER -> {
                val desat = ColorMatrix().apply { setToSaturation(0f) }
                val silverLift = ColorMatrix(
                    floatArrayOf(
                        0.92f, 0f, 0f, 0f, 36f,
                        0f, 0.96f, 0f, 0f, 44f,
                        0f, 0f, 1.08f, 0f, 64f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                desat.timesAssign(silverLift)
                ColorFilter.colorMatrix(desat)
            }
            IconColorMode.THEME -> {
                val desat = ColorMatrix().apply { setToSaturation(0f) }
                val themeTint = ColorMatrix(
                    floatArrayOf(
                        themeAccent.red * 0.96f, 0f, 0f, 0f, themeBase.red * 64f + 18f,
                        0f, themeAccent.green * 0.96f, 0f, 0f, themeBase.green * 64f + 18f,
                        0f, 0f, themeAccent.blue * 0.96f, 0f, themeBase.blue * 64f + 18f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                desat.timesAssign(themeTint)
                ColorFilter.colorMatrix(desat)
            }
        }
        cachedFilterMode = mode
        cachedFilterAccent = themeAccent
        cachedFilterBase = themeBase
        cachedFilter = computed
        return computed
    }
}

/**
 * Renders an Android app icon in Silver Chrome monochrome, Quicksilver Theme Tint,
 * or Original Full Color. Bitmaps are pre-warmed and cached via [AppGlyphCache].
 */
@Composable
fun AppGlyph(
    drawable: Drawable?,
    label: String,
    iconColorMode: IconColorMode,
    size: Dp = 28.dp,
    tint: Color = QuicksilverColors.ChromeHighlight,
    modifier: Modifier = Modifier
) {
    val bitmap: ImageBitmap? = remember(drawable) {
        AppGlyphCache.getOrCreateBitmap(drawable)
    }

    val themeAccent = QuicksilverColors.CobaltSpecular
    val themeBase = QuicksilverColors.CobaltDeep

    val filter = remember(iconColorMode, themeAccent, themeBase) {
        AppGlyphCache.getColorFilter(iconColorMode, themeAccent, themeBase)
    }

    val fallbackColor = if (iconColorMode == IconColorMode.THEME) themeAccent else tint

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = label,
                colorFilter = filter,
                modifier = Modifier.size(size)
            )
        } else {
            Text(
                text = label.take(2).uppercase(),
                color = fallbackColor,
                fontSize = 11.sp
            )
        }
    }
}
