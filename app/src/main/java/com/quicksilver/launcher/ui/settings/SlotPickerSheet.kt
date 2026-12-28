package com.quicksilver.launcher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quicksilver.launcher.data.FuzzyMatcher
import com.quicksilver.launcher.model.AppInfo
import com.quicksilver.launcher.model.IconColorMode
import com.quicksilver.launcher.ui.components.AppGlyph
import com.quicksilver.launcher.ui.components.ChamferedCobaltPanel
import com.quicksilver.launcher.ui.components.ChamferedShape
import com.quicksilver.launcher.ui.components.CloseGlyphIcon
import com.quicksilver.launcher.ui.components.SearchGlyphIcon
import com.quicksilver.launcher.ui.theme.QuicksilverColors

@Composable
fun SlotPickerSheet(
    slotIndex: Int,
    allApps: List<AppInfo>,
    iconColorMode: IconColorMode,
    onSelectApp: (AppInfo) -> Unit,
    onClearSlot: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(allApps, query) {
        FuzzyMatcher.filterAndRank(allApps, query) { it.label }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(QuicksilverColors.OledCanvas.copy(alpha = 0.72f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 32.dp)
    ) {
        val headerShape = remember {
            ChamferedShape(topStart = 14.dp, topEnd = 14.dp, bottomEnd = 0.dp, bottomStart = 0.dp)
        }
        ChamferedCobaltPanel(
            modifier = Modifier.fillMaxSize(),
            topStartChamfer = 16.dp,
            topEndChamfer = 16.dp,
            bottomEndChamfer = 14.dp,
            bottomStartChamfer = 14.dp,
            panelAlpha = 0.96f,
            clipContent = false
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .clip(headerShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    QuicksilverColors.ChromeBright,
                                    QuicksilverColors.ChromeHighlight,
                                    QuicksilverColors.ChromeMid
                                )
                            )
                        )
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "ASSIGN // SLOT 0${slotIndex + 1}",
                        style = MaterialTheme.typography.titleSmall,
                        color = QuicksilverColors.TextOnChrome
                    )
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        CloseGlyphIcon(size = 12.dp, tint = QuicksilverColors.TextOnChrome)
                    }
                }

                // Filter bar + Clear Slot button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(QuicksilverColors.CobaltDeep)
                        .border(1.dp, QuicksilverColors.DividerCobalt)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SearchGlyphIcon(size = 15.dp, tint = QuicksilverColors.CobaltIce)
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = "SEARCH APP...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = QuicksilverColors.TextMuted
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge,
                            cursorBrush = SolidColor(QuicksilverColors.AccentFocus),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CLEAR",
                        style = MaterialTheme.typography.labelSmall,
                        color = QuicksilverColors.AccentFocus,
                        modifier = Modifier
                            .clickable { onClearSlot() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 6.dp, horizontal = 10.dp)
                ) {
                    items(
                        items = filtered,
                        key = { it.componentKey },
                        contentType = { "slot_picker_row" }
                    ) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectApp(app) }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppGlyph(
                                drawable = app.icon,
                                label = app.label,
                                iconColorMode = iconColorMode,
                                size = 24.dp,
                                cacheKey = app.componentKey
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
