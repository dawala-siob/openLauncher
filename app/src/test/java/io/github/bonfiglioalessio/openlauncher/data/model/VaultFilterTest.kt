package io.github.bonfiglioalessio.openlauncher.data.model

import android.os.Process
import io.github.bonfiglioalessio.openlauncher.data.notification.AppNotificationPreview
import io.github.bonfiglioalessio.openlauncher.data.notification.HubNotificationItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Stealth Vault V1: a vault app must not surface on any normal launcher surface. */
@RunWith(RobolectricTestRunner::class)
class VaultFilterTest {

    private fun app(
        label: String,
        pkg: String,
        serial: Long = 0L,
        isPrivate: Boolean = false,
        systemLabel: String = label,
    ) = AppInfo(
        appLabel = label,
        packageName = pkg,
        activityClassName = "$pkg.Main",
        userHandle = Process.myUserHandle(),
        userSerialNumber = serial,
        isWorkProfile = serial != 0L && !isPrivate,
        isPrivateSpace = isPrivate,
        systemLabel = systemLabel,
    )

    private val vaultApp = app("Secret Diary", "com.secret.diary")
    private val normalApp = app("Gmail", "com.gmail")
    private val vault = setOf(vaultApp.appKey)

    @Test
    fun `search never reveals a vault app - prefix, initials, fuzzy or exact name`() {
        val apps = listOf(vaultApp, normalApp)
        for (query in listOf("sec", "sd", "sdiary", "secret diary", "Secret Diary", "diary")) {
            assertTrue(
                "query '$query' leaked the vault app",
                searchAppsOutsideVault(apps, query, vault).none { it.appKey == vaultApp.appKey },
            )
        }
        // Non-vault apps still match normally (regression).
        assertEquals(listOf(normalApp), searchAppsOutsideVault(apps, "gmail", vault))
        assertEquals(listOf(normalApp), searchAppsOutsideVault(apps, "gm", vault))
    }

    @Test
    fun `renamed vault app is not found by its system name either`() {
        val renamed = vaultApp.copy(appLabel = "Notes", systemLabel = "Secret Diary")
        val apps = listOf(renamed, normalApp)
        assertTrue(searchAppsOutsideVault(apps, "secret diary", vault).isEmpty())
        assertTrue(searchAppsOutsideVault(apps, "notes", vault).isEmpty())
    }

    @Test
    fun `visible apps exclude vault but never Private Space`() {
        val privateApp = app("Bank", "com.bank", serial = 11L, isPrivate = true)
        val visible = visibleAppsOutsideVault(
            listOf(vaultApp, normalApp, privateApp),
            vault + privateApp.appKey,
        )
        assertEquals(listOf(normalApp, privateApp), visible)
    }

    @Test
    fun `home entries hide vault favorite, folder member count and preview, and shortcut`() {
        val folder = HomeFolder(id = 7L, name = "Stuff", position = 1)
        val entries = buildHomeEntries(
            favorites = listOf(
                FavoriteApp(0, vaultApp.packageName, null, vaultApp.appLabel, userHandleString = "0"),
                FavoriteApp(2, normalApp.packageName, null, normalApp.appLabel, userHandleString = "0"),
            ),
            folders = listOf(folder),
            folderApps = listOf(
                FolderApp(7L, 0, vaultApp.packageName, null, vaultApp.appLabel, "0"),
                FolderApp(7L, 1, normalApp.packageName, null, normalApp.appLabel, "0"),
            ),
            allApps = listOf(vaultApp, normalApp),
            shortcuts = listOf(
                HomeShortcut(3, vaultApp.packageName, "new-entry", "New entry", "0"),
            ),
            vaultKeys = vault,
        )

        val topApps = entries.filterIsInstance<HomeEntry.App>().map { it.appInfo }
        assertEquals(listOf(normalApp), topApps)
        assertTrue(entries.filterIsInstance<HomeEntry.Shortcut>().isEmpty())
        val folderEntry = entries.filterIsInstance<HomeEntry.Folder>().single()
        assertEquals(listOf(normalApp), folderEntry.apps)
        assertEquals(1, folderEntry.totalStoredCount)

        // Leaving the vault brings everything back without data loss.
        val restored = buildHomeEntries(
            favorites = listOf(
                FavoriteApp(0, vaultApp.packageName, null, vaultApp.appLabel, userHandleString = "0"),
            ),
            folders = listOf(folder),
            folderApps = listOf(
                FolderApp(7L, 0, vaultApp.packageName, null, vaultApp.appLabel, "0"),
            ),
            allApps = listOf(vaultApp, normalApp),
            shortcuts = listOf(HomeShortcut(3, vaultApp.packageName, "new-entry", "New entry", "0")),
            vaultKeys = emptySet(),
        )
        assertEquals(listOf(vaultApp), restored.filterIsInstance<HomeEntry.App>().map { it.appInfo })
        assertEquals(1, restored.filterIsInstance<HomeEntry.Shortcut>().size)
        assertEquals(
            listOf(vaultApp),
            restored.filterIsInstance<HomeEntry.Folder>().single().apps,
        )
    }

    @Test
    fun `notification badges and hub items drop vault apps`() {
        val previews = mapOf(
            vaultApp.appKey to AppNotificationPreview(vaultApp.appKey, "secret", 3),
            normalApp.appKey to AppNotificationPreview(normalApp.appKey, "mail", 1),
        )
        assertEquals(
            setOf(normalApp.appKey),
            filterVaultNotificationPreviews(previews, vault).keys,
        )

        val hub = listOf(
            HubNotificationItem("k1", vaultApp.packageName, 0L, "Secret Diary", "t", "x", 2L),
            HubNotificationItem("k2", normalApp.packageName, 0L, "Gmail", "t", "x", 1L),
        )
        assertEquals(listOf("k2"), filterVaultHubNotifications(hub, vault).map { it.key })
        // Inline notifications group from the filtered hub list, so they are clean too.
        assertEquals(
            setOf(normalApp.appKey),
            io.github.bonfiglioalessio.openlauncher.data.notification
                .groupNotificationsByApp(filterVaultHubNotifications(hub, vault)).keys,
        )
    }

    @Test
    fun `work profile vault app is hidden while personal twin stays`() {
        val workVault = app("Slack", "com.slack", serial = 10L)
        val personal = app("Slack", "com.slack", serial = 0L)
        val visible = visibleAppsOutsideVault(listOf(workVault, personal), setOf(workVault.appKey))
        assertEquals(listOf(personal), visible)
        assertTrue(isVaultAppKey("com.slack", 10L, setOf(workVault.appKey)))
        assertEquals(setOf("com.slack"), vaultPackages(setOf(workVault.appKey)))
    }
}
