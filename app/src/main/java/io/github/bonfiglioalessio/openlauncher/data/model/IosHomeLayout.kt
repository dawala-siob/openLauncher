package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable

/**
 * Liquid Glass home layout (I1): paged 4x6 grid plus a 4-slot dock.
 * Items are app keys (`package|userSerial`); folders/widgets join in I2.
 * Stored keys are never deleted when an app enters the vault — resolution
 * filters them out so they reappear unchanged when the app leaves it.
 */
@Immutable
data class IosHomeLayout(
    val dock: List<String> = emptyList(),
    val pages: List<List<String>> = emptyList(),
)

const val IOS_GRID_COLUMNS = 4
const val IOS_GRID_ROWS = 6
const val IOS_PAGE_SIZE = IOS_GRID_COLUMNS * IOS_GRID_ROWS
const val IOS_DOCK_SIZE = 4

fun serializeIosHomeLayout(layout: IosHomeLayout): String = buildString {
    append("dock:").append(layout.dock.take(IOS_DOCK_SIZE).joinToString(","))
    layout.pages.forEach { page ->
        append('\n').append("page:").append(page.take(IOS_PAGE_SIZE).joinToString(","))
    }
}

fun parseIosHomeLayout(raw: String?): IosHomeLayout? {
    if (raw.isNullOrBlank()) return null
    var dock: List<String> = emptyList()
    val pages = ArrayList<List<String>>()
    val seen = HashSet<String>()
    for (line in raw.lineSequence()) {
        val trimmed = line.trim()
        val keys = trimmed.substringAfter(':', "").split(',')
            .map { it.trim() }
            .filter { it.contains('|') && seen.add(it) }
        when {
            trimmed.startsWith("dock:") -> dock = keys.take(IOS_DOCK_SIZE)
            trimmed.startsWith("page:") -> if (keys.isNotEmpty()) pages.add(keys.take(IOS_PAGE_SIZE))
        }
    }
    if (dock.isEmpty() && pages.isEmpty()) return null
    return IosHomeLayout(dock = dock, pages = pages)
}

/**
 * One-time migration from the old favorites list: the first four favorites
 * become the dock, the rest fill home pages in order. When there are no
 * favorites yet, the first visible apps seed dock + first page so a fresh
 * install still opens on a real home screen. Nothing is duplicated.
 */
fun migrateToIosHomeLayout(
    favoriteKeys: List<String>,
    visibleAppKeys: List<String>,
): IosHomeLayout {
    val source = favoriteKeys.distinct().ifEmpty { visibleAppKeys.distinct() }
    val dock = source.take(IOS_DOCK_SIZE)
    val rest = source.drop(IOS_DOCK_SIZE)
    val pages = rest.chunked(IOS_PAGE_SIZE).ifEmpty { listOf(emptyList()) }
    return IosHomeLayout(dock = dock, pages = pages)
}

/**
 * Resolves stored keys against the currently visible (non-vault) apps.
 * Vault/private/uninstalled keys are hidden, not removed from storage.
 */
fun resolveIosHomeLayout(
    layout: IosHomeLayout,
    visibleKeys: Set<String>,
): IosHomeLayout {
    val dock = layout.dock.filter { it in visibleKeys }.take(IOS_DOCK_SIZE)
    val dockSet = dock.toSet()
    val pages = layout.pages
        .map { page -> page.filter { it in visibleKeys && it !in dockSet } }
        .filter { it.isNotEmpty() }
    return IosHomeLayout(dock = dock, pages = pages.ifEmpty { listOf(emptyList()) })
}

/** App Library categories, in display order. */
enum class AppLibraryCategory(val id: String) {
    COMMUNICATION("communication"),
    PRODUCTIVITY("productivity"),
    ENTERTAINMENT("entertainment"),
    UTILITIES("utilities"),
    OTHER("other"),
}

// android.content.pm.ApplicationInfo category constants.
private const val CATEGORY_GAME = 0
private const val CATEGORY_AUDIO = 1
private const val CATEGORY_VIDEO = 2
private const val CATEGORY_IMAGE = 3
private const val CATEGORY_SOCIAL = 4
private const val CATEGORY_NEWS = 5
private const val CATEGORY_MAPS = 6
private const val CATEGORY_PRODUCTIVITY = 7
private const val CATEGORY_ACCESSIBILITY = 8

private val COMMUNICATION_HINTS = listOf(
    "whatsapp", "telegram", "messenger", "signal", "chat", "mail", "gmail",
    "outlook", "message", "sms", "phone", "dialer", "contacts", "zoom",
    "meet", "teams", "discord", "instagram", "facebook", "twitter", "threads",
)
private val PRODUCTIVITY_HINTS = listOf(
    "docs", "sheets", "slides", "drive", "office", "word", "excel", "notes",
    "keep", "calendar", "todo", "task", "notion", "bank", "wallet", "pay",
    "pos", "kasir", "shop", "store", "market", "finance", "authenticator",
)
private val ENTERTAINMENT_HINTS = listOf(
    "youtube", "music", "spotify", "video", "tv", "game", "play", "netflix",
    "tiktok", "photo", "gallery", "camera", "radio", "podcast", "stream",
)
private val UTILITIES_HINTS = listOf(
    "settings", "files", "file", "clock", "calculator", "weather", "maps",
    "browser", "chrome", "firefox", "vpn", "terminal", "monitor", "tools",
    "cleaner", "battery", "flashlight", "compass",
)

/** Category from the Android app category first, then package/label hints. */
fun appLibraryCategory(app: AppInfo): AppLibraryCategory {
    when (app.category) {
        CATEGORY_SOCIAL -> return AppLibraryCategory.COMMUNICATION
        CATEGORY_PRODUCTIVITY -> return AppLibraryCategory.PRODUCTIVITY
        CATEGORY_GAME, CATEGORY_AUDIO, CATEGORY_VIDEO, CATEGORY_IMAGE, CATEGORY_NEWS ->
            return AppLibraryCategory.ENTERTAINMENT
        CATEGORY_MAPS, CATEGORY_ACCESSIBILITY -> return AppLibraryCategory.UTILITIES
    }
    val haystack = (app.packageName + " " + app.systemLabel).lowercase()
    return when {
        COMMUNICATION_HINTS.any { it in haystack } -> AppLibraryCategory.COMMUNICATION
        PRODUCTIVITY_HINTS.any { it in haystack } -> AppLibraryCategory.PRODUCTIVITY
        ENTERTAINMENT_HINTS.any { it in haystack } -> AppLibraryCategory.ENTERTAINMENT
        UTILITIES_HINTS.any { it in haystack } -> AppLibraryCategory.UTILITIES
        else -> AppLibraryCategory.OTHER
    }
}

/** Groups visible apps into App Library categories, alphabetical inside each. */
fun groupAppLibrary(apps: List<AppInfo>): Map<AppLibraryCategory, List<AppInfo>> =
    apps.groupBy(::appLibraryCategory)
        .mapValues { (_, list) -> list.sorted() }
        .toSortedMap(compareBy { it.ordinal })
