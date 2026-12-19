package io.github.bonfiglioalessio.openlauncher.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.bonfiglioalessio.openlauncher.data.model.AccentColor
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_CARD_RADIUS_DP
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_HOME_ICON_DP
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_SCRIM_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.IconShape
import io.github.bonfiglioalessio.openlauncher.data.model.ListDensity
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs

/** User design choices (rc.8 redesign), provided once from HomePrefs. */
@Immutable
data class SiobiDesign(
    val accent: Color = Color(AccentColor.KUNYIT.argb),
    val scrimPercent: Int = DEFAULT_SCRIM_PERCENT,
    val cardRadiusDp: Int = DEFAULT_CARD_RADIUS_DP,
    val density: ListDensity = ListDensity.NORMAL,
    val iconShape: IconShape = IconShape.ORIGINAL,
    val iconShapeInDrawer: Boolean = false,
    val homeIconSizeDp: Int = DEFAULT_HOME_ICON_DP,
    val showBadges: Boolean = true,
)

fun HomePrefs.toSiobiDesign(): SiobiDesign = SiobiDesign(
    accent = Color(AccentColor.fromId(accentColor).argb),
    scrimPercent = scrimPercent,
    cardRadiusDp = cardRadiusDp,
    density = ListDensity.fromId(listDensity),
    iconShape = IconShape.fromId(iconShape),
    iconShapeInDrawer = iconShapeInDrawer,
    homeIconSizeDp = homeIconSizeDp,
    showBadges = showBadges,
)

val LocalSiobiDesign = staticCompositionLocalOf { SiobiDesign() }
