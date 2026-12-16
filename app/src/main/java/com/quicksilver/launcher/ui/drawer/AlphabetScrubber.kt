package com.quicksilver.launcher.ui.drawer

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quicksilver.launcher.ui.theme.QuicksilverColors

private val SCRUBBER_LETTERS = listOf('#') + ('A'..'Z').toList()

/**
 * Right-edge A-Z haptic scrubber for instant jump-scrolling in the Playlist App Drawer.
 */
@Composable
fun AlphabetScrubber(
    availableLetters: Set<Char>,
    activeLetter: Char?,
    onLetterSelected: (Char) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var heightPx by remember { mutableStateOf(1) }
    var lastEmitted by remember { mutableStateOf<Char?>(null) }

    fun emitForY(y: Float) {
        if (heightPx <= 0) return
        val fraction = (y / heightPx.toFloat()).coerceIn(0f, 0.9999f)
        val idx = (fraction * SCRUBBER_LETTERS.size).toInt().coerceIn(0, SCRUBBER_LETTERS.lastIndex)
        val ch = SCRUBBER_LETTERS[idx]
        if (ch != lastEmitted) {
            lastEmitted = ch
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onLetterSelected(ch)
        }
    }

    Column(
        modifier = modifier
            .width(26.dp)
            .fillMaxHeight()
            .padding(vertical = 6.dp)
            .onSizeChanged { heightPx = it.height }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    emitForY(offset.y)
                    lastEmitted = null
                    onScrubEnd()
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { offset -> emitForY(offset.y) },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        emitForY(change.position.y)
                    },
                    onDragEnd = {
                        lastEmitted = null
                        onScrubEnd()
                    },
                    onDragCancel = {
                        lastEmitted = null
                        onScrubEnd()
                    }
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        for (letter in SCRUBBER_LETTERS) {
            val isActive = letter == activeLetter
            val isPresent = letter in availableLetters
            Text(
                text = letter.toString(),
                fontFamily = FontFamily.Monospace,
                fontSize = if (isActive) 11.sp else 9.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    isActive -> QuicksilverColors.AccentFocus
                    isPresent -> QuicksilverColors.CobaltIce
                    else -> QuicksilverColors.TextMuted.copy(alpha = 0.42f)
                }
            )
        }
    }
}
