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
    fun categoryHeuristicsBeatAndroidCategory() {
        // rc.10: browsers declare SOCIAL, X declares NEWS, authenticators
        // declare PRODUCTIVITY. Heuristics must win over the declaration.
        assertEquals(
            AppLibraryCategory.UTILITIES,
            appLibraryCategory(app("Chrome", "com.android.chrome", category = 4)),
        )
        assertEquals(
            AppLibraryCategory.UTILITIES,
            appLibraryCategory(app("Edge", "com.microsoft.emmx", category = 4)),
        )
        assertEquals(
            AppLibraryCategory.SOCIAL,
            appLibraryCategory(app("X", "com.twitter.android", category = 5)),
        )
        assertEquals(
            AppLibraryCategory.UTILITIES,
            appLibraryCategory(
                app("Authenticator", "com.google.android.apps.authenticator2", category = 7),
            ),
        )
        assertEquals(
            AppLibraryCategory.UTILITIES,
            appLibraryCategory(app("1.1.1.1", "com.cloudflare.onedotonedotone", category = 7)),
        )
    }

    @Test
    fun unknownAppIsOtherNotProductivity() {
        assertEquals(
            AppLibraryCategory.OTHER,
            appLibraryCategory(app("Zebra", "com.example.zebra", category = 7)),
        )
        assertEquals(
            AppLibraryCategory.OTHER,
            appLibraryCategory(app("Zebra", "com.example.zebra")),
        )
        // Android category still works as a fallback where it is trustworthy.
        assertEquals(
            AppLibraryCategory.GAMES,
            appLibraryCategory(app("Whatever", "x.y", category = 0)),
        )
        assertEquals(
            AppLibraryCategory.SOCIAL,
            appLibraryCategory(app("Whatever", "x.y", category = 4)),
        )
        assertEquals(
            AppLibraryCategory.TRAVEL,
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
        // Fixed display order regardless of input order (rc.10 was random).
        val ordered = groupAppLibrary(
            listOf(
                app("Zebra", "com.example.zebra"),
                app("Chrome", "com.android.chrome"),
                app("Maps", "com.google.android.apps.maps"),
                app("Spotify", "com.spotify.music"),
                app("Foto", "com.google.android.apps.photos"),
                app("YouTube", "com.google.android.youtube"),
                app("Alfagift", "com.alfamart.alfagift"),
                app("DANA", "id.dana"),
                app("Notion", "notion.id"),
                app("WhatsApp", "com.whatsapp"),
                app("Instagram", "com.instagram.android"),
            ),
        )
        assertEquals(
            listOf(
                AppLibraryCategory.SOCIAL,
                AppLibraryCategory.COMMUNICATION,
                AppLibraryCategory.PRODUCTIVITY,
                AppLibraryCategory.FINANCE,
                AppLibraryCategory.SHOPPING,
                AppLibraryCategory.ENTERTAINMENT,
                AppLibraryCategory.PHOTO_VIDEO,
                AppLibraryCategory.MUSIC,
                AppLibraryCategory.TRAVEL,
                AppLibraryCategory.UTILITIES,
                AppLibraryCategory.OTHER,
            ),
            ordered.keys.toList(),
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

    @Test
    fun migrationWithThreeFavoritesSeedsHomePage() {
        // rc.9 bug on Bos's phone: 3 favorites -> dock only, empty page.
        val favs = listOf("com.whatsapp|0", "com.zhiliaoapp.musically|0", "com.instagram.barcelona|0")
        val visible = favs + (1..30).map { "com.example.app$it|0" }
        val layout = migrateToIosHomeLayout(favs, visible)
        assertEquals(4, layout.dock.size)
        assertEquals(favs, layout.dock.take(3))
        assertTrue(layout.pages[0].isNotEmpty())
        val all = layout.dock + layout.pages.flatten()
        assertEquals(all.size, all.distinct().size)
    }

    @Test
    fun repairStoredRc9LayoutKeepsChoicesAndSeeds() {
        val stored = IosHomeLayout(
            dock = listOf("com.whatsapp|0", "com.tiktok|0", "com.threads|0"),
            pages = listOf(emptyList()),
        )
        val visible = stored.dock + (1..30).map { "com.example.app$it|0" }
        val repaired = repairIosHomeLayout(stored, visible, visible.toSet())
        assertEquals(stored.dock, repaired.dock.take(3))
        assertEquals(4, repaired.dock.size)
        assertTrue(repaired.pages[0].isNotEmpty())
        // Repair is idempotent once Home is populated.
        assertEquals(repaired, repairIosHomeLayout(repaired, visible, visible.toSet()))
    }

    @Test
    fun repairKeepsVaultKeysStored() {
        val stored = IosHomeLayout(dock = listOf("vault.bank|0"), pages = listOf(listOf("vault.app|0")))
        val visible = (1..10).map { "com.example.app$it|0" }
        val repaired = repairIosHomeLayout(stored, visible, visible.toSet())
        assertTrue("vault.bank|0" in repaired.dock)
        assertTrue(repaired.pages.flatten().contains("vault.app|0"))
        assertTrue(repaired.pages[0].any { it in visible })
    }

    @Test
    fun financeShoppingTravelNotProductivity() {
        assertEquals(AppLibraryCategory.FINANCE, appLibraryCategory(app("BRImo", "id.co.bri.brimo")))
        assertEquals(AppLibraryCategory.FINANCE, appLibraryCategory(app("DANA", "id.dana")))
        assertEquals(AppLibraryCategory.SHOPPING, appLibraryCategory(app("Tokopedia", "com.tokopedia.tkpd")))
        assertEquals(AppLibraryCategory.SHOPPING, appLibraryCategory(app("Alfagift", "com.alfamart.alfagift")))
        assertEquals(AppLibraryCategory.TRAVEL, appLibraryCategory(app("Gojek", "com.gojek.app")))
        assertEquals(AppLibraryCategory.TRAVEL, appLibraryCategory(app("Maps", "com.google.android.apps.maps")))
        assertEquals(AppLibraryCategory.SOCIAL, appLibraryCategory(app("Instagram", "com.instagram.android")))
        assertEquals(AppLibraryCategory.PHOTO_VIDEO, appLibraryCategory(app("CapCut", "com.lemon.lvoverseas")))
        assertEquals(AppLibraryCategory.MUSIC, appLibraryCategory(app("Spotify", "com.spotify.music")))
        assertEquals(AppLibraryCategory.PRODUCTIVITY, appLibraryCategory(app("Notion", "notion.id")))
        // ChatGPT is an AI assistant, not a chat app; Play Store is a utility.
        assertEquals(
            AppLibraryCategory.PRODUCTIVITY,
            appLibraryCategory(app("ChatGPT", "com.openai.chatgpt", category = 4)),
        )
        assertEquals(
            AppLibraryCategory.UTILITIES,
            appLibraryCategory(app("Play Store", "com.android.vending", category = 7)),
        )
    }

    @Test
    fun libraryDedupesSameAppAndFlagsDuplicateLabels() {
        val a = app("Siobi Launcher", "io.github.bonfiglioalessio.openlauncher")
        val same = app("Siobi Launcher", "io.github.bonfiglioalessio.openlauncher")
        val work = a.copy(userSerialNumber = 10L, isWorkProfile = true)
        val grouped = groupAppLibrary(listOf(a, same, work))
        assertEquals(2, grouped.values.flatten().size)
        assertEquals(setOf("siobi launcher"), duplicateAppLabels(listOf(a, work)))
    }

    @Test
    fun curatedSeedIsEssentialsOnlyInSlotOrder() {
        val apps = listOf(
            app("Alfagift", "com.alfamart.alfagift"),
            app("Setelan", "com.android.settings"),
            app("Kamera", "com.motorola.camera3"),
            app("Chrome", "com.android.chrome"),
            app("WhatsApp", "com.whatsapp"),
            app("Telepon", "com.google.android.dialer"),
            app("Foto", "com.google.android.apps.photos"),
            app("Maps", "com.google.android.apps.maps"),
            app("Jam", "com.google.android.deskclock"),
            app("Kalender", "com.google.android.calendar"),
            app("Files", "com.google.android.documentsui"),
            app("APKPure", "com.apkpure.aegon"),
            app("BitChord", "com.example.bitchord"),
        )
        val layout = curatedIosHomeLayout(apps)
        // Dock: phone, chat, browser, camera.
        assertEquals(
            listOf(
                "com.google.android.dialer|0",
                "com.whatsapp|0",
                "com.android.chrome|0",
                "com.motorola.camera3|0",
            ),
            layout.dock,
        )
        // Page: remaining essentials in slot order, no alphabetical fill.
        assertEquals(
            listOf(
                "com.google.android.apps.photos|0",
                "com.google.android.apps.maps|0",
                "com.google.android.deskclock|0",
                "com.google.android.calendar|0",
                "com.android.settings|0",
                "com.google.android.documentsui|0",
            ),
            layout.pages[0],
        )
        assertTrue(layout.autoSeeded)
        val all = layout.dock + layout.pages.flatten()
        assertTrue("com.alfamart.alfagift|0" !in all)
        assertTrue("com.apkpure.aegon|0" !in all)
    }

    @Test
    fun rc10AutoSeedPatternDetectedButManualLayoutKept() {
        val essentials = listOf(
            app("Chrome", "com.android.chrome"),
            app("Files", "com.google.android.documentsui"),
            app("Foto", "com.google.android.apps.photos"),
            app("Jam", "com.google.android.deskclock"),
            app("Kalender", "com.google.android.calendar"),
            app("Kamera", "com.motorola.camera3"),
            app("Maps", "com.google.android.apps.maps"),
            app("Pawxy", "com.example.pawxy"),
            app("Setelan", "com.android.settings"),
            app("Telepon", "com.google.android.dialer"),
        )
        val alphabetical = listOf(
            "AI Life", "Alfagift", "APKPure", "Authenticator", "BitChord",
            "BitTV", "BOA", "by.U", "CamScanner", "Canva", "CapCut", "ChatGPT",
            "DANA", "Discord",
        ).mapIndexed { i, label -> app(label, "com.example.a$i") }
        val page = (essentials + alphabetical).take(24)
        val byKey = page.associateBy { it.appKey }
        val rc10 = IosHomeLayout(
            dock = listOf("com.whatsapp|0"),
            pages = listOf(page.map { it.appKey }),
        )
        assertTrue(looksLikeRc10AutoSeed(rc10, byKey))
        // Flagged layouts and short/manual pages are never touched.
        assertTrue(!looksLikeRc10AutoSeed(rc10.copy(autoSeeded = true), byKey))
        val manual = rc10.copy(pages = listOf(page.take(12).map { it.appKey }))
        assertTrue(!looksLikeRc10AutoSeed(manual, byKey))
        val shuffled = rc10.copy(pages = listOf(page.map { it.appKey }.reversed()))
        assertTrue(!looksLikeRc10AutoSeed(shuffled, byKey))
    }

    @Test
    fun autoSeededFlagRoundTrips() {
        val layout = IosHomeLayout(
            dock = listOf("a.b|0"),
            pages = listOf(listOf("c.d|0")),
            autoSeeded = true,
        )
        assertEquals(layout, parseIosHomeLayout(serializeIosHomeLayout(layout)))
    }

    @Test
    fun duplicateLabelsGetPackageDifferentiator() {
        val microsoft = app("Authenticator", "com.microsoft.authenticator")
        val google = app("Authenticator", "com.google.android.apps.authenticator2")
        assertEquals(
            setOf("authenticator"),
            duplicateAppLabels(listOf(microsoft, google)),
        )
        assertEquals("Microsoft", duplicateLabelDifferentiator(microsoft))
        assertEquals("Google", duplicateLabelDifferentiator(google))
    }
}
