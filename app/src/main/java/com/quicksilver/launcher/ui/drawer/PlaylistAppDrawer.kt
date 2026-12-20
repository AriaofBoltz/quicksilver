package com.quicksilver.launcher.ui.drawer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quicksilver.launcher.model.AppInfo
import com.quicksilver.launcher.model.IconColorMode
import com.quicksilver.launcher.ui.components.AppGlyph
import com.quicksilver.launcher.ui.components.ChamferedCobaltPanel
import com.quicksilver.launcher.ui.components.CloseGlyphIcon
import com.quicksilver.launcher.ui.components.SearchGlyphIcon
import com.quicksilver.launcher.ui.theme.QuicksilverColors
import kotlinx.coroutines.launch

/**
 * Kaolla2 Playlist Editor–inspired App Drawer:
 * - Metallic chrome header bar with etched title & close control
 * - Numbered crisp monospace app rows (optional compact icons)
 * - Right-edge A-Z haptic scrubber with floating letter callout
 * - Bottom instant fuzzy search bar with Y2K focus accent
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlaylistAppDrawer(
    apps: List<AppInfo>,
    searchQuery: String,
    focusSearchOnOpen: Boolean,
    showDrawerIcons: Boolean,
    iconColorMode: IconColorMode,
    onSearchQueryChange: (String) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onHideApp: (AppInfo) -> Unit,
    onOpenAppInfo: (AppInfo) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current

    var scrubbingLetter by remember { mutableStateOf<Char?>(null) }
    var actionTargetApp by remember { mutableStateOf<AppInfo?>(null) }

    val availableLetters = remember(apps) {
        apps.map { it.indexLetter }.toSet()
    }

    val letterIndexMap = remember(apps) {
        buildMap<Char, Int> {
            apps.forEachIndexed { idx, app ->
                putIfAbsent(app.indexLetter, idx)
            }
        }
    }

    LaunchedEffect(focusSearchOnOpen) {
        if (focusSearchOnOpen) {
            try {
                focusRequester.requestFocus()
                keyboardController?.show()
            } catch (_: Throwable) {
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(QuicksilverColors.OledCanvas.copy(alpha = 0.62f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        ChamferedCobaltPanel(
            modifier = Modifier.fillMaxSize(),
            topStartChamfer = 16.dp,
            topEndChamfer = 16.dp,
            bottomEndChamfer = 14.dp,
            bottomStartChamfer = 14.dp,
            bezelWidth = 2.5.dp,
            panelAlpha = 0.94f
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Etched Metallic Chrome Header Bar (Kaolla2 "PLAYLIST EDITOR" nod)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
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
                        text = "APPS // ${apps.size.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.titleSmall,
                        color = QuicksilverColors.TextOnChrome
                    )

                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClose()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        CloseGlyphIcon(size = 12.dp, tint = QuicksilverColors.TextOnChrome)
                    }
                }

                // 2. Main App List + Right-edge A-Z Scrubber
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (apps.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (searchQuery.isBlank()) "LOADING APPS..." else "NO MATCHES",
                                style = MaterialTheme.typography.titleMedium,
                                color = QuicksilverColors.TextMuted
                            )
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxSize()) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentPadding = PaddingValues(
                                    start = 10.dp,
                                    end = 4.dp,
                                    top = 8.dp,
                                    bottom = 8.dp
                                )
                            ) {
                                itemsIndexed(
                                    items = apps,
                                    key = { _, app -> app.componentKey }
                                ) { index, app ->
                                    PlaylistAppRow(
                                        index = index + 1,
                                        app = app,
                                        showIcon = showDrawerIcons,
                                        iconColorMode = iconColorMode,
                                        isTopSearchMatch = searchQuery.isNotBlank() && index == 0,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onLaunchApp(app)
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            actionTargetApp = app
                                        }
                                    )
                                }
                            }

                            if (searchQuery.isBlank()) {
                                AlphabetScrubber(
                                    availableLetters = availableLetters,
                                    activeLetter = scrubbingLetter,
                                    onLetterSelected = { letter ->
                                        scrubbingLetter = letter
                                        val targetIdx = letterIndexMap[letter]
                                            ?: apps.indexOfFirst { it.indexLetter >= letter }
                                                .takeIf { it >= 0 }
                                        if (targetIdx != null) {
                                            coroutineScope.launch {
                                                listState.scrollToItem(targetIdx)
                                            }
                                        }
                                    },
                                    onScrubEnd = { scrubbingLetter = null }
                                )
                            }
                        }
                    }

                    // Floating letter callout while scrubbing
                    if (scrubbingLetter != null) {
                        ChamferedCobaltPanel(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(68.dp),
                            topStartChamfer = 12.dp,
                            topEndChamfer = 12.dp,
                            bottomEndChamfer = 12.dp,
                            bottomStartChamfer = 12.dp,
                            bezelWidth = 2.dp,
                            panelAlpha = 0.96f
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = scrubbingLetter.toString(),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = QuicksilverColors.AccentFocus
                                )
                            }
                        }
                    }
                }

                // 3. Bottom Command Search Bar (Y2K volt-accent focus outline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(QuicksilverColors.CobaltDeep.copy(alpha = 0.95f))
                        .border(
                            width = 1.dp,
                            color = if (searchQuery.isNotBlank()) {
                                QuicksilverColors.AccentFocus.copy(alpha = 0.85f)
                            } else {
                                QuicksilverColors.DividerCobalt
                            }
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SearchGlyphIcon(
                        size = 16.dp,
                        tint = if (searchQuery.isNotBlank()) {
                            QuicksilverColors.AccentFocus
                        } else {
                            QuicksilverColors.CobaltIce
                        }
                    )
                    Spacer(modifier = Modifier.width(10.dp))

                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "FILTER APPS...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = QuicksilverColors.TextMuted
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = QuicksilverColors.TextPrimary
                            ),
                            cursorBrush = SolidColor(QuicksilverColors.AccentFocus),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    apps.firstOrNull()?.let(onLaunchApp)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                    }

                    if (searchQuery.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CLR",
                            style = MaterialTheme.typography.labelSmall,
                            color = QuicksilverColors.AccentFocus,
                            modifier = Modifier
                                .clickable { onSearchQueryChange("") }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Long-press App Action Dialog (Hide from list / App Info)
        val selectedApp = actionTargetApp
        if (selectedApp != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(QuicksilverColors.OledCanvas.copy(alpha = 0.65f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { actionTargetApp = null }
                    ),
                contentAlignment = Alignment.Center
            ) {
                ChamferedCobaltPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    topStartChamfer = 14.dp,
                    topEndChamfer = 14.dp,
                    bottomEndChamfer = 14.dp,
                    bottomStartChamfer = 14.dp,
                    panelAlpha = 0.96f
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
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
                                text = "APP // ${selectedApp.label.uppercase()}",
                                style = MaterialTheme.typography.titleSmall,
                                color = QuicksilverColors.TextOnChrome,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clickable { actionTargetApp = null },
                                contentAlignment = Alignment.Center
                            ) {
                                CloseGlyphIcon(size = 10.dp, tint = QuicksilverColors.TextOnChrome)
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val btnShape = RoundedCornerShape(10.dp)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(btnShape)
                                    .background(QuicksilverColors.CobaltGlow.copy(alpha = 0.65f), btnShape)
                                    .border(1.dp, QuicksilverColors.ChromeHighlight, btnShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onHideApp(selectedApp)
                                        actionTargetApp = null
                                    }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "HIDE FROM LIST",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QuicksilverColors.ChromeHighlight
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(btnShape)
                                    .background(QuicksilverColors.CobaltDeep, btnShape)
                                    .border(1.dp, QuicksilverColors.DividerCobalt, btnShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenAppInfo(selectedApp)
                                        actionTargetApp = null
                                    }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "APP INFO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QuicksilverColors.CobaltIce
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlaylistAppRow(
    index: Int,
    app: AppInfo,
    showIcon: Boolean,
    iconColorMode: IconColorMode,
    isTopSearchMatch: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isTopSearchMatch) {
                    Modifier.background(QuicksilverColors.ActiveRowHighlight.copy(alpha = 0.55f))
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${index.toString().padStart(2, '0')}.",
            style = MaterialTheme.typography.labelSmall,
            color = if (isTopSearchMatch) QuicksilverColors.AccentFocus else QuicksilverColors.TextMuted,
            modifier = Modifier.width(30.dp)
        )

        if (showIcon) {
            AppGlyph(
                drawable = app.icon,
                label = app.label,
                iconColorMode = iconColorMode,
                size = 20.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
        }

        Text(
            text = app.label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
            color = if (isTopSearchMatch) QuicksilverColors.ChromeHighlight else QuicksilverColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
