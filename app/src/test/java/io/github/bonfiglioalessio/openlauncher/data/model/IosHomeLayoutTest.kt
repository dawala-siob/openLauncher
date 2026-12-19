package io.github.bonfiglioalessio.openlauncher.data.model

import android.os.Process
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class IosHomeLayoutTest {

    private fun app(label: String, pkg: String, category: Int = -1) = AppInfo(
        appLabel = label,
        packageName = pkg,
        activityClassName = null,
        userHandle = Process.myUserHandle(),
        category = category,
    )

    @Test
    fun migrationPutsFirstFourFavoritesInDock() {
        val favs = (1..30).map { "com.example.app$it|0" }
        val layout = migrateToIosHomeLayout(favs, emptyList())
        assertEquals(favs.take(4), layout.dock)
        assertEquals(24, layout.pages[0].size)
        assertEquals(2, layout.pages[1].size)
        // No duplicates anywhere.
        val all = layout.dock + layout.pages.flatten()
        assertEquals(all.size, all.distinct().size)
    }

    @Test
    fun migrationSeedsFromVisibleAppsWithoutFavorites() {
        val visible = (1..10).map { "com.example.app$it|0" }
        val layout = migrateToIosHomeLayout(emptyList(), visible)
        assertEquals(visible.take(4), layout.dock)
        assertEquals(visible.drop(4), layout.pages[0])
    }

    @Test
    fun serializeParseRoundTrip() {
        val layout = IosHomeLayout(
            dock = listOf("a.b|0", "c.d|10"),
            pages = listOf(listOf("e.f|0"), listOf("g.h|0", "i.j|0")),
        )
        assertEquals(layout, parseIosHomeLayout(serializeIosHomeLayout(layout)))
        assertNull(parseIosHomeLayout(null))
        assertNull(parseIosHomeLayout("garbage"))
    }

    @Test
    fun resolveHidesVaultAndUnknownKeys() {
        val layout = IosHomeLayout(
            dock = listOf("a.b|0", "vault.app|0"),
            pages = listOf(listOf("vault.app|0", "c.d|0", "gone.app|0")),
        )
        // Visible set excludes the vault app, exactly like HomeViewModel.
        val resolved = resolveIosHomeLayout(layout, setOf("a.b|0", "c.d|0"))
        assertEquals(listOf("a.b|0"), resolved.dock)
        assertEquals(listOf(listOf("c.d|0")), resolved.pages)
    }

    @Test
    fun categoryFromAndroidCategoryFirst() {
        assertEquals(
            AppLibraryCategory.COMMUNICATION,
            appLibraryCategory(app("Whatever", "x.y", category = 4)),
        )
        assertEquals(
            AppLibraryCategory.ENTERTAINMENT,
            appLibraryCategory(app("Whatever", "x.y", category = 0)),
        )
        assertEquals(
            AppLibraryCategory.PRODUCTIVITY,
            appLibraryCategory(app("Whatever", "x.y", category = 7)),
        )
        assertEquals(
            AppLibraryCategory.UTILITIES,
            appLibraryCategory(app("Whatever", "x.y", category = 6)),
        )
    }

    @Test
    fun categoryHeuristicsWhenUndefined() {
        assertEquals(
            AppLibraryCategory.COMMUNICATION,
            appLibraryCategory(app("WhatsApp", "com.whatsapp")),
        )
        assertEquals(
            AppLibraryCategory.ENTERTAINMENT,
            appLibraryCategory(app("YouTube", "com.google.android.youtube")),
        )
        assertEquals(
            AppLibraryCategory.OTHER,
            appLibraryCategory(app("Zebra", "com.example.zebra")),
        )
    }

    @Test
    fun libraryGroupsInOrderAndAlphabetical() {
        val grouped = groupAppLibrary(
            listOf(
                app("YouTube", "com.google.android.youtube"),
                app("WhatsApp", "com.whatsapp"),
                app("Telegram", "org.telegram.messenger"),
            ),
        )
        assertEquals(
            listOf(AppLibraryCategory.COMMUNICATION, AppLibraryCategory.ENTERTAINMENT),
            grouped.keys.toList(),
        )
        assertEquals(
            listOf("Telegram", "WhatsApp"),
            grouped[AppLibraryCategory.COMMUNICATION]?.map { it.appLabel },
        )
        assertTrue(grouped.values.flatten().size == 3)
    }

    @Test
    fun iosIsDefaultLayoutMode() {
        assertEquals(HomeLayoutMode.IOS, HomeLayoutMode.fromId(null))
        assertEquals(HomeLayoutMode.LIST, HomeLayoutMode.fromId("list"))
        assertEquals(HomeLayoutMode.GRID, HomeLayoutMode.fromId("grid"))
    }
}
