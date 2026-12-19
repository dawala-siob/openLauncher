package io.github.bonfiglioalessio.openlauncher.data.model

import io.github.bonfiglioalessio.openlauncher.data.notification.AppNotificationPreview
import io.github.bonfiglioalessio.openlauncher.data.notification.HubNotificationItem

/**
 * Stealth Vault V1 invisibility rules.
 *
 * Vault membership reuses the persisted `hidden_app_keys` set, so apps hidden by older
 * builds migrate into the vault automatically. A vault app must not surface on any normal
 * launcher surface (drawer, search, favorites, folders, shortcuts, chips, badges,
 * notifications, widgets, pickers); the only place it is listed is the vault manager in
 * Settings > Privacy. Private Space apps are never vault members: they have their own
 * system lock and are never persisted, so a stale key can never hide them here.
 */
fun AppInfo.isInVault(vaultKeys: Set<String>): Boolean =
    !isPrivateSpace && appKey in vaultKeys

/** True when [packageName] in profile [userSerialNumber] is a vault app. */
fun isVaultAppKey(packageName: String, userSerialNumber: Long, vaultKeys: Set<String>): Boolean =
    "$packageName|$userSerialNumber" in vaultKeys

/** Packages that have at least one vault profile; for package-only surfaces (media, mute list). */
fun vaultPackages(vaultKeys: Set<String>): Set<String> =
    vaultKeys.mapTo(HashSet()) { it.substringBeforeLast('|') }

/** Apps that may be shown outside the vault manager. */
fun visibleAppsOutsideVault(apps: List<AppInfo>, vaultKeys: Set<String>): List<AppInfo> =
    if (vaultKeys.isEmpty()) apps else apps.filterNot { it.isInVault(vaultKeys) }

/**
 * Search results outside the vault. Unlike the old hidden-apps behaviour, an exact
 * full-name match does NOT reveal a vault app: no query (prefix, fuzzy, initials or
 * exact) ever returns one.
 */
fun searchAppsOutsideVault(
    apps: List<AppInfo>,
    rawQuery: String,
    vaultKeys: Set<String>,
): List<AppInfo> {
    val trimmed = rawQuery.trim()
    if (trimmed.isEmpty()) return emptyList()
    val normalized = normalizeAppLabel(trimmed)
    return apps.mapNotNull { app ->
        if (app.isInVault(vaultKeys)) return@mapNotNull null
        // A renamed app is still found by its original name.
        val systemNormalized = if (app.hasCustomLabel) normalizeAppLabel(app.systemLabel) else null
        val score = maxOf(
            scoreAppSearchMatch(
                appLabel = app.appLabel,
                normalizedLabel = app.normalizedLabel,
                rawQuery = trimmed,
                normalizedQuery = normalized,
            ),
            if (systemNormalized == null) {
                0
            } else {
                scoreAppSearchMatch(
                    appLabel = app.systemLabel,
                    normalizedLabel = systemNormalized,
                    rawQuery = trimmed,
                    normalizedQuery = normalized,
                )
            },
        )
        if (score > 0) score to app else null
    }
        .sortedWith(
            compareByDescending<Pair<Int, AppInfo>> { it.first }
                .thenBy { it.second.isProfilePaused }
                .thenBy { it.second }
        )
        .map { it.second }
}

/** Notification badges/previews with vault apps removed (no count may leak). */
fun filterVaultNotificationPreviews(
    previews: Map<String, AppNotificationPreview>,
    vaultKeys: Set<String>,
): Map<String, AppNotificationPreview> =
    if (vaultKeys.isEmpty()) previews else previews.filterKeys { it !in vaultKeys }

/** Hub/inline notifications with vault apps removed. */
fun filterVaultHubNotifications(
    items: List<HubNotificationItem>,
    vaultKeys: Set<String>,
): List<HubNotificationItem> =
    if (vaultKeys.isEmpty()) items else items.filterNot { it.appKey in vaultKeys }
