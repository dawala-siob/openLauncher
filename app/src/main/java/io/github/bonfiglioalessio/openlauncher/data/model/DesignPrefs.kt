package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable

/** Accent choices; kunyit (turmeric) is the mrobis Studio default. */
enum class AccentColor(val id: String, val argb: Long) {
    KUNYIT("kunyit", 0xFFF2B705),
    BLUE("blue", 0xFF57C1FF),
    PURPLE("purple", 0xFF9B7BFF),
    GREEN("green", 0xFF59D499),
    PINK("pink", 0xFFFF7BAC),
    WHITE("white", 0xFFFFFFFF);

    companion object {
        fun fromId(id: String?): AccentColor = entries.firstOrNull { it.id == id } ?: KUNYIT
    }
}

enum class ListDensity(val id: String, val rowPaddingDp: Int) {
    COMPACT("compact", 5),
    NORMAL("normal", 10),
    SPACIOUS("spacious", 15);

    companion object {
        fun fromId(id: String?): ListDensity = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

/** Icon mask; cornerPercent -1 keeps the icon as the app/pack drew it. */
enum class IconShape(val id: String, val cornerPercent: Int) {
    ORIGINAL("original", -1),
    CIRCLE("circle", 50),
    SQUIRCLE("squircle", 32),
    ROUNDED_SQUARE("rounded_square", 22),
    TEARDROP("teardrop", 38);

    companion object {
        fun fromId(id: String?): IconShape = entries.firstOrNull { it.id == id } ?: ORIGINAL
    }
}

enum class HomeLayoutMode(val id: String) {
    IOS("ios"),
    LIST("list"),
    GRID("grid");

    companion object {
        /** Liquid Glass home is the default; list/grid stay as fallbacks in Settings. */
        fun fromId(id: String?): HomeLayoutMode = entries.firstOrNull { it.id == id } ?: IOS
    }
}

enum class WidgetSize(val id: String, val heightDp: Int) {
    SMALL("small", 72),
    MEDIUM("medium", 116),
    LARGE("large", 168);

    fun next(): WidgetSize = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromId(id: String?): WidgetSize = entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

enum class BuiltInWidgetKind(val id: String) {
    CLOCK("clock"),
    DATE("date"),
    BATTERY("battery"),
    SHORTCUTS("shortcuts");

    companion object {
        fun fromId(id: String?): BuiltInWidgetKind? = entries.firstOrNull { it.id == id }
    }
}

@Immutable
data class BuiltInWidget(val kind: BuiltInWidgetKind, val size: WidgetSize = WidgetSize.MEDIUM)

const val MAX_BUILTIN_WIDGETS = 6

fun parseBuiltInWidgets(raw: String?): List<BuiltInWidget> {
    if (raw.isNullOrBlank()) return emptyList()
    val seen = HashSet<BuiltInWidgetKind>()
    return raw.split('\n', ',').mapNotNull { token ->
        val parts = token.trim().split(':')
        val kind = BuiltInWidgetKind.fromId(parts.getOrNull(0)?.trim()) ?: return@mapNotNull null
        if (!seen.add(kind)) return@mapNotNull null
        BuiltInWidget(kind, WidgetSize.fromId(parts.getOrNull(1)?.trim()))
    }.take(MAX_BUILTIN_WIDGETS)
}

fun serializeBuiltInWidgets(widgets: List<BuiltInWidget>): String =
    widgets.distinctBy { it.kind }.take(MAX_BUILTIN_WIDGETS)
        .joinToString("\n") { "${it.kind.id}:${it.size.id}" }

/** Per-app-widget size map, stored as `appWidgetId:sizeId` lines. */
fun parseWidgetSizes(raw: String?): Map<Int, WidgetSize> {
    if (raw.isNullOrBlank()) return emptyMap()
    return raw.split('\n', ',').mapNotNull { token ->
        val parts = token.trim().split(':')
        val id = parts.getOrNull(0)?.trim()?.toIntOrNull() ?: return@mapNotNull null
        if (id <= 0) return@mapNotNull null
        id to WidgetSize.fromId(parts.getOrNull(1)?.trim())
    }.toMap()
}

fun serializeWidgetSizes(sizes: Map<Int, WidgetSize>): String =
    sizes.entries.filter { it.key > 0 }.sortedBy { it.key }
        .joinToString("\n") { "${it.key}:${it.value.id}" }

/** Moves the item at [from] to [to]; out-of-range moves return the list unchanged. */
fun <T> moveItem(list: List<T>, from: Int, to: Int): List<T> {
    if (from !in list.indices || to !in list.indices || from == to) return list
    return list.toMutableList().apply { add(to, removeAt(from)) }
}

const val MIN_SCRIM_PERCENT = 0
const val MAX_SCRIM_PERCENT = 80
const val DEFAULT_SCRIM_PERCENT = 30

fun clampScrimPercent(raw: Int): Int = raw.coerceIn(MIN_SCRIM_PERCENT, MAX_SCRIM_PERCENT)

/** Scrim alpha over the wallpaper behind lists; stronger at the bottom where text sits. */
fun scrimAlpha(percent: Int): Float = clampScrimPercent(percent) / 100f

const val MIN_CARD_RADIUS_DP = 0
const val MAX_CARD_RADIUS_DP = 32
const val DEFAULT_CARD_RADIUS_DP = 16

fun clampCardRadiusDp(raw: Int): Int = raw.coerceIn(MIN_CARD_RADIUS_DP, MAX_CARD_RADIUS_DP)

const val MIN_HOME_ICON_DP = 28
const val MAX_HOME_ICON_DP = 64
const val DEFAULT_HOME_ICON_DP = 40

fun clampHomeIconDp(raw: Int): Int = raw.coerceIn(MIN_HOME_ICON_DP, MAX_HOME_ICON_DP)

fun clampGridColumns(raw: Int): Int = raw.coerceIn(4, 6)

/** Chunks entries into grid rows of [columns], keeping order; last row may be short. */
fun <T> gridRows(items: List<T>, columns: Int): List<List<T>> =
    items.chunked(clampGridColumns(columns))
