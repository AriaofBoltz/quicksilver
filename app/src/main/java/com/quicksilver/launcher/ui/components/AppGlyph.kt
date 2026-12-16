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
import com.quicksilver.launcher.ui.theme.QuicksilverColors

/**
 * Renders an Android app icon either in crisp Neo-Y2K silver/cobalt monochrome
 * (default) or in original full color. Bitmaps are cached per package + size.
 */
@Composable
fun AppGlyph(
    drawable: Drawable?,
    label: String,
    monochrome: Boolean,
    size: Dp = 28.dp,
    tint: Color = QuicksilverColors.ChromeHighlight,
    modifier: Modifier = Modifier
) {
    val bitmap: ImageBitmap? = remember(drawable) {
        drawable?.let {
            try {
                it.toBitmap(width = 96, height = 96).asImageBitmap()
            } catch (_: Throwable) {
                null
            }
        }
    }

    val filter = remember(monochrome, tint) {
        if (!monochrome) {
            null
        } else {
            // Desaturate and lift luminance into crisp silver-ice tone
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
    }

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
                color = tint,
                fontSize = 11.sp
            )
        }
    }
}
