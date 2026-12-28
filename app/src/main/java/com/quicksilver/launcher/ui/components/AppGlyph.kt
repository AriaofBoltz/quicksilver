package com.quicksilver.launcher.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.quicksilver.launcher.model.AppInfo
import com.quicksilver.launcher.model.IconColorMode
import com.quicksilver.launcher.ui.theme.QuicksilverColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap

/**
 * Lock-free cache of rasterized and pre-tinted app icon bitmaps.
 *
 * - [rawBitmapCache] stores 72x72 ARGB_8888 bitmaps keyed by stable componentKey.
 * - [tintedBitmapCache] stores pre-baked SILVER / THEME bitmaps so LazyColumn rows
 *   render with `colorFilter = null` (zero per-frame GPU ColorMatrix shaders).
 * - Cache misses never block the UI thread during scroll; they are rasterized on
 *   [Dispatchers.Default] and published via [cacheRevision].
 */
object AppGlyphCache {
    private const val ICON_SIZE_PX = 72

    private val rawBitmapCache = ConcurrentHashMap<String, ImageBitmap>(128)
    private val tintedBitmapCache = ConcurrentHashMap<String, ImageBitmap>(128)
    private val pendingKeys = ConcurrentHashMap.newKeySet<String>()
    private val fallbackWeakCache: MutableMap<Drawable, ImageBitmap> =
        Collections.synchronizedMap(WeakHashMap())

    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    var cacheRevision by mutableIntStateOf(0)
        private set

    private var cachedFilterMode: IconColorMode? = null
    private var cachedFilterAccent: Color = Color.Unspecified
    private var cachedFilterBase: Color = Color.Unspecified
    private var cachedFilter: ColorFilter? = null

    data class ResolvedGlyph(
        val bitmap: ImageBitmap?,
        val needsRuntimeFilter: Boolean
    )

    fun themeSignature(
        mode: IconColorMode,
        themeAccent: Color,
        themeBase: Color
    ): Long {
        return when (mode) {
            IconColorMode.ORIGINAL -> 0L
            IconColorMode.SILVER -> 1L
            IconColorMode.THEME -> {
                (themeAccent.toArgb().toLong() shl 32) or
                    (themeBase.toArgb().toLong() and 0xFFFF_FFFFL)
            }
        }
    }

    private fun tintedCacheKey(
        cacheKey: String,
        mode: IconColorMode,
        signature: Long
    ): String = "$cacheKey|${mode.ordinal}|$signature"

    fun getOrCreateBitmap(drawable: Drawable?, cacheKey: String? = null): ImageBitmap? {
        if (cacheKey != null) {
            rawBitmapCache[cacheKey]?.let { return it }
        }
        if (drawable == null) return null
        if (cacheKey == null) {
            fallbackWeakCache[drawable]?.let { return it }
        }
        return try {
            val androidBmp = drawable.toBitmap(width = ICON_SIZE_PX, height = ICON_SIZE_PX)
            androidBmp.prepareToDraw()
            val bmp = androidBmp.asImageBitmap()
            if (cacheKey != null) {
                rawBitmapCache[cacheKey] = bmp
            } else {
                fallbackWeakCache[drawable] = bmp
            }
            bmp
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Non-blocking lookup for scrolling lists. Never calls `drawable.toBitmap()` on the UI thread.
     */
    fun getCachedOrSchedule(
        cacheKey: String,
        drawable: Drawable?,
        mode: IconColorMode,
        themeAccent: Color,
        themeBase: Color,
        signature: Long = themeSignature(mode, themeAccent, themeBase)
    ): ResolvedGlyph {
        if (mode == IconColorMode.ORIGINAL) {
            val raw = rawBitmapCache[cacheKey]
            if (raw != null) {
                return ResolvedGlyph(bitmap = raw, needsRuntimeFilter = false)
            }
            if (drawable != null) {
                scheduleRasterizeAndTint(cacheKey, drawable, mode, themeAccent, themeBase, signature)
            }
            return ResolvedGlyph(bitmap = null, needsRuntimeFilter = false)
        }

        val tKey = tintedCacheKey(cacheKey, mode, signature)
        tintedBitmapCache[tKey]?.let { prebaked ->
            return ResolvedGlyph(bitmap = prebaked, needsRuntimeFilter = false)
        }

        val raw = rawBitmapCache[cacheKey]
        if (raw != null) {
            schedulePrebake(cacheKey, tKey, raw, mode, themeAccent, themeBase)
            return ResolvedGlyph(bitmap = raw, needsRuntimeFilter = true)
        }

        if (drawable != null) {
            scheduleRasterizeAndTint(cacheKey, drawable, mode, themeAccent, themeBase, signature)
        }
        return ResolvedGlyph(bitmap = null, needsRuntimeFilter = false)
    }

    private fun schedulePrebake(
        cacheKey: String,
        tKey: String,
        raw: ImageBitmap,
        mode: IconColorMode,
        themeAccent: Color,
        themeBase: Color
    ) {
        if (!pendingKeys.add(tKey)) return
        bgScope.launch {
            try {
                val matrix = buildColorMatrix(mode, themeAccent, themeBase)
                if (matrix != null) {
                    val tinted = bakeTintedBitmap(raw, matrix)
                    if (tinted != null) {
                        tintedBitmapCache[tKey] = tinted
                        notifyCacheUpdated()
                    }
                }
            } finally {
                pendingKeys.remove(tKey)
            }
        }
    }

    private fun scheduleRasterizeAndTint(
        cacheKey: String,
        drawable: Drawable,
        mode: IconColorMode,
        themeAccent: Color,
        themeBase: Color,
        signature: Long
    ) {
        val jobKey = if (mode == IconColorMode.ORIGINAL) cacheKey else tintedCacheKey(cacheKey, mode, signature)
        if (!pendingKeys.add(jobKey)) return
        bgScope.launch {
            try {
                val raw = rawBitmapCache[cacheKey] ?: getOrCreateBitmap(drawable, cacheKey)
                if (raw != null) {
                    if (mode != IconColorMode.ORIGINAL) {
                        val matrix = buildColorMatrix(mode, themeAccent, themeBase)
                        if (matrix != null) {
                            val tinted = bakeTintedBitmap(raw, matrix)
                            if (tinted != null) {
                                tintedBitmapCache[tintedCacheKey(cacheKey, mode, signature)] = tinted
                            }
                        }
                    }
                    notifyCacheUpdated()
                }
            } finally {
                pendingKeys.remove(jobKey)
            }
        }
    }

    private fun notifyCacheUpdated() {
        bgScope.launch(Dispatchers.Main.immediate) {
            cacheRevision++
        }
    }

    fun prewarmRaw(apps: List<AppInfo>) {
        for (app in apps) {
            val drawable = app.icon ?: continue
            if (!rawBitmapCache.containsKey(app.componentKey)) {
                getOrCreateBitmap(drawable, app.componentKey)
            }
        }
    }

    fun prewarmTinted(
        apps: List<AppInfo>,
        mode: IconColorMode,
        themeAccent: Color,
        themeBase: Color
    ) {
        if (mode == IconColorMode.ORIGINAL) {
            prewarmRaw(apps)
            return
        }
        val sig = themeSignature(mode, themeAccent, themeBase)
        val matrix = buildColorMatrix(mode, themeAccent, themeBase) ?: return
        var added = false
        for (app in apps) {
            val tKey = tintedCacheKey(app.componentKey, mode, sig)
            if (tintedBitmapCache.containsKey(tKey)) continue
            val raw = rawBitmapCache[app.componentKey] ?: getOrCreateBitmap(app.icon, app.componentKey) ?: continue
            val tinted = bakeTintedBitmap(raw, matrix)
            if (tinted != null) {
                tintedBitmapCache[tKey] = tinted
                added = true
            }
        }
        if (added) {
            notifyCacheUpdated()
        }
    }

    private fun bakeTintedBitmap(raw: ImageBitmap, matrix: ColorMatrix): ImageBitmap? {
        return try {
            val src = raw.asAndroidBitmap()
            val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = android.graphics.ColorMatrixColorFilter(
                    android.graphics.ColorMatrix(matrix.values)
                )
            }
            canvas.drawBitmap(src, 0f, 0f, paint)
            out.prepareToDraw()
            out.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    private fun buildColorMatrix(
        mode: IconColorMode,
        themeAccent: Color,
        themeBase: Color
    ): ColorMatrix? {
        return when (mode) {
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
                desat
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
                desat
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
        val computed = buildColorMatrix(mode, themeAccent, themeBase)?.let { ColorFilter.colorMatrix(it) }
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
    cacheKey: String? = null,
    themeAccentOverride: Color = Color.Unspecified,
    themeBaseOverride: Color = Color.Unspecified,
    preResolvedFilter: ColorFilter? = null,
    modifier: Modifier = Modifier
) {
    val themeAccent = if (themeAccentOverride != Color.Unspecified) {
        themeAccentOverride
    } else {
        QuicksilverColors.CobaltSpecular
    }
    val themeBase = if (themeBaseOverride != Color.Unspecified) {
        themeBaseOverride
    } else {
        QuicksilverColors.CobaltDeep
    }

    if (cacheKey != null) {
        val signature = remember(iconColorMode, themeAccent, themeBase) {
            AppGlyphCache.themeSignature(iconColorMode, themeAccent, themeBase)
        }
        // Observe revision only when a miss occurs
        val rev = AppGlyphCache.cacheRevision
        val resolved = remember(cacheKey, drawable, iconColorMode, signature, rev) {
            AppGlyphCache.getCachedOrSchedule(
                cacheKey = cacheKey,
                drawable = drawable,
                mode = iconColorMode,
                themeAccent = themeAccent,
                themeBase = themeBase,
                signature = signature
            )
        }
        val bitmap = resolved.bitmap
        if (bitmap != null) {
            val activeFilter = if (resolved.needsRuntimeFilter) {
                preResolvedFilter ?: remember(iconColorMode, themeAccent, themeBase) {
                    AppGlyphCache.getColorFilter(iconColorMode, themeAccent, themeBase)
                }
            } else {
                null
            }
            Image(
                bitmap = bitmap,
                contentDescription = label,
                colorFilter = activeFilter,
                modifier = modifier.size(size)
            )
        } else {
            val fallbackColor = if (iconColorMode == IconColorMode.THEME) themeAccent else tint
            Box(
                modifier = modifier.size(size),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = label.take(2).uppercase(),
                    style = TextStyle(color = fallbackColor, fontSize = 11.sp)
                )
            }
        }
    } else {
        val bitmap: ImageBitmap? = remember(drawable) {
            AppGlyphCache.getOrCreateBitmap(drawable)
        }
        val filter = preResolvedFilter ?: remember(iconColorMode, themeAccent, themeBase) {
            AppGlyphCache.getColorFilter(iconColorMode, themeAccent, themeBase)
        }
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = label,
                colorFilter = filter,
                modifier = modifier.size(size)
            )
        } else {
            val fallbackColor = if (iconColorMode == IconColorMode.THEME) themeAccent else tint
            Box(
                modifier = modifier.size(size),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = label.take(2).uppercase(),
                    style = TextStyle(color = fallbackColor, fontSize = 11.sp)
                )
            }
        }
    }
}
