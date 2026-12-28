package com.quicksilver.launcher.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.quicksilver.launcher.ui.theme.QuicksilverColors

/**
 * 45-degree chamfered polygon shape reminiscent of Y2K cyber-chrome hardware panels.
 */
@Immutable
data class ChamferedShape(
    private val topStart: Dp = 14.dp,
    private val topEnd: Dp = 14.dp,
    private val bottomEnd: Dp = 14.dp,
    private val bottomStart: Dp = 14.dp
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val ts = with(density) { topStart.toPx() }.coerceAtMost(minOf(size.width, size.height) / 2f)
        val te = with(density) { topEnd.toPx() }.coerceAtMost(minOf(size.width, size.height) / 2f)
        val be = with(density) { bottomEnd.toPx() }.coerceAtMost(minOf(size.width, size.height) / 2f)
        val bs = with(density) { bottomStart.toPx() }.coerceAtMost(minOf(size.width, size.height) / 2f)

        val path = buildChamferedPath(size.width, size.height, ts, te, be, bs)
        return Outline.Generic(path)
    }
}

fun buildChamferedPath(
    w: Float,
    h: Float,
    ts: Float,
    te: Float,
    be: Float,
    bs: Float,
    inset: Float = 0f
): Path {
    val l = inset
    val t = inset
    val r = w - inset
    val b = h - inset
    return Path().apply {
        moveTo(l + ts, t)
        lineTo(r - te, t)
        lineTo(r, t + te)
        lineTo(r, b - be)
        lineTo(r - be, b)
        lineTo(l + bs, b)
        lineTo(l, b - bs)
        lineTo(l, t + ts)
        close()
    }
}

/**
 * Signature Neo-Y2K Minimal panel:
 * Crisp silver-white metallic chamfered bezel housing a glossy deep-cobalt LCD interior.
 */
@Composable
fun ChamferedCobaltPanel(
    modifier: Modifier = Modifier,
    topStartChamfer: Dp = 14.dp,
    topEndChamfer: Dp = 14.dp,
    bottomEndChamfer: Dp = 14.dp,
    bottomStartChamfer: Dp = 14.dp,
    bezelWidth: Dp = 2.5.dp,
    panelAlpha: Float = 0.90f,
    showSpecularSheen: Boolean = true,
    clipContent: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = remember(topStartChamfer, topEndChamfer, bottomEndChamfer, bottomStartChamfer) {
        ChamferedShape(
            topStart = topStartChamfer,
            topEnd = topEndChamfer,
            bottomEnd = bottomEndChamfer,
            bottomStart = bottomStartChamfer
        )
    }

    Box(
        modifier = if (clipContent) modifier.clip(shape) else modifier
    ) {
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer()
                .drawWithCache {
                    val ts = topStartChamfer.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
                    val te = topEndChamfer.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
                    val be = bottomEndChamfer.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
                    val bs = bottomStartChamfer.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
                    val bezelPx = bezelWidth.toPx()

                    val outerPath = buildChamferedPath(size.width, size.height, ts, te, be, bs, inset = 0f)
                    val innerPath = buildChamferedPath(
                        size.width,
                        size.height,
                        (ts - bezelPx * 0.4f).coerceAtLeast(2f),
                        (te - bezelPx * 0.4f).coerceAtLeast(2f),
                        (be - bezelPx * 0.4f).coerceAtLeast(2f),
                        (bs - bezelPx * 0.4f).coerceAtLeast(2f),
                        inset = bezelPx
                    )

                    val chromeBezelBrush = Brush.linearGradient(
                        colors = listOf(
                            QuicksilverColors.ChromeHighlight,
                            QuicksilverColors.ChromeBright,
                            QuicksilverColors.ChromeMid,
                            QuicksilverColors.ChromeShadow,
                            QuicksilverColors.ChromeBright
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    )

                    val cobaltInteriorBrush = Brush.verticalGradient(
                        colors = listOf(
                            QuicksilverColors.CobaltPanel.copy(alpha = panelAlpha),
                            QuicksilverColors.CobaltDeep.copy(alpha = (panelAlpha + 0.06f).coerceAtMost(1f))
                        )
                    )

                    val specularBrush = Brush.verticalGradient(
                        colors = listOf(
                            QuicksilverColors.CobaltSpecular.copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        startY = bezelPx,
                        endY = size.height * 0.42f
                    )

                    onDrawBehind {
                        // 1. Metallic silver outer frame
                        drawPath(path = outerPath, brush = chromeBezelBrush)

                        // 2. Deep cobalt LCD interior
                        drawPath(path = innerPath, brush = cobaltInteriorBrush)

                        // 3. Subtle top glossy glass sheen
                        if (showSpecularSheen) {
                            drawPath(path = innerPath, brush = specularBrush)
                        }

                        // 4. Crisp inner dark groove separating chrome bezel from cobalt glass
                        drawPath(
                            path = innerPath,
                            color = QuicksilverColors.ChromeDarkEdge.copy(alpha = 0.85f),
                            style = Stroke(width = 1.dp.toPx())
                        )

                        // 5. Hairline specular outer rim
                        drawPath(
                            path = outerPath,
                            color = QuicksilverColors.ChromeHighlight.copy(alpha = 0.7f),
                            style = Stroke(width = 0.75.dp.toPx())
                        )
                    }
                }
        )
        Box(
            modifier = Modifier.padding(bezelWidth),
            content = content
        )
    }
}
