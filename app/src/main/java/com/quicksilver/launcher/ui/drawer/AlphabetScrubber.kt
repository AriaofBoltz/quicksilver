package com.quicksilver.launcher.ui.drawer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quicksilver.launcher.ui.theme.QuicksilverColors

private val SCRUBBER_LETTERS = listOf('#') + ('A'..'Z').toList()

/**
 * Right-edge A-Z haptic scrubber for instant jump-scrolling in the Playlist App Drawer.
 * Renders all 27 letters in a single Canvas with pre-measured text layouts and reads
 * [activeLetterProvider] only in the draw phase so scrubbing triggers zero recompositions.
 */
@Composable
fun AlphabetScrubber(
    availableLetters: Set<Char>,
    activeLetterProvider: () -> Char?,
    onLetterSelected: (Char) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val currentOnLetterSelected by rememberUpdatedState(onLetterSelected)
    val currentOnScrubEnd by rememberUpdatedState(onScrubEnd)

    val normalLayouts = remember(textMeasurer, density) {
        val style = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium
        )
        SCRUBBER_LETTERS.map { ch ->
            textMeasurer.measure(text = ch.toString(), style = style)
        }
    }

    val activeLayouts = remember(textMeasurer, density) {
        val style = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        SCRUBBER_LETTERS.map { ch ->
            textMeasurer.measure(text = ch.toString(), style = style)
        }
    }

    val accentFocus = QuicksilverColors.AccentFocus
    val cobaltIce = QuicksilverColors.CobaltIce
    val mutedColor = QuicksilverColors.TextMuted.copy(alpha = 0.42f)

    Canvas(
        modifier = modifier
            .width(26.dp)
            .fillMaxHeight()
            .padding(vertical = 6.dp)
            .pointerInput(Unit) {
                var lastEmitted: Char? = null
                fun emitForY(y: Float) {
                    val h = size.height
                    if (h <= 0) return
                    val fraction = (y / h.toFloat()).coerceIn(0f, 0.9999f)
                    val idx = (fraction * SCRUBBER_LETTERS.size)
                        .toInt()
                        .coerceIn(0, SCRUBBER_LETTERS.lastIndex)
                    val ch = SCRUBBER_LETTERS[idx]
                    if (ch != lastEmitted) {
                        lastEmitted = ch
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        currentOnLetterSelected(ch)
                    }
                }

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    emitForY(down.position.y)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            break
                        }
                        change.consume()
                        emitForY(change.position.y)
                    }

                    lastEmitted = null
                    currentOnScrubEnd()
                }
            }
    ) {
        val count = SCRUBBER_LETTERS.size
        val stepY = size.height / count.toFloat()
        val activeLetter = activeLetterProvider()

        for (i in 0 until count) {
            val letter = SCRUBBER_LETTERS[i]
            val isActive = letter == activeLetter
            val layout = if (isActive) activeLayouts[i] else normalLayouts[i]
            val color = when {
                isActive -> accentFocus
                letter in availableLetters -> cobaltIce
                else -> mutedColor
            }
            val x = (size.width - layout.size.width) * 0.5f
            val y = stepY * (i + 0.5f) - layout.size.height * 0.5f
            drawText(
                textLayoutResult = layout,
                color = color,
                topLeft = Offset(x, y)
            )
        }
    }
}
