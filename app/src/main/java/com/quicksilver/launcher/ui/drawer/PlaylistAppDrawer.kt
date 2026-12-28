package com.quicksilver.launcher.ui.drawer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quicksilver.launcher.model.AppInfo
import com.quicksilver.launcher.model.IconColorMode
import com.quicksilver.launcher.ui.components.AppGlyph
import com.quicksilver.launcher.ui.components.AppGlyphCache
import com.quicksilver.launcher.ui.components.ChamferedCobaltPanel
import com.quicksilver.launcher.ui.components.ChamferedShape
import com.quicksilver.launcher.ui.components.CloseGlyphIcon
import com.quicksilver.launcher.ui.components.HideGlyphIcon
import com.quicksilver.launcher.ui.components.InfoGlyphIcon
import com.quicksilver.launcher.ui.components.SearchGlyphIcon
import com.quicksilver.launcher.ui.components.UninstallGlyphIcon
import com.quicksilver.launcher.ui.theme.QuicksilverColors
import com.quicksilver.launcher.ui.viewmodel.DrawerAppsState
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val INDEX_LABELS = Array(1000) { i -> "${i.toString().padStart(2, '0')}." }

internal fun formatRowIndex(index: Int): String {
    return if (index in 0 until INDEX_LABELS.size) INDEX_LABELS[index] else "$index."
}

@Stable
private class ScrubberUiState {
    var activeLetter by mutableStateOf<Char?>(null)
}

@Immutable
private data class DrawerRowStyle(
    val indexStyle: TextStyle,
    val topMatchIndexStyle: TextStyle,
    val labelStyle: TextStyle,
    val topMatchLabelStyle: TextStyle,
    val topMatchBackground: Color,
    val themeAccent: Color,
    val themeBase: Color,
    val fallbackFilter: ColorFilter?
)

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
    drawerAppsState: DrawerAppsState,
    searchQuery: String,
    focusSearchOnOpen: Boolean,
    showDrawerIcons: Boolean,
    iconColorMode: IconColorMode,
    onSearchQueryChange: (String) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onHideApp: (AppInfo) -> Unit,
    onOpenAppInfo: (AppInfo) -> Unit,
    onUninstallApp: (AppInfo) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val apps = drawerAppsState.apps
    val availableLetters = drawerAppsState.availableLetters
    val letterIndexMap = drawerAppsState.letterIndexMap

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current

    val scrubState = remember { ScrubberUiState() }
    var scrollJob by remember { mutableStateOf<Job?>(null) }
    var actionTargetApp by remember { mutableStateOf<AppInfo?>(null) }

    val chromeBright = QuicksilverColors.ChromeBright
    val chromeHighlight = QuicksilverColors.ChromeHighlight
    val chromeMid = QuicksilverColors.ChromeMid
    val headerBrush = remember(chromeBright, chromeHighlight, chromeMid) {
        Brush.horizontalGradient(
            colors = listOf(chromeBright, chromeHighlight, chromeMid)
        )
    }
    val headerShape = remember {
        ChamferedShape(topStart = 14.dp, topEnd = 14.dp, bottomEnd = 0.dp, bottomStart = 0.dp)
    }
    val searchBarShape = remember {
        ChamferedShape(topStart = 0.dp, topEnd = 0.dp, bottomEnd = 12.dp, bottomStart = 12.dp)
    }

    val typography = MaterialTheme.typography
    val textMuted = QuicksilverColors.TextMuted
    val textPrimary = QuicksilverColors.TextPrimary
    val accentFocus = QuicksilverColors.AccentFocus
    val activeRowHighlight = QuicksilverColors.ActiveRowHighlight
    val themeAccent = QuicksilverColors.CobaltSpecular
    val themeBase = QuicksilverColors.CobaltDeep
    val rowStyle = remember(
        typography,
        textMuted,
        textPrimary,
        chromeHighlight,
        accentFocus,
        activeRowHighlight,
        iconColorMode,
        themeAccent,
        themeBase
    ) {
        DrawerRowStyle(
            indexStyle = typography.labelSmall.copy(color = textMuted),
            topMatchIndexStyle = typography.labelSmall.copy(color = accentFocus),
            labelStyle = typography.bodyLarge.copy(fontSize = 15.sp, color = textPrimary),
            topMatchLabelStyle = typography.bodyLarge.copy(fontSize = 15.sp, color = chromeHighlight),
            topMatchBackground = activeRowHighlight.copy(alpha = 0.55f),
            themeAccent = themeAccent,
            themeBase = themeBase,
            fallbackFilter = AppGlyphCache.getColorFilter(iconColorMode, themeAccent, themeBase)
        )
    }

    val onRowClick = remember(onLaunchApp, haptic) {
        { app: AppInfo ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onLaunchApp(app)
        }
    }
    val onRowLongClick = remember(haptic) {
        { app: AppInfo ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            actionTargetApp = app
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
            panelAlpha = 0.94f,
            clipContent = false
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Etched Metallic Chrome Header Bar (Kaolla2 "PLAYLIST EDITOR" nod)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .clip(headerShape)
                        .background(headerBrush)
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
                        val isSearching = searchQuery.isNotBlank()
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
                                    key = { _, app -> app.componentKey },
                                    contentType = { _, _ -> "app_row" }
                                ) { index, app ->
                                    PlaylistAppRow(
                                        index = index + 1,
                                        app = app,
                                        showIcon = showDrawerIcons,
                                        iconColorMode = iconColorMode,
                                        isTopSearchMatch = isSearching && index == 0,
                                        rowStyle = rowStyle,
                                        onRowClick = onRowClick,
                                        onRowLongClick = onRowLongClick
                                    )
                                }
                            }

                            if (!isSearching) {
                                AlphabetScrubber(
                                    availableLetters = availableLetters,
                                    activeLetterProvider = { scrubState.activeLetter },
                                    onLetterSelected = { letter ->
                                        scrubState.activeLetter = letter
                                        val targetIdx = letterIndexMap[letter]
                                            ?: apps.indexOfFirst { it.indexLetter >= letter }
                                                .takeIf { it >= 0 }
                                        if (targetIdx != null) {
                                            scrollJob?.cancel()
                                            scrollJob = coroutineScope.launch {
                                                listState.scrollToItem(targetIdx)
                                            }
                                        }
                                    },
                                    onScrubEnd = { scrubState.activeLetter = null }
                                )
                            }
                        }
                    }

                    // Floating letter callout while scrubbing (isolated scope so drawer never recomposes)
                    ScrubCalloutOverlay(
                        letterProvider = { scrubState.activeLetter },
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                // 3. Bottom Command Search Bar (Y2K volt-accent focus outline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(searchBarShape)
                        .background(QuicksilverColors.CobaltDeep.copy(alpha = 0.95f))
                        .border(
                            width = 1.dp,
                            color = if (searchQuery.isNotBlank()) {
                                QuicksilverColors.AccentFocus.copy(alpha = 0.85f)
                            } else {
                                QuicksilverColors.DividerCobalt
                            },
                            shape = searchBarShape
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

        // Overhauled Long-press App Context Menu (App Info / Hide from List / Uninstall)
        AnimatedVisibility(
            visible = actionTargetApp != null,
            enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.94f, animationSpec = tween(160)),
            exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.95f, animationSpec = tween(110))
        ) {
            val selectedApp = actionTargetApp
            if (selectedApp != null) {
                val context = LocalContext.current
                val canUninstall = selectedApp.packageName != context.packageName
                AppActionMenu(
                    app = selectedApp,
                    iconColorMode = iconColorMode,
                    canUninstall = canUninstall,
                    onAppInfo = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenAppInfo(selectedApp)
                        actionTargetApp = null
                    },
                    onHideFromList = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onHideApp(selectedApp)
                        actionTargetApp = null
                    },
                    onUninstall = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onUninstallApp(selectedApp)
                        actionTargetApp = null
                    },
                    onDismiss = { actionTargetApp = null }
                )
            }
        }
    }
}

@Composable
private fun AppActionMenu(
    app: AppInfo,
    iconColorMode: IconColorMode,
    canUninstall: Boolean,
    onAppInfo: () -> Unit,
    onHideFromList: () -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(QuicksilverColors.OledCanvas.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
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
            panelAlpha = 0.97f
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Chrome title bar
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
                        text = "APP // ${app.label.uppercase()}",
                        style = MaterialTheme.typography.titleSmall,
                        color = QuicksilverColors.TextOnChrome,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        CloseGlyphIcon(size = 10.dp, tint = QuicksilverColors.TextOnChrome)
                    }
                }

                // App identity header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(QuicksilverColors.CobaltDeep.copy(alpha = 0.6f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(QuicksilverColors.CobaltPanel.copy(alpha = 0.65f))
                            .border(1.dp, QuicksilverColors.DividerCobalt, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        AppGlyph(
                            drawable = app.icon,
                            label = app.label,
                            iconColorMode = iconColorMode,
                            size = 28.dp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = QuicksilverColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = QuicksilverColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Action rows
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppActionMenuItem(
                        title = "APP INFO",
                        subtitle = "Permissions, storage & system details",
                        accentColor = QuicksilverColors.CobaltIce,
                        containerColor = QuicksilverColors.CobaltDeep.copy(alpha = 0.85f),
                        borderColor = QuicksilverColors.DividerCobalt,
                        onClick = onAppInfo,
                        icon = {
                            InfoGlyphIcon(size = 18.dp, tint = QuicksilverColors.CobaltIce)
                        }
                    )

                    AppActionMenuItem(
                        title = "HIDE FROM LIST",
                        subtitle = "Remove from drawer (restore in Settings)",
                        accentColor = QuicksilverColors.ChromeHighlight,
                        containerColor = QuicksilverColors.CobaltGlow.copy(alpha = 0.45f),
                        borderColor = QuicksilverColors.ChromeMid.copy(alpha = 0.65f),
                        onClick = onHideFromList,
                        icon = {
                            HideGlyphIcon(size = 18.dp, tint = QuicksilverColors.ChromeHighlight)
                        }
                    )

                    if (canUninstall) {
                        val dangerTint = Color(0xFFFF7A7A)
                        AppActionMenuItem(
                            title = "UNINSTALL",
                            subtitle = "Remove application from device",
                            accentColor = dangerTint,
                            containerColor = Color(0xFF3A131C).copy(alpha = 0.72f),
                            borderColor = dangerTint.copy(alpha = 0.45f),
                            onClick = onUninstall,
                            icon = {
                                UninstallGlyphIcon(size = 18.dp, tint = dangerTint)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppActionMenuItem(
    title: String,
    subtitle: String,
    accentColor: Color,
    containerColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor, shape)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(accentColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                color = QuicksilverColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ScrubCalloutOverlay(
    letterProvider: () -> Char?,
    modifier: Modifier = Modifier
) {
    val letter = letterProvider() ?: return
    ChamferedCobaltPanel(
        modifier = modifier.size(68.dp),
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
                text = letter.toString(),
                style = MaterialTheme.typography.displaySmall,
                color = QuicksilverColors.AccentFocus
            )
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
    rowStyle: DrawerRowStyle,
    onRowClick: (AppInfo) -> Unit,
    onRowLongClick: (AppInfo) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .then(
                if (isTopSearchMatch) {
                    Modifier.background(rowStyle.topMatchBackground)
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                onClick = { onRowClick(app) },
                onLongClick = { onRowLongClick(app) }
            )
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText(
            text = formatRowIndex(index),
            style = if (isTopSearchMatch) rowStyle.topMatchIndexStyle else rowStyle.indexStyle,
            maxLines = 1,
            modifier = Modifier.width(30.dp)
        )

        if (showIcon) {
            AppGlyph(
                drawable = app.icon,
                label = app.label,
                iconColorMode = iconColorMode,
                size = 20.dp,
                cacheKey = app.componentKey,
                themeAccentOverride = rowStyle.themeAccent,
                themeBaseOverride = rowStyle.themeBase,
                preResolvedFilter = rowStyle.fallbackFilter
            )
            Spacer(modifier = Modifier.width(10.dp))
        }

        BasicText(
            text = app.label,
            style = if (isTopSearchMatch) rowStyle.topMatchLabelStyle else rowStyle.labelStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
