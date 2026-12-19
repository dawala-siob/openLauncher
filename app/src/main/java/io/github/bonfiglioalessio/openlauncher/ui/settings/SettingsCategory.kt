package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.bonfiglioalessio.openlauncher.R

internal enum class SettingsCategory(
    @param:StringRes val titleRes: Int,
    @param:StringRes val subtitleRes: Int,
    @param:DrawableRes val iconRes: Int,
) {
    APPEARANCE(
        titleRes = R.string.settings_section_appearance,
        subtitleRes = R.string.settings_category_appearance_desc,
        iconRes = R.drawable.ic_palette,
    ),
    HOME(
        titleRes = R.string.settings_category_home,
        subtitleRes = R.string.settings_category_home_desc,
        iconRes = R.drawable.ic_home,
    ),
    NAVIGATION_AND_SEARCH(
        titleRes = R.string.settings_category_navigation_search,
        subtitleRes = R.string.settings_category_navigation_search_desc,
        iconRes = R.drawable.ic_search,
    ),
    PRIVACY(
        titleRes = R.string.settings_category_privacy,
        subtitleRes = R.string.settings_category_privacy_desc,
        iconRes = R.drawable.ic_lock,
    ),
    SYSTEM_AND_BACKUP(
        titleRes = R.string.settings_category_system_backup,
        subtitleRes = R.string.settings_category_system_backup_desc,
        iconRes = R.drawable.ic_settings,
    ),
}

internal fun SettingsCategory.needsAttention(
    notifAccessMissing: Boolean,
    accessibilityMissing: Boolean,
    contactsPermissionMissing: Boolean,
): Boolean = when (this) {
    SettingsCategory.HOME -> notifAccessMissing
    SettingsCategory.NAVIGATION_AND_SEARCH -> accessibilityMissing || contactsPermissionMissing
    SettingsCategory.APPEARANCE,
    SettingsCategory.PRIVACY,
    SettingsCategory.SYSTEM_AND_BACKUP,
    -> false
}
