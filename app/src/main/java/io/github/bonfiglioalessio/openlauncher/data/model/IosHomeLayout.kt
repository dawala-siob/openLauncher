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
    /**
     * True when this layout came from automatic seeding (migration, repair,
     * or Reset), not from the user arranging apps. Auto-seeded layouts may
     * be re-seeded when the curation improves; any future edit-mode change
     * must clear this flag so user arrangements are never overwritten.
     */
    val autoSeeded: Boolean = false,
)

const val IOS_GRID_COLUMNS = 4
const val IOS_GRID_ROWS = 6
const val IOS_PAGE_SIZE = IOS_GRID_COLUMNS * IOS_GRID_ROWS
const val IOS_DOCK_SIZE = 4

fun serializeIosHomeLayout(layout: IosHomeLayout): String = buildString {
    // Older builds ignore this line (no '|' key), so it is downgrade-safe.
    if (layout.autoSeeded) append("seed:auto\n")
    append("dock:").append(layout.dock.take(IOS_DOCK_SIZE).joinToString(","))
    layout.pages.forEach { page ->
        append('\n').append("page:").append(page.take(IOS_PAGE_SIZE).joinToString(","))
    }
}

fun parseIosHomeLayout(raw: String?): IosHomeLayout? {
    if (raw.isNullOrBlank()) return null
    var dock: List<String> = emptyList()
    var autoSeeded = false
    val pages = ArrayList<List<String>>()
    val seen = HashSet<String>()
    for (line in raw.lineSequence()) {
        val trimmed = line.trim()
        if (trimmed == "seed:auto") {
            autoSeeded = true
            continue
        }
        val keys = trimmed.substringAfter(':', "").split(',')
            .map { it.trim() }
            .filter { it.contains('|') && seen.add(it) }
        when {
            trimmed.startsWith("dock:") -> dock = keys.take(IOS_DOCK_SIZE)
            trimmed.startsWith("page:") -> if (keys.isNotEmpty()) pages.add(keys.take(IOS_PAGE_SIZE))
        }
    }
    if (dock.isEmpty() && pages.isEmpty()) return null
    return IosHomeLayout(dock = dock, pages = pages, autoSeeded = autoSeeded)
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
    var seededPage = false
    if (!hasVisiblePageApp && rest.isNotEmpty()) {
        // Seed a real first page; stored (vault) pages follow behind it.
        pages = listOf(rest.take(IOS_PAGE_SIZE)) + pages.filter { it.isNotEmpty() }
        seededPage = true
    }
    if (pages.isEmpty()) pages = listOf(emptyList())
    return IosHomeLayout(
        dock = dock,
        pages = pages,
        autoSeeded = layout.autoSeeded || seededPage,
    )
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
        IosHomeLayout(dock = dock, pages = pages, autoSeeded = true),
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
    return IosHomeLayout(
        dock = dock,
        pages = pages.ifEmpty { listOf(emptyList()) },
        autoSeeded = layout.autoSeeded,
    )
}

/**
 * Curated essential slots for automatic seeding, in home order (dock first:
 * phone, chat, browser, camera — then everyday essentials). Each slot lists
 * package/label fragments most-specific first; the first matching unused app
 * wins the slot. Nothing alphabetical ever fills the first page (rc.10 bug:
 * essentials mixed with an A–C alphabetical run). Apps outside these slots
 * stay in the App Library until the user places them.
 */
private val ESSENTIAL_SLOTS: List<List<String>> = listOf(
    listOf("dialer", "telepon", "phone"), // Telepon
    listOf("com.whatsapp", "whatsapp"), // WhatsApp
    listOf("chrome", "browser", "emmx", "firefox", "opera", "brave"), // Browser
    listOf("camera", "kamera"), // Kamera
    listOf("messaging", "messages", "pesan"), // Pesan
    listOf("photos", "gallery", "galeri", "foto"), // Foto
    listOf("maps", "peta"), // Maps
    listOf("deskclock", "clock", "jam"), // Jam
    listOf("calendar", "kalender"), // Kalender
    listOf("com.android.settings", "setelan", "pengaturan", "settings"), // Setelan
    listOf("documentsui", "filemanager", "files", "berkas"), // Files
    listOf("gmail", "mail", "email", "outlook"), // Email
    listOf("contacts", "kontak"), // Kontak
    listOf("youtube"), // YouTube
    listOf("vending", "play store"), // Play Store
    listOf("calculator", "kalkulator"), // Kalkulator
    listOf("weather", "cuaca"), // Cuaca
    listOf("keep", "notes", "catatan"), // Catatan
    listOf("drive"), // Drive
    // Second tier: everyday popular apps so the first page is full like iOS,
    // still curated by slot — never an alphabetical run.
    listOf("telegram", "signal"), // Chat kedua
    listOf("instagram"), // Instagram
    listOf("tiktok", "musically"), // TikTok
    listOf("spotify", "music", "musik"), // Musik
    listOf("tokopedia", "shopee", "lazada", "blibli"), // Belanja
    listOf("dana", "ovo", "gopay", "linkaja", "brimo", "bca"), // Dompet/bank
    listOf("gojek", "grab"), // Transportasi
    listOf("chatgpt", "gemini", "claude"), // AI
    listOf("capcut"), // Editor video
    listOf("canva"), // Desain
    listOf("obsidian", "notion"), // Catatan kedua
    listOf("facebook"), // Facebook
)

private fun AppInfo.matchesEssentialFragment(fragment: String): Boolean {
    val pkg = packageName.lowercase()
    val label = systemLabel.lowercase()
    return fragment in pkg || fragment == label || label.startsWith("$fragment ")
}

/** Essential apps in curated slot order; at most one app per slot. */
fun curatedEssentialApps(apps: List<AppInfo>): List<AppInfo> {
    val used = HashSet<String>()
    val result = ArrayList<AppInfo>()
    for (slot in ESSENTIAL_SLOTS) {
        val match = slot.firstNotNullOfOrNull { fragment ->
            apps.firstOrNull { it.appKey !in used && it.matchesEssentialFragment(fragment) }
        }
        if (match != null) {
            used.add(match.appKey)
            result.add(match)
        }
    }
    return result
}

/**
 * Fresh curated layout (Reset / first seed): dock = phone/chat/browser/
 * camera slots, first page = the remaining essentials. [keepDock] preserves
 * an existing dock (rc.10 pattern repair) and excludes it from the page.
 */
fun curatedIosHomeLayout(
    apps: List<AppInfo>,
    keepDock: List<String> = emptyList(),
): IosHomeLayout {
    val essentials = curatedEssentialApps(apps).map { it.appKey }
    val dock = keepDock.distinct().take(IOS_DOCK_SIZE)
        .ifEmpty { essentials.take(IOS_DOCK_SIZE) }
    val page = essentials.filter { it !in dock }
    return IosHomeLayout(
        dock = dock,
        pages = listOf(page.take(IOS_PAGE_SIZE)),
        autoSeeded = true,
    )
}

private fun AppInfo.isEssentialSlotApp(): Boolean =
    ESSENTIAL_SLOTS.any { slot -> slot.any { matchesEssentialFragment(it) } }

/**
 * Conservative detector for the rc.10 auto-seed pattern on layouts stored
 * before the autoSeeded flag existed: a full first page whose head is mostly
 * essentials and whose tail is a long alphabetical run of non-essentials
 * (seed sort was essentials-first, then A–Z). A hand-arranged page matching
 * all of these at once is implausible; anything weaker is left untouched and
 * the user can use Settings → Reset layout home instead.
 */
fun looksLikeRc10AutoSeed(
    layout: IosHomeLayout,
    appsByKey: Map<String, AppInfo>,
): Boolean {
    if (layout.autoSeeded) return false
    val page = layout.pages.firstOrNull().orEmpty()
    if (page.size < 20) return false
    // Tolerate a few stored keys that no longer resolve (uninstalled,
    // paused profile): Bos's rc.10 page resolved to 23 of 24 apps.
    val apps = page.mapNotNull(appsByKey::get)
    if (apps.size < 20) return false
    val head = apps.take(12)
    val tail = apps.takeLast(12)
    val headEssentials = head.count { it.isEssentialSlotApp() }
    val tailLabels = tail.map { it.appLabel.lowercase() }
    val tailAlphabetical = tailLabels == tailLabels.sorted()
    val tailNonEssentials = tail.count { !it.isEssentialSlotApp() }
    return headEssentials >= 8 && tailAlphabetical && tailNonEssentials >= 8
}

/** App Library categories, in display order. */
enum class AppLibraryCategory(val id: String) {
    SOCIAL("social"),
    COMMUNICATION("communication"),
    PRODUCTIVITY("productivity"),
    FINANCE("finance"),
    SHOPPING("shopping"),
    ENTERTAINMENT("entertainment"),
    GAMES("games"),
    PHOTO_VIDEO("photo_video"),
    MUSIC("music"),
    TRAVEL("travel"),
    NEWS("news"),
    HEALTH("health"),
    EDUCATION("education"),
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
    "finance", "keuangan", "asuransi", "bpjs", "alipay", "支付宝", "pegadaian",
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
    "pinterest", "reddit", "linkedin", "mastodon", "bluesky",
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
    "deezer", "tidal", "suno", "bitchord", "applemusic",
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
    "notion", "obsidian", "evernote", "trello", "slack", "chatgpt", "openai",
    "gemini", "claude", "copilot", "perplexity", "scanner", "camscanner",
)
private val ENTERTAINMENT_HINTS = listOf(
    "youtube", "netflix", "disney", "vidio", "viu", "bittv", "rcti",
    "stream", "film", "movie", "bilibili", "twitch", "primevideo",
)
// Strong utility signals checked before everything else: browsers declare
// the Android SOCIAL category and authenticators/VPNs declare PRODUCTIVITY,
// which is how rc.10 put Chrome/Edge in Sosial and 40+ apps in Produktivitas.
private val STRONG_UTILITIES_HINTS = listOf(
    "browser", "chrome", "firefox", "emmx", "opera", "brave", "duckduckgo",
    "vivaldi", "sbrowser", "authenticator", "onedotonedotone", "cloudflare",
    "vpn", "bitwarden", "keepass", "password", "com.android.settings",
    "vending", "play store",
)
private val UTILITIES_HINTS = listOf(
    "settings", "pengaturan", "setelan", "files", "file", "clock", "jam",
    "calculator", "kalkulator", "weather", "cuaca", "edge", "terminal",
    "monitor", "tools", "cleaner", "battery", "flashlight", "compass",
    "launcher", "termux", "sim", "telkomsel", "indosat", "smartfren", "by.u",
    "apkpure", "pawxy",
)

private val AI_HINTS = listOf(
    "chatgpt", "openai", "gemini", "claude", "copilot", "perplexity",
)
private val CATEGORY_HINTS: List<Pair<AppLibraryCategory, List<String>>> = listOf(
    AppLibraryCategory.UTILITIES to STRONG_UTILITIES_HINTS,
    AppLibraryCategory.FINANCE to FINANCE_HINTS,
    AppLibraryCategory.SHOPPING to SHOPPING_HINTS,
    AppLibraryCategory.TRAVEL to TRAVEL_HINTS,
    AppLibraryCategory.SOCIAL to SOCIAL_HINTS,
    AppLibraryCategory.PRODUCTIVITY to AI_HINTS,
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

private val HINT_TOKEN_SPLIT = Regex("[^\\p{Alnum}.]+")

/**
 * Short hints ("bri", "pos", "jam") must match a whole token or token prefix,
 * never a random substring ("excel" must not match a telecom hint, etc.).
 */
private fun hintMatches(hint: String, haystack: String, tokens: List<String>): Boolean =
    if (hint.length > 3 || '.' in hint) {
        hint in haystack
    } else {
        tokens.any { it == hint || it.startsWith(hint) }
    }

/**
 * Package/label heuristics FIRST, Android category only as a fallback
 * (rc.10: Chrome/Edge declared SOCIAL, X declared NEWS, and dozens of apps
 * declared PRODUCTIVITY, burying the real panels). An app with no signal at
 * all is Lainnya — never Produktivitas by default.
 */
fun appLibraryCategory(app: AppInfo): AppLibraryCategory {
    // X's package still says twitter, but guard the bare label too.
    if (app.systemLabel.trim() == "X") return AppLibraryCategory.SOCIAL
    val haystack = (app.packageName + " " + app.systemLabel).lowercase()
    val tokens = haystack.split(HINT_TOKEN_SPLIT).filter { it.isNotEmpty() }
        .flatMap { it.split('.') }
    for ((category, hints) in CATEGORY_HINTS) {
        if (hints.any { hintMatches(it, haystack, tokens) }) return category
    }
    return when (app.category) {
        CATEGORY_SOCIAL -> AppLibraryCategory.SOCIAL
        CATEGORY_GAME -> AppLibraryCategory.GAMES
        CATEGORY_AUDIO -> AppLibraryCategory.MUSIC
        CATEGORY_VIDEO, CATEGORY_IMAGE -> AppLibraryCategory.PHOTO_VIDEO
        CATEGORY_NEWS -> AppLibraryCategory.NEWS
        CATEGORY_MAPS -> AppLibraryCategory.TRAVEL
        CATEGORY_ACCESSIBILITY -> AppLibraryCategory.UTILITIES
        // CATEGORY_PRODUCTIVITY deliberately unmapped: too many apps declare
        // it lazily; real productivity apps match the hints above.
        else -> AppLibraryCategory.OTHER
    }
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

private val PACKAGE_SEGMENT_NOISE = setOf(
    "com", "org", "net", "io", "id", "co", "android", "app", "apps",
    "mobile", "google", "www",
)

/**
 * Short differentiator for duplicate labels (two "Authenticator" apps):
 * the first meaningful package segment, e.g. Microsoft vs Google. The UI
 * appends it only when the label is actually duplicated on that surface.
 */
fun duplicateLabelDifferentiator(app: AppInfo): String {
    val segment = app.packageName.lowercase().split('.')
        .firstOrNull { it.length > 1 && it !in PACKAGE_SEGMENT_NOISE }
        ?: return ""
    // google was filtered as noise above only when a later segment exists;
    // com.google.android.apps.authenticator2 should still read "Google".
    val chosen = if (segment.startsWith("authenticator") &&
        "google" in app.packageName.lowercase()
    ) {
        "google"
    } else {
        segment
    }
    return chosen.replaceFirstChar { it.uppercaseChar() }
}
