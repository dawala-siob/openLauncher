package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.AppLibraryCategory
import io.github.bonfiglioalessio.openlauncher.data.model.IconShape
import io.github.bonfiglioalessio.openlauncher.data.model.duplicateAppLabels
import io.github.bonfiglioalessio.openlauncher.data.model.duplicateLabelDifferentiator
import io.github.bonfiglioalessio.openlauncher.data.model.scrimAlpha
import io.github.bonfiglioalessio.openlauncher.data.notification.AppNotificationPreview
import io.github.bonfiglioalessio.openlauncher.data.notification.formatNotificationBadge
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.ui.components.AppIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.GlassLevel
import io.github.bonfiglioalessio.openlauncher.ui.components.LiquidGlassSurface
import io.github.bonfiglioalessio.openlauncher.ui.components.NotificationCountBadge
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalSiobiDesign

private val SquircleShape = RoundedCornerShape(percent = 32)

/**
 * Liquid Glass home (I1): paged 4x6 grid, App Library as the last page,
 * page dots + search pill, and a Glass Ultra dock. Fluid pager follows the
 * finger and settles with the pager's spring fling; Reduce Motion keeps the
 * same layout without reveal animations or haptics.
 */
@Composable
fun IosHome(
    state: IosHomeState,
    homePrefs: HomePrefs,
    notificationPreviews: Map<String, AppNotificationPreview>,
    onLaunchApp: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val reduceEffects = homePrefs.reduceMotion || homePrefs.performanceMode
    val pageCount = state.pages.size + 1 // + App Library
    val pagerState = rememberPagerState(pageCount = { pageCount })
    LaunchedEffect(pagerState.currentPage) {
        if (!homePrefs.reduceMotion && pagerState.currentPage > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    // Squircle icons are part of the Liquid Glass identity on this surface.
    val design = LocalSiobiDesign.current
    // Reserve a minimum top inset even when the status bar is hidden
    // (rc.10: first row / library title sat on the status bar area).
    val density = LocalDensity.current
    val statusTop = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val topInset = maxOf(statusTop, 20.dp)
    val homeDuplicates = remember(state) {
        duplicateAppLabels(state.dock + state.pages.flatten())
    }
    val libraryDuplicates = remember(state) {
        duplicateAppLabels(state.library.values.flatten())
    }
    CompositionLocalProvider(
        LocalSiobiDesign provides design.copy(iconShape = IconShape.SQUIRCLE),
    ) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = topInset),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                beyondViewportPageCount = 1,
            ) { page ->
                if (page < state.pages.size) {
                    IosHomePage(
                        apps = state.pages[page],
                        duplicates = homeDuplicates,
                        homePrefs = homePrefs,
                        notificationPreviews = notificationPreviews,
                        onLaunchApp = onLaunchApp,
                        onAppLongClick = onAppLongClick,
                    )
                } else {
                    val reveal = !homePrefs.reduceMotion
                    AnimatedVisibility(
                        visible = pagerState.currentPage == page,
                        enter = if (reveal) {
                            fadeIn(spring(stiffness = Spring.StiffnessLow)) +
                                scaleIn(
                                    spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessLow,
                                    ),
                                    initialScale = 0.94f,
                                )
                        } else {
                            fadeIn()
                        },
                    ) {
                        AppLibraryPage(
                            library = state.library,
                            duplicates = libraryDuplicates,
                            homePrefs = homePrefs,
                            notificationPreviews = notificationPreviews,
                            onLaunchApp = onLaunchApp,
                            onAppLongClick = onAppLongClick,
                            onOpenSearch = onOpenSearch,
                        )
                    }
                }
            }

            // Page dots + search pill
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    repeat(pageCount) { index ->
                        val selected = index == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .size(if (selected) 8.dp else 7.dp)
                                .clip(CircleShape)
                                .background(
                                    LocalOverlayText.current.text.copy(
                                        alpha = if (selected) 0.95f else 0.45f,
                                    ),
                                ),
                        )
                    }
                }
                Spacer(Modifier.size(14.dp))
                LiquidGlassSurface(
                    shape = RoundedCornerShape(50),
                    level = GlassLevel.SUBTLE,
                    reduceEffects = reduceEffects,
                    modifier = Modifier.combinedClickable(onClick = onOpenSearch),
                ) {
                    Text(
                        text = "⌕  " + stringResource(R.string.ios_search_pill),
                        color = LocalOverlayText.current.text,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            }

            // Dock — Glass Ultra
            LiquidGlassSurface(
                shape = RoundedCornerShape(32.dp),
                level = GlassLevel.ULTRA,
                reduceEffects = reduceEffects,
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    state.dock.forEach { app ->
                        IosIconCell(
                            app = app,
                            homePrefs = homePrefs,
                            badgeCount = badgeFor(app, homePrefs, notificationPreviews),
                            showLabel = false,
                            iconSizeDp = 56,
                            onLaunchApp = onLaunchApp,
                            onAppLongClick = onAppLongClick,
                        )
                    }
                }
            }
        }
    }
}

private fun badgeFor(
    app: AppInfo,
    homePrefs: HomePrefs,
    previews: Map<String, AppNotificationPreview>,
): Int = if (homePrefs.showNotificationPreviews && homePrefs.showBadges) {
    previews[app.appKey]?.count ?: 0
} else {
    0
}

@Composable
private fun IosHomePage(
    apps: List<AppInfo>,
    duplicates: Set<String>,
    homePrefs: HomePrefs,
    notificationPreviews: Map<String, AppNotificationPreview>,
    onLaunchApp: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
) {
    if (apps.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(28.dp),
                level = GlassLevel.REGULAR,
                reduceEffects = homePrefs.reduceMotion || homePrefs.performanceMode,
                modifier = Modifier.padding(32.dp),
            ) {
                Text(
                    text = stringResource(R.string.ios_home_empty),
                    color = LocalOverlayText.current.text,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp),
                )
            }
        }
        return
    }
    // iOS proportions: 4x6 cells share the whole area between the status
    // bar and the page dots evenly (flexible spacing), icon 60-64dp derived
    // from the actual width. rc.10 top-packed a fixed-spacing lazy grid and
    // left the bottom third of the screen empty on tall displays.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val iconDp = (maxWidth / 4 * 0.68f).value.toInt().coerceIn(58, 62)
        val rows = apps.chunked(4)
        val rowCount = rows.size.coerceIn(1, 6)
        val pitch = minOf(maxHeight / rowCount, 140.dp)
        val topGap = (maxHeight - pitch * rowCount) * 0.18f
        Column(Modifier.fillMaxSize().padding(top = topGap)) {
            repeat(rowCount) { rowIndex ->
                Row(
                    modifier = Modifier.height(pitch).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val rowApps = rows.getOrNull(rowIndex).orEmpty()
                    repeat(4) { colIndex ->
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            rowApps.getOrNull(colIndex)?.let { app ->
                                IosIconCell(
                                    app = app,
                                    subLabel = duplicateSubLabelFor(app, duplicates),
                                    homePrefs = homePrefs,
                                    badgeCount = badgeFor(app, homePrefs, notificationPreviews),
                                    showLabel = true,
                                    iconSizeDp = iconDp,
                                    onLaunchApp = onLaunchApp,
                                    onAppLongClick = onAppLongClick,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun duplicateSubLabelFor(app: AppInfo, duplicates: Set<String>): String? {
    if (app.appLabel.trim().lowercase() !in duplicates) return null
    if (app.isWorkProfile || app.userSerialNumber != 0L) {
        return stringResource(R.string.work_section_title)
    }
    val differentiator = duplicateLabelDifferentiator(app)
    return differentiator.takeIf {
        it.isNotEmpty() && !it.equals(app.appLabel.trim(), ignoreCase = true)
    }
}

@Composable
private fun IosIconCell(
    app: AppInfo,
    subLabel: String? = null,
    homePrefs: HomePrefs,
    badgeCount: Int,
    showLabel: Boolean,
    iconSizeDp: Int,
    onLaunchApp: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val overlay = LocalOverlayText.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.combinedClickable(
            onClick = { onLaunchApp(app) },
            onLongClick = {
                if (!homePrefs.reduceMotion) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                onAppLongClick(app)
            },
        ),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box {
                AppIcon(app = app, size = iconSizeDp.dp)
                if (homePrefs.darkIcons) {
                    // Optional dark-icon treatment: a smoky squircle veil that
                    // deepens colors without replacing the app's own artwork.
                    Box(
                        modifier = Modifier
                            .size(iconSizeDp.dp)
                            .clip(SquircleShape)
                            .background(Color.Black.copy(alpha = 0.32f)),
                    )
                }
            }
            formatNotificationBadge(badgeCount)?.let { label ->
                NotificationCountBadge(
                    badgeLabel = label,
                    badgeStyle = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }
        if (showLabel) {
            Text(
                text = app.appLabel,
                color = overlay.text,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    shadow = overlay.shadow,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 5.dp, start = 2.dp, end = 2.dp).widthIn(max = 92.dp),
            )
            if (subLabel != null) {
                // Duplicate labels (two Authenticator apps) get a small
                // differentiator line instead of a truncated long label.
                Text(
                    text = subLabel,
                    color = overlay.textDim,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        shadow = overlay.shadow,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 92.dp),
                )
            }
        }
    }
}

@Composable
private fun AppLibraryPage(
    library: Map<AppLibraryCategory, List<AppInfo>>,
    duplicates: Set<String>,
    homePrefs: HomePrefs,
    notificationPreviews: Map<String, AppNotificationPreview>,
    onLaunchApp: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onOpenSearch: () -> Unit,
) {
    var expanded by remember { mutableStateOf<AppLibraryCategory?>(null) }
    val overlay = LocalOverlayText.current
    val reduceEffects = homePrefs.reduceMotion || homePrefs.performanceMode
    // Readability scrim: busy wallpaper script must not fight panels/labels.
    val scrimBase = if (overlay.isDarkText) Color.White else Color.Black
    val scrim = maxOf(scrimAlpha(homePrefs.scrimPercent), 0.30f)
    Column(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        scrimBase.copy(alpha = scrim * 0.85f),
                        scrimBase.copy(alpha = scrim),
                    ),
                ),
            )
            .padding(top = 10.dp),
    ) {
        Text(
            text = stringResource(R.string.app_library_title),
            color = overlay.text,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                shadow = overlay.shadow,
            ),
            modifier = Modifier.padding(bottom = 12.dp),
        )
        LiquidGlassSurface(
            shape = RoundedCornerShape(50),
            level = GlassLevel.REGULAR,
            reduceEffects = reduceEffects,
            modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onOpenSearch),
        ) {
            Text(
                text = "⌕  " + stringResource(R.string.search_placeholder),
                color = overlay.textDim,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        val openCategory = expanded
        if (openCategory != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .combinedClickable(onClick = { expanded = null })
                    .padding(bottom = 12.dp),
            ) {
                Text(
                    text = "‹  " + stringResource(categoryLabelRes(openCategory)),
                    color = overlay.text,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                )
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                val categoryApps = library[openCategory].orEmpty()
                items(categoryApps, key = { it.appKey }) { app ->
                    IosIconCell(
                        app = app,
                        subLabel = duplicateSubLabelFor(app, duplicates),
                        homePrefs = homePrefs,
                        badgeCount = badgeFor(app, homePrefs, notificationPreviews),
                        showLabel = true,
                        iconSizeDp = 58,
                        onLaunchApp = onLaunchApp,
                        onAppLongClick = onAppLongClick,
                    )
                }
            }
            return@Column
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(library.entries.toList(), key = { it.key.id }) { (category, apps) ->
              Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopStart) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(28.dp),
                    level = GlassLevel.REGULAR,
                    reduceEffects = reduceEffects,
                    modifier = Modifier.fillMaxWidth().combinedClickable(onClick = { expanded = category }),
                ) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Text(
                            text = stringResource(categoryLabelRes(category)),
                            color = overlay.text,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                shadow = overlay.shadow,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            apps.firstOrNull()?.let { big ->
                                IosIconCell(
                                    app = big,
                                    homePrefs = homePrefs,
                                    badgeCount = badgeFor(big, homePrefs, notificationPreviews),
                                    showLabel = false,
                                    iconSizeDp = if (apps.size <= 2) 46 else 54,
                                    onLaunchApp = onLaunchApp,
                                    onAppLongClick = onAppLongClick,
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val rowApps = apps.drop(1).take(2)
                                    rowApps.forEach { small ->
                                        IosIconCell(
                                            app = small,
                                            homePrefs = homePrefs,
                                            badgeCount = badgeFor(small, homePrefs, notificationPreviews),
                                            showLabel = false,
                                            iconSizeDp = 25,
                                            onLaunchApp = onLaunchApp,
                                            onAppLongClick = onAppLongClick,
                                        )
                                    }
                                    repeat(2 - rowApps.size) { Spacer(Modifier.size(25.dp)) }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    apps.drop(3).take(1).forEach { small ->
                                        IosIconCell(
                                            app = small,
                                            homePrefs = homePrefs,
                                            badgeCount = badgeFor(small, homePrefs, notificationPreviews),
                                            showLabel = false,
                                            iconSizeDp = 25,
                                            onLaunchApp = onLaunchApp,
                                            onAppLongClick = onAppLongClick,
                                        )
                                    }
                                    if (apps.size > 4) {
                                        Box(
                                            modifier = Modifier
                                                .size(25.dp)
                                                .clip(SquircleShape)
                                                .background(overlay.text.copy(alpha = 0.22f))
                                                .combinedClickable(onClick = { expanded = category }),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "+${apps.size - 4}",
                                                color = overlay.text,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
              }
            }
        }
    }
}

private fun categoryLabelRes(category: AppLibraryCategory): Int = when (category) {
    AppLibraryCategory.COMMUNICATION -> R.string.app_library_communication
    AppLibraryCategory.SOCIAL -> R.string.app_library_social
    AppLibraryCategory.FINANCE -> R.string.app_library_finance
    AppLibraryCategory.SHOPPING -> R.string.app_library_shopping
    AppLibraryCategory.TRAVEL -> R.string.app_library_travel
    AppLibraryCategory.PHOTO_VIDEO -> R.string.app_library_photo_video
    AppLibraryCategory.MUSIC -> R.string.app_library_music
    AppLibraryCategory.GAMES -> R.string.app_library_games
    AppLibraryCategory.NEWS -> R.string.app_library_news
    AppLibraryCategory.HEALTH -> R.string.app_library_health
    AppLibraryCategory.EDUCATION -> R.string.app_library_education
    AppLibraryCategory.PRODUCTIVITY -> R.string.app_library_productivity
    AppLibraryCategory.ENTERTAINMENT -> R.string.app_library_entertainment
    AppLibraryCategory.UTILITIES -> R.string.app_library_utilities
    AppLibraryCategory.OTHER -> R.string.app_library_other
}
