package io.github.bonfiglioalessio.openlauncher.util

import io.github.bonfiglioalessio.openlauncher.data.model.QuickChip
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipAction
import io.github.bonfiglioalessio.openlauncher.data.model.SIOBI_QUICK_CHIPS
import org.junit.Assert.assertEquals
import org.junit.Test

class MrobisWallpaperTest {

    @Test
    fun `auto follow theme picks dark variant in dark theme`() {
        assertEquals(
            MrobisWallpaperVariant.DARK,
            resolveMrobisWallpaperVariant(
                autoFollowTheme = true,
                darkTheme = true,
                chosen = MrobisWallpaperVariant.LIGHT,
            ),
        )
    }

    @Test
    fun `auto follow theme picks light variant in light theme`() {
        assertEquals(
            MrobisWallpaperVariant.LIGHT,
            resolveMrobisWallpaperVariant(
                autoFollowTheme = true,
                darkTheme = false,
                chosen = MrobisWallpaperVariant.DARK,
            ),
        )
    }

    @Test
    fun `manual choice wins when auto follow is off`() {
        assertEquals(
            MrobisWallpaperVariant.LIGHT,
            resolveMrobisWallpaperVariant(
                autoFollowTheme = false,
                darkTheme = true,
                chosen = MrobisWallpaperVariant.LIGHT,
            ),
        )
        assertEquals(
            MrobisWallpaperVariant.DARK,
            resolveMrobisWallpaperVariant(
                autoFollowTheme = false,
                darkTheme = false,
                chosen = MrobisWallpaperVariant.DARK,
            ),
        )
    }

    @Test
    fun `siobi quick chips preset uses only built-in actions`() {
        assertEquals(
            listOf(
                QuickChipAction.SEARCH,
                QuickChipAction.TIMELINE,
                QuickChipAction.ADD_TODO,
                QuickChipAction.TORCH,
                QuickChipAction.HUB,
            ),
            SIOBI_QUICK_CHIPS.map { (it as QuickChip.Action).action },
        )
    }

    @Test
    fun `siobi theme and clock ids round trip`() {
        assertEquals(ThemeMode.SIOBI_BW, ThemeMode.fromId("siobi_bw"))
        assertEquals(ClockStyle.SIOBI, ClockStyle.fromId("siobi"))
    }
}
