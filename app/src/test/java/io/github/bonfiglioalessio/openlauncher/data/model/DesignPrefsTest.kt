package io.github.bonfiglioalessio.openlauncher.data.model

import io.github.bonfiglioalessio.openlauncher.util.AppIconOverride
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignPrefsTest {
    @Test
    fun accentDefaultsToKunyit() {
        assertEquals(AccentColor.KUNYIT, AccentColor.fromId(null))
        assertEquals(AccentColor.KUNYIT, AccentColor.fromId("bogus"))
        assertEquals(AccentColor.BLUE, AccentColor.fromId("blue"))
    }

    @Test
    fun scrimClampsAndScales() {
        assertEquals(0, clampScrimPercent(-5))
        assertEquals(MAX_SCRIM_PERCENT, clampScrimPercent(500))
        assertEquals(0.3f, scrimAlpha(30), 0.001f)
        assertEquals(0.8f, scrimAlpha(500), 0.001f)
    }

    @Test
    fun iconShapeAndSizesClamp() {
        assertEquals(IconShape.ORIGINAL, IconShape.fromId("nope"))
        assertEquals(50, IconShape.CIRCLE.cornerPercent)
        assertEquals(MIN_HOME_ICON_DP, clampHomeIconDp(1))
        assertEquals(MAX_HOME_ICON_DP, clampHomeIconDp(999))
        assertEquals(0, clampCardRadiusDp(-1))
        assertEquals(MAX_CARD_RADIUS_DP, clampCardRadiusDp(999))
    }

    @Test
    fun densityPaddingOrders() {
        assertTrue(ListDensity.COMPACT.rowPaddingDp < ListDensity.NORMAL.rowPaddingDp)
        assertTrue(ListDensity.NORMAL.rowPaddingDp < ListDensity.SPACIOUS.rowPaddingDp)
    }

    @Test
    fun gridRowsChunkAndClampColumns() {
        val items = (1..13).toList()
        assertEquals(listOf(5, 5, 3), gridRows(items, 5).map { it.size })
        assertEquals(listOf(6, 6, 1), gridRows(items, 99).map { it.size })
        assertEquals(listOf(4, 4, 4, 1), gridRows(items, 1).map { it.size })
        assertEquals(items, gridRows(items, 5).flatten())
    }

    @Test
    fun builtInWidgetsRoundTripAndDedupe() {
        val widgets = listOf(
            BuiltInWidget(BuiltInWidgetKind.CLOCK, WidgetSize.LARGE),
            BuiltInWidget(BuiltInWidgetKind.BATTERY, WidgetSize.SMALL),
        )
        assertEquals(widgets, parseBuiltInWidgets(serializeBuiltInWidgets(widgets)))
        assertEquals(
            listOf(BuiltInWidget(BuiltInWidgetKind.CLOCK, WidgetSize.SMALL)),
            parseBuiltInWidgets("clock:small\nclock:large\nbogus:small"),
        )
        assertTrue(parseBuiltInWidgets(null).isEmpty())
        assertTrue(parseBuiltInWidgets("").isEmpty())
    }

    @Test
    fun widgetSizesRoundTrip() {
        val sizes = mapOf(7 to WidgetSize.SMALL, 3 to WidgetSize.LARGE)
        assertEquals(sizes, parseWidgetSizes(serializeWidgetSizes(sizes)))
        assertTrue(parseWidgetSizes("0:small\nx:large").isEmpty())
        assertEquals(WidgetSize.MEDIUM, WidgetSize.SMALL.next())
        assertEquals(WidgetSize.SMALL, WidgetSize.LARGE.next())
    }

    @Test
    fun moveItemReordersSafely() {
        assertEquals(listOf("b", "c", "a"), moveItem(listOf("a", "b", "c"), 0, 2))
        assertEquals(listOf("a", "b", "c"), moveItem(listOf("a", "b", "c"), 0, 9))
        assertEquals(listOf("a", "b", "c"), moveItem(listOf("a", "b", "c"), -1, 1))
    }

    @Test
    fun initialIconOverrideRoundTrip() {
        val choice = AppIconOverride.Initial(0xFFF2B705)
        assertEquals(choice, AppIconOverride.parse(choice.id))
        assertNull(AppIconOverride.parse("initial:zzzz"))
        assertNull(AppIconOverride.parse("initial:1ffffffff"))
    }
}
