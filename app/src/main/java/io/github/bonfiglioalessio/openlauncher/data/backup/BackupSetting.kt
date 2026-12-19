package io.github.bonfiglioalessio.openlauncher.data.backup

import androidx.datastore.preferences.core.Preferences
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_AREA_TEXT_SP
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_TEXT_SCALE_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_WIDGET_CORNER_RADIUS_DP
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_AREA_TEXT_SP
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_TEXT_SCALE_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.WIDGET_CORNER_RADIUS_AUTO
import io.github.bonfiglioalessio.openlauncher.data.model.AccentColor
import io.github.bonfiglioalessio.openlauncher.data.model.HomeLayoutMode
import io.github.bonfiglioalessio.openlauncher.data.model.IconShape
import io.github.bonfiglioalessio.openlauncher.data.model.ListDensity
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_CARD_RADIUS_DP
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_HOME_ICON_DP
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_SCRIM_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_HOME_ICON_DP
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.model.parseBuiltInWidgets
import io.github.bonfiglioalessio.openlauncher.data.model.serializeBuiltInWidgets
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.util.BUILTIN_OUTLINE_ICON_PACK
import io.github.bonfiglioalessio.openlauncher.util.BottomBarMode
import io.github.bonfiglioalessio.openlauncher.util.ClockFontPreset
import io.github.bonfiglioalessio.openlauncher.util.ClockFormat
import io.github.bonfiglioalessio.openlauncher.util.ClockStyle
import io.github.bonfiglioalessio.openlauncher.util.FavoritesDisplayMode
import io.github.bonfiglioalessio.openlauncher.util.ThemeMode
import io.github.bonfiglioalessio.openlauncher.util.WebSearchEngine

/**
 * Plain settings a backup carries, named after their DataStore keys. Settings that point at
 * apps (hidden apps, names, quick chips, gestures) are handled apart because their app keys
 * must be remapped. Widgets, the imported font file and search history are never included.
 */
sealed class BackupSetting(val name: String) {
    class Flag(val key: Preferences.Key<Boolean>) : BackupSetting(key.name)

    class Number(val key: Preferences.Key<Int>, val range: IntRange) : BackupSetting(key.name)

    /** [normalize] returns the stored id, or null for a value this build does not know. */
    class Choice(
        val key: Preferences.Key<String>,
        val normalize: (String) -> String?,
    ) : BackupSetting(key.name)

    companion object {
        val all: List<BackupSetting> = listOf(
            Flag(PrefsRepository.HIDE_STATUS_BAR),
            Flag(PrefsRepository.HIDE_NAV_BAR),
            Flag(PrefsRepository.LEFT_HAND_MODE),
            Flag(PrefsRepository.ALPHABET_ON_BOTH_SIDES),
            Flag(PrefsRepository.SHOW_MEDIA_WIDGET),
            Flag(PrefsRepository.SHOW_NOTIFICATION_PREVIEWS),
            Flag(PrefsRepository.INLINE_NOTIFICATIONS_FAVORITES),
            Flag(PrefsRepository.INLINE_NOTIFICATIONS_FOLDERS),
            Flag(PrefsRepository.INLINE_NOTIFICATIONS_APP_LIST),
            Flag(PrefsRepository.DOUBLE_TAP_TO_LOCK),
            Flag(PrefsRepository.SHOW_ALPHABET_ON_HOME),
            Flag(PrefsRepository.SHOW_HOME_WIDGETS),
            Flag(PrefsRepository.SHOW_QUICK_CHIPS),
            Flag(PrefsRepository.SHOW_FAVORITE_LABELS),
            Flag(PrefsRepository.WIDGET_MONOCHROME_THEME),
            Flag(PrefsRepository.SEPARATE_TEXT_SIZES),
            Flag(PrefsRepository.SEARCH_CONTACTS),
            Flag(PrefsRepository.ICON_SHAPE_IN_DRAWER),
            Flag(PrefsRepository.SHOW_BADGES),
            Flag(PrefsRepository.REDUCE_MOTION),
            Flag(PrefsRepository.PERFORMANCE_MODE),
            Flag(PrefsRepository.DARK_ICONS),
            Number(PrefsRepository.TEXT_SIZE_SCALE, MIN_TEXT_SCALE_PERCENT..MAX_TEXT_SCALE_PERCENT),
            Number(PrefsRepository.HOME_TEXT_SIZE_SP, MIN_AREA_TEXT_SP..MAX_AREA_TEXT_SP),
            Number(PrefsRepository.DRAWER_TEXT_SIZE_SP, MIN_AREA_TEXT_SP..MAX_AREA_TEXT_SP),
            Number(PrefsRepository.WALLPAPER_DIM_PERCENT, 0..70),
            Number(PrefsRepository.ALPHABET_RAIL_POSITION_PERCENT, 0..100),
            Number(PrefsRepository.WIDGET_CORNER_RADIUS_DP, WIDGET_CORNER_RADIUS_AUTO..MAX_WIDGET_CORNER_RADIUS_DP),
            Number(PrefsRepository.SCRIM_PERCENT, 0..MAX_SCRIM_PERCENT),
            Number(PrefsRepository.CARD_RADIUS_DP, 0..MAX_CARD_RADIUS_DP),
            Number(PrefsRepository.GRID_COLUMNS, 4..6),
            Number(PrefsRepository.HOME_ICON_SIZE_DP, MIN_HOME_ICON_DP..MAX_HOME_ICON_DP),
            Choice(PrefsRepository.THEME_MODE) { id -> ThemeMode.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.CLOCK_STYLE) { id -> ClockStyle.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.CLOCK_FORMAT) { id -> ClockFormat.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.CLOCK_FONT_PRESET) { id -> ClockFontPreset.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.BOTTOM_BAR_MODE) { id -> BottomBarMode.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.WEB_SEARCH_ENGINE) { id -> WebSearchEngine.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.WIDGET_CAROUSEL_HEIGHT) { id ->
                WidgetCarouselHeight.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.FAVORITES_DISPLAY_MODE) { id ->
                FavoritesDisplayMode.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.ACCENT_COLOR) { id -> AccentColor.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.LIST_DENSITY) { id -> ListDensity.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.HOME_LAYOUT_MODE) { id -> HomeLayoutMode.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.ICON_SHAPE) { id -> IconShape.entries.idOrNull(id) { it.id } },
            // Built-in widgets carry no app references, so they are vault-safe in backups.
            Choice(PrefsRepository.BUILTIN_WIDGETS_RAW) { id ->
                serializeBuiltInWidgets(parseBuiltInWidgets(id)).ifEmpty { null }
            },
            Choice(PrefsRepository.ICON_PACK_PACKAGE) { id ->
                id.trim().takeIf { it == BUILTIN_OUTLINE_ICON_PACK || isPlausiblePackageName(it) }
            },
        )
    }
}

private inline fun <T> List<T>.idOrNull(value: String, id: (T) -> String): String? =
    firstOrNull { id(it) == value }?.let(id)
