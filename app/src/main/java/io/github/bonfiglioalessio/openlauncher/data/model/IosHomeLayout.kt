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
 * Repairs a stored/migrated layout so Home is never empty after an update
 * (rc.9 bug: three favorites all landed in the dock and the page stayed
 * empty). Valid stored choices are kept untouched — including vault keys,
 * which stay stored and reappear later; only missing pieces are seeded:
 * the dock is topped up to four and, when no page resolves to a visible
 * app, a first page is seeded from [seedKeys] (priority order: favorites,
 * essentials, then alphabetical — see HomeViewModel).
 */
fun repairIosHomeLayout(
    layout: IosHomeLayout,
    seedKeys: List<String>,
    visibleKeys: Set<String>,
): IosHomeLayout {
    if (visibleKeys.isEmpty()) return layout
    val stored = (layout.dock + layout.pages.flatten()).toSet()
    val candidates = seedKeys.distinct().filter { it in visibleKeys && it !in stored }
    var dock = layout.dock.distinct().take(IOS_DOCK_SIZE)
    var rest = candidates
    val visibleDock = dock.count { it in visibleKeys }
    if (visibleDock < IOS_DOCK_SIZE) {
        val fill = rest.take(IOS_DOCK_SIZE - visibleDock)
        dock = dock + fill
        rest = rest.drop(fill.size)
    }
    val dockSet = dock.toSet()
    var pages = layout.pages.map { page -> page.distinct().filter { it !in dockSet } }
    val hasVisiblePageApp = pages.any { page -> page.any { it in visibleKeys } }
    if (!hasVisiblePageApp && rest.isNotEmpty()) {
        // Seed a real first page; stored (vault) pages follow behind it.
        pages = listOf(rest.take(IOS_PAGE_SIZE)) + pages.filter { it.isNotEmpty() }
    }
    if (pages.isEmpty()) pages = listOf(emptyList())
    return IosHomeLayout(dock = dock, pages = pages)
}

/**
 * One-time migration from the old favorites list: the first four favorites
 * become the dock, the rest fill home pages in order. When favorites are
 * too few to fill dock + a page (the rc.9 empty-home bug), visible apps
 * seed the remainder so Home never opens empty. Nothing is duplicated.
 */
fun migrateToIosHomeLayout(
    favoriteKeys: List<String>,
    visibleAppKeys: List<String>,
    seedKeys: List<String> = visibleAppKeys,
): IosHomeLayout {
    val favorites = favoriteKeys.distinct()
    val source = favorites.ifEmpty { seedKeys.distinct().filter { it in visibleAppKeys } }
    val dock = source.take(IOS_DOCK_SIZE)
    val rest = source.drop(IOS_DOCK_SIZE)
    val pages = rest.chunked(IOS_PAGE_SIZE).ifEmpty { listOf(emptyList()) }
    val seed = (favorites + seedKeys).distinct()
    return repairIosHomeLayout(
        IosHomeLayout(dock = dock, pages = pages),
        seedKeys = seed,
        visibleKeys = visibleAppKeys.toSet(),
    )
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
    SOCIAL("social"),
    FINANCE("finance"),
    SHOPPING("shopping"),
    TRAVEL("travel"),
    PHOTO_VIDEO("photo_video"),
    MUSIC("music"),
    GAMES("games"),
    NEWS("news"),
    HEALTH("health"),
    EDUCATION("education"),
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

// Brand/package hints, checked most-specific first. Finance/shopping/travel
// used to fall into Productivity (rc.9: "Produktivitas +42"); they now have
// their own panels, and Productivity only holds real productivity apps.
private val FINANCE_HINTS = listOf(
    "bank", "brimo", "bca", "mandiri", "livin", "bni", "bri", "danamon",
    "jenius", "jago", "seabank", "blu", "dana", "ovo", "gopay", "linkaja",
    "shopeepay", "wallet", "pay", "kasir", "pos", "kredivo", "akulaku",
    "invest", "bibit", "ajaib", "stockbit", "crypto", "binance", "bitcoin",
    "finance", "keuangan", "asuransi", "bpjs",
)
private val SHOPPING_HINTS = listOf(
    "tokopedia", "shopee", "lazada", "blibli", "bukalapak", "alfagift",
    "indomaret", "alfamart", "klik", "amazon", "ebay", "shop", "store",
    "marketplace", "belanja", "toko",
)
private val TRAVEL_HINTS = listOf(
    "maps", "traveloka", "tiket", "booking", "airbnb", "grab", "gojek",
    "ojek", "uber", "flight", "hotel", "kereta", "kai", "travel", "trip",
    "waze", "navigation", "navigasi",
)
private val SOCIAL_HINTS = listOf(
    "instagram", "facebook", "threads", "twitter", "tiktok", "snapchat",
    "pinterest", "reddit", "linkedin",
)
private val COMMUNICATION_HINTS = listOf(
    "whatsapp", "telegram", "messenger", "signal", "chat", "mail", "gmail",
    "outlook", "message", "sms", "phone", "dialer", "contacts", "zoom",
    "meet", "teams", "discord", "telepon", "kontak",
)
private val PHOTO_VIDEO_HINTS = listOf(
    "camera", "kamera", "photos", "foto", "gallery", "galeri", "capcut",
    "canva", "picsart", "lightroom", "videoeditor", "editor",
)
private val MUSIC_HINTS = listOf(
    "spotify", "music", "musik", "joox", "soundcloud", "podcast", "radio",
    "deezer", "tidal",
)
private val GAMES_HINTS = listOf(
    "game", "mlbb", "mobilelegends", "pubg", "freefire", "genshin",
    "roblox", "minecraft", "steam", "epicgames",
)
private val NEWS_HINTS = listOf(
    "news", "berita", "kompas", "detik", "cnn", "tribun", "liputan",
)
private val HEALTH_HINTS = listOf(
    "health", "sehat", "fitness", "halodoc", "alodokter", "peduli",
    "workout", "strava", "gym",
)
private val EDUCATION_HINTS = listOf(
    "learn", "belajar", "duolingo", "school", "sekolah", "kampus",
    "classroom", "ruangguru", "zenius", "course", "kursus",
)
private val PRODUCTIVITY_HINTS = listOf(
    "docs", "sheets", "slides", "drive", "office", "word", "excel",
    "notes", "catatan", "keep", "calendar", "kalender", "todo", "task",
    "notion", "obsidian", "evernote", "trello", "slack", "authenticator",
)
private val ENTERTAINMENT_HINTS = listOf(
    "youtube", "video", "tv", "netflix", "disney", "vidio", "viu",
    "stream", "film", "movie", "bilibili", "twitch",
)
private val UTILITIES_HINTS = listOf(
    "settings", "pengaturan", "files", "file", "clock", "jam",
    "calculator", "kalkulator", "weather", "cuaca", "browser", "chrome",
    "firefox", "edge", "vpn", "terminal", "monitor", "tools", "cleaner",
    "battery", "flashlight", "compass", "launcher", "termux", "sim",
)

private val CATEGORY_HINTS: List<Pair<AppLibraryCategory, List<String>>> = listOf(
    AppLibraryCategory.FINANCE to FINANCE_HINTS,
    AppLibraryCategory.SHOPPING to SHOPPING_HINTS,
    AppLibraryCategory.TRAVEL to TRAVEL_HINTS,
    AppLibraryCategory.SOCIAL to SOCIAL_HINTS,
    AppLibraryCategory.COMMUNICATION to COMMUNICATION_HINTS,
    AppLibraryCategory.PHOTO_VIDEO to PHOTO_VIDEO_HINTS,
    AppLibraryCategory.MUSIC to MUSIC_HINTS,
    AppLibraryCategory.GAMES to GAMES_HINTS,
    AppLibraryCategory.NEWS to NEWS_HINTS,
    AppLibraryCategory.HEALTH to HEALTH_HINTS,
    AppLibraryCategory.EDUCATION to EDUCATION_HINTS,
    AppLibraryCategory.PRODUCTIVITY to PRODUCTIVITY_HINTS,
    AppLibraryCategory.ENTERTAINMENT to ENTERTAINMENT_HINTS,
    AppLibraryCategory.UTILITIES to UTILITIES_HINTS,
)

/** Category from the Android app category first, then package/label hints. */
fun appLibraryCategory(app: AppInfo): AppLibraryCategory {
    when (app.category) {
        CATEGORY_SOCIAL -> return AppLibraryCategory.SOCIAL
        CATEGORY_PRODUCTIVITY -> return AppLibraryCategory.PRODUCTIVITY
        CATEGORY_GAME -> return AppLibraryCategory.GAMES
        CATEGORY_AUDIO -> return AppLibraryCategory.MUSIC
        CATEGORY_VIDEO, CATEGORY_IMAGE -> return AppLibraryCategory.PHOTO_VIDEO
        CATEGORY_NEWS -> return AppLibraryCategory.NEWS
        CATEGORY_MAPS -> return AppLibraryCategory.TRAVEL
        CATEGORY_ACCESSIBILITY -> return AppLibraryCategory.UTILITIES
    }
    val haystack = (app.packageName + " " + app.systemLabel).lowercase()
    for ((category, hints) in CATEGORY_HINTS) {
        if (hints.any { it in haystack }) return category
    }
    return AppLibraryCategory.OTHER
}

/**
 * Groups visible apps into App Library categories, alphabetical inside each.
 * The same app (package + profile) never appears twice; a clone or work
 * profile copy is a different key and stays, with a distinguishing label
 * in the UI (see duplicateAppLabels).
 */
fun groupAppLibrary(apps: List<AppInfo>): Map<AppLibraryCategory, List<AppInfo>> =
    apps.distinctBy { it.appKey }
        .groupBy(::appLibraryCategory)
        .mapValues { (_, list) ->
            list.sortedWith(
                compareBy<AppInfo> { it.appLabel.lowercase() }
                    .thenBy { it.packageName }
                    .thenBy { it.userSerialNumber },
            )
        }
        .toSortedMap(compareBy { it.ordinal })

/** Normalized labels shared by more than one app on a surface (clones/profiles). */
fun duplicateAppLabels(apps: List<AppInfo>): Set<String> =
    apps.groupingBy { it.appLabel.trim().lowercase() }
        .eachCount()
        .filterValues { it > 1 }
        .keys
