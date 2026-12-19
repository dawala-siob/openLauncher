package io.github.bonfiglioalessio.openlauncher.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_TEXT_SCALE_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_TEXT_SCALE_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.ui.components.AppIcon
import io.github.bonfiglioalessio.openlauncher.ui.home.widgetHeightLabelRes
import io.github.bonfiglioalessio.openlauncher.util.BottomBarMode
import io.github.bonfiglioalessio.openlauncher.util.ClockFormat
import io.github.bonfiglioalessio.openlauncher.util.ClockStyle
import io.github.bonfiglioalessio.openlauncher.util.MrobisWallpaperVariant
import io.github.bonfiglioalessio.openlauncher.util.ThemeMode
import io.github.bonfiglioalessio.openlauncher.util.renderMrobisWallpaper
import io.github.bonfiglioalessio.openlauncher.util.WebSearchEngine
import kotlin.math.roundToInt

@Composable
internal fun SettingsHubContent(
    notifAccessMissing: Boolean,
    accessibilityMissing: Boolean,
    contactsPermissionMissing: Boolean,
    onSelectCategory: (SettingsCategory) -> Unit,
) {
    SettingsCategory.entries.forEach { category ->
        SettingsCategoryRow(
            iconRes = category.iconRes,
            title = stringResource(category.titleRes),
            subtitle = stringResource(category.subtitleRes),
            showAttentionDot = category.needsAttention(
                notifAccessMissing = notifAccessMissing,
                accessibilityMissing = accessibilityMissing,
                contactsPermissionMissing = contactsPermissionMissing,
            ),
            onClick = { onSelectCategory(category) },
        )
    }
    SettingsFooter()
}

@Composable
internal fun AppearanceSettingsContent(
    homePrefs: HomePrefs,
    prefsRepository: PrefsRepository,
    themeMode: ThemeMode,
    selectedPackLabel: String,
    selectedClockStyle: ClockStyle,
    selectedClockFontLabel: String,
    selectedClockFormat: ClockFormat,
    onOpenThemeDialog: () -> Unit,
    onOpenIconPackDialog: () -> Unit,
    onOpenClockDialog: () -> Unit,
    onTextScaleChangeFinished: (Int) -> Unit,
    onSeparateTextSizesChange: (Boolean) -> Unit,
    onHomeTextSpChangeFinished: (Int) -> Unit,
    onDrawerTextSpChangeFinished: (Int) -> Unit,
    onWallpaperDimChangeFinished: (Int) -> Unit,
    onHideStatusBarChange: (Boolean) -> Unit,
    onHideNavBarChange: (Boolean) -> Unit,
    wallpaperAutoTheme: Boolean,
    onWallpaperAutoThemeChange: (Boolean) -> Unit,
    onApplyWallpaper: (MrobisWallpaperVariant) -> Unit,
) {
    var textScaleSlider by remember(homePrefs.textSizeScale) {
        mutableFloatStateOf(homePrefs.textSizeScale)
    }
    var homeTextSpSlider by remember(homePrefs.homeTextSizeSp) {
        mutableFloatStateOf(homePrefs.homeTextSizeSp.toFloat())
    }
    var drawerTextSpSlider by remember(homePrefs.drawerTextSizeSp) {
        mutableFloatStateOf(homePrefs.drawerTextSizeSp.toFloat())
    }
    var wallpaperDimSlider by remember(homePrefs.wallpaperDimPercent) {
        mutableFloatStateOf(homePrefs.wallpaperDimPercent.toFloat())
    }

    SectionHeader(stringResource(R.string.settings_subsection_style))
    SettingsAction(
        title = stringResource(R.string.settings_theme),
        subtitle = themeModeLabel(themeMode),
        onClick = onOpenThemeDialog,
    )
    SettingsAction(
        title = stringResource(R.string.settings_icon_pack),
        subtitle = selectedPackLabel,
        onClick = onOpenIconPackDialog,
    )
    SettingsAction(
        title = stringResource(R.string.settings_clock_title),
        subtitle = "${stringResource(selectedClockStyle.labelRes)} · $selectedClockFontLabel · ${
            stringResource(selectedClockFormat.labelRes)
        }",
        onClick = onOpenClockDialog,
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_subsection_text))
    SettingsSliderRow(
        title = stringResource(R.string.settings_text_size),
        valueLabel = "${(textScaleSlider * 100).roundToInt()}%",
        value = textScaleSlider,
        onValueChange = { textScaleSlider = it },
        onValueChangeFinished = { onTextScaleChangeFinished((textScaleSlider * 100).roundToInt()) },
        valueRange = MIN_TEXT_SCALE_PERCENT / 100f..MAX_TEXT_SCALE_PERCENT / 100f,
        steps = (MAX_TEXT_SCALE_PERCENT - MIN_TEXT_SCALE_PERCENT) / 5 - 1,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_separate_text_sizes),
        subtitle = stringResource(R.string.settings_separate_text_sizes_desc),
        checked = homePrefs.separateTextSizes,
        onCheckedChange = onSeparateTextSizesChange,
    )
    if (homePrefs.separateTextSizes) {
        TextSizeSpSlider(
            title = stringResource(R.string.settings_home_text_size),
            value = homeTextSpSlider,
            onValueChange = { homeTextSpSlider = it },
            onValueChangeFinished = { onHomeTextSpChangeFinished(homeTextSpSlider.roundToInt()) },
        )
        TextSizeSpSlider(
            title = stringResource(R.string.settings_drawer_text_size),
            value = drawerTextSpSlider,
            onValueChange = { drawerTextSpSlider = it },
            onValueChangeFinished = { onDrawerTextSpChangeFinished(drawerTextSpSlider.roundToInt()) },
        )
    }

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_subsection_screen))
    val dimRounded = wallpaperDimSlider.roundToInt()
    SettingsSliderRow(
        title = stringResource(R.string.settings_wallpaper_dim),
        valueLabel = if (dimRounded == 0) stringResource(R.string.settings_off) else "$dimRounded%",
        subtitle = stringResource(R.string.settings_wallpaper_dim_desc),
        value = wallpaperDimSlider,
        onValueChange = { wallpaperDimSlider = it },
        onValueChangeFinished = { onWallpaperDimChangeFinished(wallpaperDimSlider.roundToInt()) },
        valueRange = 0f..70f,
        steps = 13,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_hide_status_bar),
        subtitle = stringResource(R.string.settings_hide_status_bar_desc),
        checked = homePrefs.hideStatusBar,
        onCheckedChange = onHideStatusBarChange,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_hide_nav_bar),
        subtitle = stringResource(R.string.settings_hide_nav_bar_desc),
        checked = homePrefs.hideNavBar,
        onCheckedChange = onHideNavBarChange,
    )
    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_wallpaper_siobi))
    Text(
        text = stringResource(R.string.settings_wallpaper_siobi_desc),
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        listOf(
            MrobisWallpaperVariant.DARK to R.string.settings_wallpaper_dark,
            MrobisWallpaperVariant.LIGHT to R.string.settings_wallpaper_light,
        ).forEach { (variant, labelRes) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val preview = remember(variant) {
                    renderMrobisWallpaper(270, 480, variant).asImageBitmap()
                }
                Image(
                    bitmap = preview,
                    contentDescription = stringResource(labelRes),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(108.dp)
                        .aspectRatio(9f / 16f)
                        .clickable { onApplyWallpaper(variant) },
                )
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
    SettingsAction(
        title = stringResource(R.string.settings_wallpaper_install_dark),
        subtitle = stringResource(R.string.settings_wallpaper_install_desc),
        onClick = { onApplyWallpaper(MrobisWallpaperVariant.DARK) },
    )
    SettingsAction(
        title = stringResource(R.string.settings_wallpaper_install_light),
        subtitle = stringResource(R.string.settings_wallpaper_install_desc),
        onClick = { onApplyWallpaper(MrobisWallpaperVariant.LIGHT) },
    )
    SettingsToggle(
        title = stringResource(R.string.settings_wallpaper_auto_theme),
        subtitle = stringResource(R.string.settings_wallpaper_auto_theme_desc),
        checked = wallpaperAutoTheme,
        onCheckedChange = onWallpaperAutoThemeChange,
    )
    DesignSettingsSection(homePrefs = homePrefs, prefsRepository = prefsRepository)
}

@Composable
internal fun HomeSettingsContent(
    homePrefs: HomePrefs,
    prefsRepository: PrefsRepository,
    homeItemsCount: Int,
    notifAccessMissing: Boolean,
    isCalendarGranted: Boolean,
    onOpenEditFavorites: () -> Unit,
    onOpenFavoritesDisplayModeDialog: () -> Unit,
    onShowHomeWidgetsChange: (Boolean) -> Unit,
    onOpenEditWidgets: () -> Unit,
    onOpenEditQuickChips: () -> Unit,
    onShowMediaWidgetChange: (Boolean) -> Unit,
    onRequestCalendarAccess: () -> Unit,
    onOpenNotifAccess: () -> Unit,
    onShowNotificationPreviewsChange: (Boolean) -> Unit,
    onOpenInlineNotificationsDialog: () -> Unit,
    onApplyQuickChipsPreset: () -> Unit,
    onCreateFolderPreset: () -> Unit,
) {
    SectionHeader(stringResource(R.string.settings_section_favorites))
    SettingsAction(
        title = stringResource(R.string.settings_manage_favorites),
        subtitle = pluralStringResource(
            R.plurals.settings_favorites_count,
            homeItemsCount,
            homeItemsCount,
        ),
        onClick = onOpenEditFavorites,
    )
    SettingsAction(
        title = stringResource(R.string.settings_favorites_display_mode),
        subtitle = favoritesDisplayModeLabel(homePrefs.resolvedFavoritesDisplayMode),
        onClick = onOpenFavoritesDisplayModeDialog,
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_section_home_widgets))
    SettingsToggle(
        title = stringResource(R.string.settings_show_home_widgets),
        subtitle = stringResource(R.string.settings_show_home_widgets_desc),
        checked = homePrefs.showHomeWidgets,
        onCheckedChange = onShowHomeWidgetsChange,
    )
    if (homePrefs.showHomeWidgets) {
        SettingsAction(
            title = stringResource(R.string.settings_calendar_access),
            subtitle = stringResource(
                if (isCalendarGranted) R.string.settings_calendar_granted else R.string.settings_calendar_not_granted,
            ),
            onClick = {
                if (!isCalendarGranted) {
                    onRequestCalendarAccess()
                }
            },
        )
    }
    val carouselHeightPreset = WidgetCarouselHeight.fromId(homePrefs.widgetCarouselHeight)
    val carouselHeightLabel = stringResource(widgetHeightLabelRes(carouselHeightPreset))
    SettingsAction(
        title = stringResource(R.string.settings_widget_carousel),
        subtitle = if (homePrefs.homeWidgets.isEmpty()) {
            stringResource(R.string.settings_widget_carousel_empty)
        } else {
            pluralStringResource(
                R.plurals.settings_widget_carousel_summary,
                homePrefs.homeWidgets.size,
                homePrefs.homeWidgets.size,
                carouselHeightLabel,
            )
        },
        onClick = onOpenEditWidgets,
    )
    BuiltInWidgetManager(homePrefs = homePrefs, prefsRepository = prefsRepository)
    SettingsAction(
        title = stringResource(R.string.settings_quick_chips_title),
        subtitle = if (!homePrefs.showQuickChips) {
            stringResource(R.string.settings_off)
        } else {
            pluralStringResource(
                R.plurals.settings_quick_chips_on_summary,
                homePrefs.quickChips.size,
                homePrefs.quickChips.size,
            )
        },
        onClick = onOpenEditQuickChips,
    )
    SettingsAction(
        title = stringResource(R.string.settings_quick_chips_preset),
        subtitle = stringResource(R.string.settings_quick_chips_preset_desc),
        onClick = onApplyQuickChipsPreset,
    )
    SettingsAction(
        title = stringResource(R.string.settings_folder_preset),
        subtitle = stringResource(R.string.settings_folder_preset_desc),
        onClick = onCreateFolderPreset,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_media_widget),
        subtitle = stringResource(R.string.settings_media_widget_desc),
        checked = homePrefs.showMediaWidget,
        onCheckedChange = onShowMediaWidgetChange,
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_section_notifications))
    if (notifAccessMissing) {
        SettingsAction(
            title = stringResource(R.string.settings_enable_notif_access),
            subtitle = stringResource(R.string.settings_enable_notif_access_hub_desc),
            onClick = onOpenNotifAccess,
        )
    }
    SettingsToggle(
        title = stringResource(R.string.settings_notif_badges),
        subtitle = stringResource(R.string.settings_notif_badges_desc),
        checked = homePrefs.showNotificationPreviews,
        onCheckedChange = onShowNotificationPreviewsChange,
    )
    SettingsAction(
        title = stringResource(R.string.settings_inline_notif_title),
        subtitle = formatInlineNotificationsSummary(
            favorites = homePrefs.inlineNotificationsFavorites,
            folders = homePrefs.inlineNotificationsFolders,
            appList = homePrefs.inlineNotificationsAppList,
            favoritesLabel = stringResource(R.string.settings_inline_notif_favorites),
            foldersLabel = stringResource(R.string.settings_inline_notif_folders),
            appListLabel = stringResource(R.string.settings_inline_notif_app_list),
            offLabel = stringResource(R.string.settings_off),
        ),
        onClick = onOpenInlineNotificationsDialog,
    )
}

@Composable
internal fun NavigationAndSearchSettingsContent(
    homePrefs: HomePrefs,
    selectedBottomBarMode: BottomBarMode,
    selectedWebSearchEngine: WebSearchEngine,
    isContactsGranted: Boolean,
    swipeRightSubtitle: String,
    swipeLeftSubtitle: String,
    isAccessibilityEnabled: Boolean,
    onOpenBottomBarDialog: () -> Unit,
    onOpenSearchEngineDialog: () -> Unit,
    onSearchContactsChange: (Boolean) -> Unit,
    onEditSwipeRight: () -> Unit,
    onEditSwipeLeft: () -> Unit,
    onDoubleTapToLockChange: (Boolean) -> Unit,
    onOpenAccessibilityDisclosure: () -> Unit,
    onLeftHandModeChange: (Boolean) -> Unit,
    onAlphabetOnBothSidesChange: (Boolean) -> Unit,
    onShowAlphabetOnHomeChange: (Boolean) -> Unit,
    onAlphabetPosChangeFinished: (Int) -> Unit,
) {
    var alphabetPosSlider by remember(homePrefs.alphabetRailPositionPercent) {
        mutableFloatStateOf(homePrefs.alphabetRailPositionPercent.toFloat())
    }

    SectionHeader(stringResource(R.string.settings_subsection_search))
    SettingsAction(
        title = stringResource(R.string.settings_bottom_bar),
        subtitle = when (selectedBottomBarMode) {
            BottomBarMode.NONE -> stringResource(R.string.bottom_bar_off)
            BottomBarMode.SEARCH -> stringResource(R.string.bottom_bar_search)
            BottomBarMode.GEMINI -> stringResource(R.string.bottom_bar_gemini)
        },
        onClick = onOpenBottomBarDialog,
    )
    SettingsAction(
        title = stringResource(R.string.settings_web_search_engine),
        subtitle = selectedWebSearchEngine.label,
        onClick = onOpenSearchEngineDialog,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_search_contacts),
        subtitle = stringResource(
            if (homePrefs.searchContacts && !isContactsGranted) {
                R.string.settings_search_contacts_needs_permission
            } else {
                R.string.settings_search_contacts_desc
            },
        ),
        checked = homePrefs.searchContacts && isContactsGranted,
        onCheckedChange = onSearchContactsChange,
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_section_gestures))
    SettingsAction(
        title = stringResource(R.string.settings_swipe_right),
        subtitle = swipeRightSubtitle,
        onClick = onEditSwipeRight,
    )
    SettingsAction(
        title = stringResource(R.string.settings_swipe_left),
        subtitle = swipeLeftSubtitle,
        onClick = onEditSwipeLeft,
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        SettingsToggle(
            title = stringResource(R.string.settings_double_tap_lock),
            subtitle = stringResource(R.string.settings_double_tap_lock_desc),
            checked = homePrefs.doubleTapToLock,
            onCheckedChange = onDoubleTapToLockChange,
        )
        if (homePrefs.doubleTapToLock && !isAccessibilityEnabled) {
            SettingsAction(
                title = stringResource(R.string.settings_enable_accessibility),
                subtitle = stringResource(R.string.settings_enable_accessibility_desc),
                onClick = onOpenAccessibilityDisclosure,
            )
        }
    }

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_section_drawer))
    SettingsToggle(
        title = stringResource(R.string.settings_left_hand_mode),
        subtitle = stringResource(R.string.settings_left_hand_mode_desc),
        checked = homePrefs.leftHandMode,
        onCheckedChange = onLeftHandModeChange,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_alphabet_both_sides),
        subtitle = stringResource(R.string.settings_alphabet_both_sides_desc),
        checked = homePrefs.alphabetOnBothSides,
        onCheckedChange = onAlphabetOnBothSidesChange,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_show_alphabet_home),
        subtitle = stringResource(R.string.settings_show_alphabet_home_desc),
        checked = homePrefs.showAlphabetOnHome,
        onCheckedChange = onShowAlphabetOnHomeChange,
    )
    val posRounded = alphabetPosSlider.roundToInt()
    SettingsSliderRow(
        title = stringResource(R.string.settings_alphabet_position),
        valueLabel = "$posRounded%",
        subtitle = stringResource(R.string.settings_alphabet_position_desc),
        value = alphabetPosSlider,
        onValueChange = { alphabetPosSlider = it },
        onValueChangeFinished = { onAlphabetPosChangeFinished(alphabetPosSlider.roundToInt()) },
        valueRange = 0f..100f,
        steps = 19,
    )
}

@Composable
internal fun PrivacySettingsContent(
    vaultApps: List<AppInfo>,
    onOpenAddPicker: () -> Unit,
    onRemoveFromVault: (AppInfo) -> Unit,
) {
    SectionHeader(stringResource(R.string.settings_hidden_apps))
    Text(
        text = stringResource(R.string.settings_hidden_apps_desc),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f),
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.settings_vault_limit_warning),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f),
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.settings_vault_migration_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f),
    )
    Spacer(modifier = Modifier.height(12.dp))
    if (vaultApps.isEmpty()) {
        Text(
            text = stringResource(R.string.settings_hidden_apps_none),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
        )
    } else {
        Text(
            text = pluralStringResource(
                R.plurals.settings_hidden_apps_count,
                vaultApps.size,
                vaultApps.size,
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
        )
        Spacer(modifier = Modifier.height(4.dp))
        vaultApps.forEach { app ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(app = app, size = 32.dp)
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = app.appLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (app.isWorkProfile) {
                        Text(
                            text = stringResource(R.string.work_section_title),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                        )
                    }
                }
                TextButton(onClick = { onRemoveFromVault(app) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_lock_open),
                        contentDescription = null,
                        modifier = Modifier.width(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.show_in_drawer),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
    Spacer(modifier = Modifier.height(8.dp))
    SettingsAction(
        title = stringResource(R.string.settings_vault_add),
        subtitle = stringResource(R.string.settings_vault_add_desc),
        onClick = onOpenAddPicker,
    )
}

@Composable
internal fun SystemAndBackupSettingsContent(
    selectedLanguageLabel: String,
    autoBackupEnabled: Boolean,
    autoBackupFolderChosen: Boolean,
    autoBackupLastLabel: String,
    autoBackupLastFailed: Boolean,
    crashReportCount: Int,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onAutoBackupEnabledChange: (Boolean) -> Unit,
    onChooseAutoBackupFolder: () -> Unit,
    onAutoBackupNow: () -> Unit,
    onRefreshApps: () -> Unit,
    onOpenDefaultLauncher: () -> Unit,
    onOpenLanguageDialog: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onShareCrashLog: () -> Unit,
    onDeleteCrashLog: () -> Unit,
) {
    SectionHeader(stringResource(R.string.settings_section_backup))
    SettingsAction(
        title = stringResource(R.string.settings_backup_export),
        subtitle = stringResource(R.string.settings_backup_export_desc),
        onClick = onExportBackup,
    )
    SettingsAction(
        title = stringResource(R.string.settings_backup_import),
        subtitle = stringResource(R.string.settings_backup_import_desc),
        onClick = onImportBackup,
    )
    SettingsToggle(
        title = stringResource(R.string.settings_auto_backup),
        subtitle = stringResource(R.string.settings_auto_backup_desc),
        checked = autoBackupEnabled,
        onCheckedChange = onAutoBackupEnabledChange,
    )
    SettingsAction(
        title = stringResource(R.string.settings_auto_backup_folder),
        subtitle = stringResource(
            if (autoBackupFolderChosen) {
                R.string.settings_auto_backup_folder_chosen
            } else {
                R.string.settings_auto_backup_folder_none
            },
        ),
        onClick = onChooseAutoBackupFolder,
    )
    SettingsAction(
        title = stringResource(R.string.settings_auto_backup_now),
        subtitle = if (autoBackupLastFailed) {
            stringResource(R.string.settings_auto_backup_failed)
        } else {
            autoBackupLastLabel
        },
        onClick = onAutoBackupNow,
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_section_system))
    SettingsAction(
        title = stringResource(R.string.settings_refresh_apps),
        subtitle = stringResource(R.string.settings_refresh_apps_desc),
        onClick = onRefreshApps,
    )
    SettingsAction(
        title = stringResource(R.string.settings_default_launcher),
        subtitle = stringResource(R.string.settings_default_launcher_desc),
        onClick = onOpenDefaultLauncher,
    )
    SettingsAction(
        title = stringResource(R.string.settings_language),
        subtitle = selectedLanguageLabel,
        onClick = onOpenLanguageDialog,
    )
    SettingsAction(
        title = stringResource(R.string.settings_onboarding),
        subtitle = stringResource(R.string.settings_onboarding_desc),
        onClick = onOpenOnboarding,
    )

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    UpdateSettingsSection()

    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
    SectionHeader(stringResource(R.string.settings_section_about))
    Text(
        text = stringResource(R.string.settings_about_desc),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
    )
    SettingsAction(
        title = stringResource(R.string.settings_crash_log),
        subtitle = if (crashReportCount == 0) {
            stringResource(R.string.settings_crash_log_none)
        } else {
            pluralStringResource(
                R.plurals.settings_crash_log_count,
                crashReportCount,
                crashReportCount,
            )
        },
        onClick = onShareCrashLog,
    )
    if (crashReportCount > 0) {
        SettingsAction(
            title = stringResource(R.string.settings_crash_log_delete),
            subtitle = stringResource(R.string.settings_crash_log_delete_desc),
            onClick = onDeleteCrashLog,
        )
    }
}

@Composable
internal fun SettingsFooter() {
    val context = LocalContext.current
    val appVersion = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "1.0.0" }
    }
    Spacer(modifier = Modifier.height(28.dp))
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
    Spacer(modifier = Modifier.height(20.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(
                R.string.settings_footer_version,
                stringResource(R.string.app_name),
                appVersion,
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.settings_footer_license),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.settings_footer_repo),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clickable {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://github.com/dawala-siob/openLauncher"),
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                }
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
