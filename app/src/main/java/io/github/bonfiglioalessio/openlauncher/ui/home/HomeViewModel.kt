package io.github.bonfiglioalessio.openlauncher.ui.home

import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.IntentSender
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.bonfiglioalessio.openlauncher.data.calendar.CalendarEvent
import io.github.bonfiglioalessio.openlauncher.data.calendar.CalendarRepository
import io.github.bonfiglioalessio.openlauncher.data.db.FavoriteDao
import io.github.bonfiglioalessio.openlauncher.data.db.FolderDao
import io.github.bonfiglioalessio.openlauncher.data.db.SearchHistoryDao
import io.github.bonfiglioalessio.openlauncher.data.db.TodoTaskDao
import io.github.bonfiglioalessio.openlauncher.data.media.MediaPlaybackMonitor
import io.github.bonfiglioalessio.openlauncher.data.media.MediaPlaybackState
import io.github.bonfiglioalessio.openlauncher.data.model.AppIndex
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.LiveShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChip
import io.github.bonfiglioalessio.openlauncher.data.model.RailEntry
import io.github.bonfiglioalessio.openlauncher.data.contacts.ContactsRepository
import io.github.bonfiglioalessio.openlauncher.data.model.SearchContact
import io.github.bonfiglioalessio.openlauncher.data.model.SearchShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.matchSearchContacts
import io.github.bonfiglioalessio.openlauncher.data.model.matchSearchShortcuts
import io.github.bonfiglioalessio.openlauncher.data.model.StoredHomeWidget
import io.github.bonfiglioalessio.openlauncher.data.model.TodoTask
import io.github.bonfiglioalessio.openlauncher.data.model.buildAppIndex
import io.github.bonfiglioalessio.openlauncher.data.model.buildHomeEntries
import io.github.bonfiglioalessio.openlauncher.data.model.reconcileStoredWidgets
import io.github.bonfiglioalessio.openlauncher.data.model.filterVaultHubNotifications
import io.github.bonfiglioalessio.openlauncher.data.model.filterVaultNotificationPreviews
import io.github.bonfiglioalessio.openlauncher.data.model.isInVault
import io.github.bonfiglioalessio.openlauncher.data.model.isVaultAppKey
import io.github.bonfiglioalessio.openlauncher.data.model.searchAppsOutsideVault
import io.github.bonfiglioalessio.openlauncher.data.model.vaultPackages
import io.github.bonfiglioalessio.openlauncher.data.model.visibleAppsOutsideVault
import io.github.bonfiglioalessio.openlauncher.data.model.AppLibraryCategory
import io.github.bonfiglioalessio.openlauncher.data.model.IosHomeLayout
import io.github.bonfiglioalessio.openlauncher.data.model.curatedEssentialApps
import io.github.bonfiglioalessio.openlauncher.data.model.curatedIosHomeLayout
import io.github.bonfiglioalessio.openlauncher.data.model.groupAppLibrary
import io.github.bonfiglioalessio.openlauncher.data.model.looksLikeRc10AutoSeed
import io.github.bonfiglioalessio.openlauncher.data.model.migrateToIosHomeLayout
import io.github.bonfiglioalessio.openlauncher.data.model.repairIosHomeLayout
import io.github.bonfiglioalessio.openlauncher.data.model.resolveIosHomeLayout
import io.github.bonfiglioalessio.openlauncher.data.notification.AppNotificationPreview
import io.github.bonfiglioalessio.openlauncher.data.notification.HubNotificationItem
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationPreviewStore
import io.github.bonfiglioalessio.openlauncher.data.notification.groupNotificationsByApp
import io.github.bonfiglioalessio.openlauncher.data.repository.AppRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.HomeFolderRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.data.repository.HomeShortcutRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.PinShortcutResult
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.data.model.applyCustomAppIcons
import io.github.bonfiglioalessio.openlauncher.data.model.applyCustomAppLabels
import io.github.bonfiglioalessio.openlauncher.util.AppIconOverride
import io.github.bonfiglioalessio.openlauncher.data.model.sanitizeCustomAppLabel
import io.github.bonfiglioalessio.openlauncher.data.widget.HomeWidgetHostManager
import io.github.bonfiglioalessio.openlauncher.data.widget.WidgetProviderItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

sealed interface HomeUiMode {
    data object Home : HomeUiMode
    data class AlphabetScrubbing(val entry: RailEntry) : HomeUiMode
    data class AlphabetBrowse(
        val targetSection: Char? = null,
        val scrollToWorkSection: Boolean = false,
        val scrollToPrivateSection: Boolean = false,
        val scrollToLauncherFooter: Boolean = false,
    ) : HomeUiMode
    data object RecentInstalls : HomeUiMode
    data object Search : HomeUiMode
    data object Timeline : HomeUiMode
    data object NotificationHub : HomeUiMode
}

@Immutable
sealed interface ResolvedQuickChip {
    val chip: QuickChip

    @Immutable
    data class Action(override val chip: QuickChip.Action) : ResolvedQuickChip

    @Immutable
    data class App(override val chip: QuickChip.App, val app: AppInfo) : ResolvedQuickChip
}

@Immutable
data class SearchSuggestion(
    val app: AppInfo,
    val isLastResult: Boolean,
)

@Immutable
data class ResolvedHomeWidget(
    val stored: StoredHomeWidget,
    val info: AppWidgetProviderInfo,
    val isReconfigurable: Boolean,
)

/** Resolved Liquid Glass home: dock + pages of apps, plus the App Library grouping. */
@Immutable
data class IosHomeState(
    val dock: List<AppInfo> = emptyList(),
    val pages: List<List<AppInfo>> = listOf(emptyList()),
    val library: Map<AppLibraryCategory, List<AppInfo>> = emptyMap(),
    val migratedLayout: IosHomeLayout? = null,
    val resetRequested: Boolean = false,
)

@HiltViewModel
class HomeViewModel internal constructor(
    private val appRepository: AppRepository,
    private val favoriteDao: FavoriteDao,
    private val searchHistoryDao: SearchHistoryDao,
    private val todoTaskDao: TodoTaskDao,
    private val calendarRepository: CalendarRepository,
    private val prefsRepository: PrefsRepository,
    private val mediaPlaybackMonitor: MediaPlaybackMonitor,
    private val ioDispatcher: CoroutineDispatcher,
    defaultDispatcher: CoroutineDispatcher,
    val widgetHostManager: HomeWidgetHostManager? = null,
    private val folderRepository: HomeFolderRepository? = null,
    private val folderDao: FolderDao? = null,
    private val shortcutRepository: HomeShortcutRepository? = null,
    private val contactsRepository: ContactsRepository? = null,
) : ViewModel() {

    @Inject
    constructor(
        appRepository: AppRepository,
        favoriteDao: FavoriteDao,
        searchHistoryDao: SearchHistoryDao,
        todoTaskDao: TodoTaskDao,
        calendarRepository: CalendarRepository,
        prefsRepository: PrefsRepository,
        mediaPlaybackMonitor: MediaPlaybackMonitor,
        widgetHostManager: HomeWidgetHostManager,
        folderRepository: HomeFolderRepository,
        folderDao: FolderDao,
        shortcutRepository: HomeShortcutRepository,
        contactsRepository: ContactsRepository,
    ) : this(
        appRepository = appRepository,
        favoriteDao = favoriteDao,
        searchHistoryDao = searchHistoryDao,
        todoTaskDao = todoTaskDao,
        calendarRepository = calendarRepository,
        prefsRepository = prefsRepository,
        mediaPlaybackMonitor = mediaPlaybackMonitor,
        ioDispatcher = Dispatchers.IO,
        defaultDispatcher = Dispatchers.Default,
        widgetHostManager = widgetHostManager,
        folderRepository = folderRepository,
        folderDao = folderDao,
        shortcutRepository = shortcutRepository,
        contactsRepository = contactsRepository,
    )

    private val _uiMode = MutableStateFlow<HomeUiMode>(HomeUiMode.Home)
    val uiMode: StateFlow<HomeUiMode> = _uiMode.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    /**
     * Vault app keys (persisted as the legacy `hidden_app_keys`, so previously hidden apps
     * migrated into the vault). Vault apps are invisible on every normal surface, including
     * exact-name search; only Settings > Privacy lists them. Private Space apps are never
     * included.
     */
    val hiddenAppKeys: StateFlow<Set<String>> = prefsRepository.hiddenAppKeys
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    /** Names the user gave apps (`appKey -> label`). */
    val customAppLabels: StateFlow<Map<String, String>> = prefsRepository.customAppLabels
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Icons the user picked (`appKey -> AppIconOverride.id`). */
    val customAppIcons: StateFlow<Map<String, String>> = prefsRepository.customAppIcons
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /**
     * Installed apps under the names and icons the user picked. Everything shown on Home (A–Z,
     * favorites, folders, search, quick chips) reads this instead of [AppRepository.appList].
     */
    private val labeledApps: StateFlow<List<AppInfo>> = combine(
        appRepository.appList,
        customAppLabels,
        customAppIcons,
    ) { apps, labels, icons -> applyCustomAppIcons(applyCustomAppLabels(apps, labels), icons) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Synchronous view of [labeledApps], always in step with the repository. */
    private fun currentApps(): List<AppInfo> = applyCustomAppIcons(
        applyCustomAppLabels(appRepository.appList.value, customAppLabels.value),
        customAppIcons.value,
    )

    /** Apps that may be shown outside the vault manager; every picker reads this. */
    private val visibleApps: StateFlow<List<AppInfo>> = combine(
        labeledApps,
        hiddenAppKeys,
    ) { apps, vault -> visibleAppsOutsideVault(apps, vault) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val appIndex: StateFlow<AppIndex> = combine(
        labeledApps,
        appRepository.privateSpaceState,
        hiddenAppKeys,
    ) { apps, privateSpace, hidden -> buildAppIndex(apps, privateSpace, hidden) }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppIndex())

    val favorites: StateFlow<List<FavoriteApp>> = favoriteDao.getAllFavorites()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val resolvedFavorites: StateFlow<List<AppInfo>> = combine(
        favorites,
        visibleApps,
    ) { favs, apps ->
        if (favs.isEmpty() || apps.isEmpty()) return@combine emptyList()
        val appsByKey = apps.associateBy { it.appKey }
        favs.mapNotNull { fav ->
            val favKey = normalizedFavoriteKey(fav)
            appsByKey[favKey]
                ?: if (fav.userHandleString.isBlank() || fav.userHandleString == "0") {
                    apps.firstOrNull { it.packageName == fav.packageName && it.userSerialNumber == 0L }
                } else {
                    null
                }
        }.filterNot { it.isProfilePaused || it.isPrivateSpace }
            .distinctBy { it.appKey }
    }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favoriteKeys: StateFlow<Set<String>> = favorites
        .map { list -> list.map { normalizedFavoriteKey(it) }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val folders: StateFlow<List<HomeFolder>> = (folderDao?.observeAllFolders() ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val allFolderApps: StateFlow<List<FolderApp>> = (folderDao?.observeAllFolderApps() ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val folderAppsByFolderId: StateFlow<Map<Long, List<FolderApp>>> = allFolderApps
        .map { rows -> rows.sortedBy { it.position }.groupBy { it.folderId } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val folderIdsByAppKey: StateFlow<Map<String, Set<Long>>> = allFolderApps
        .map { rows ->
            val map = HashMap<String, MutableSet<Long>>()
            for (row in rows) {
                map.getOrPut(row.appKey) { HashSet() }.add(row.folderId)
            }
            map
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** App shortcuts placed on Home, in stored order. */
    val homeShortcuts: StateFlow<List<HomeShortcut>> = (shortcutRepository?.shortcuts ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val homeShortcutKeys: StateFlow<Set<String>> = homeShortcuts
        .map { rows -> rows.mapTo(HashSet()) { it.shortcutKey } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    /** Live label/state of the Home shortcuts; null until read, or when the system cannot be asked. */
    private val liveShortcuts: StateFlow<Map<String, LiveShortcut>?> = combine(
        homeShortcuts,
        shortcutRepository?.changes ?: flowOf(0),
    ) { rows, _ -> shortcutRepository?.liveShortcuts(rows) }
        .flowOn(ioDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val homeEntries: StateFlow<List<HomeEntry>> = combine(
        favorites,
        folders,
        allFolderApps,
        labeledApps,
        combine(homeShortcuts, liveShortcuts, hiddenAppKeys) { rows, live, vault -> Triple(rows, live, vault) },
    ) { favs, folderList, fApps, apps, (shortcutRows, live, vault) ->
        if (apps.isEmpty() && folderList.isEmpty()) emptyList()
        else buildHomeEntries(favs, folderList, fApps, apps, shortcutRows, live, vaultKeys = vault)
    }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val homePrefs: StateFlow<HomePrefs> = prefsRepository.homePrefs
        .stateIn(viewModelScope, SharingStarted.Eagerly, HomePrefs())

    private val _widgetRefreshTick = MutableStateFlow(0)

    val resolvedHomeWidgets: StateFlow<List<ResolvedHomeWidget>> = combine(
        homePrefs.map { it.homeWidgets }.distinctUntilChanged(),
        appRepository.appList,
        _widgetRefreshTick,
        hiddenAppKeys,
    ) { widgets, _, _, vault ->
        val host = widgetHostManager ?: return@combine emptyList()
        if (widgets.isEmpty()) return@combine emptyList()
        val paused = appRepository.pausedProfileSerials()
        val priv = appRepository.privateProfileSerials()
        widgets.mapNotNull { stored ->
            if (stored.userSerialNumber in paused || stored.userSerialNumber in priv) {
                return@mapNotNull null
            }
            // A vault app's widget stays stored but never renders on Home.
            if (isVaultAppKey(stored.packageName, stored.userSerialNumber, vault)) {
                return@mapNotNull null
            }
            val info = host.getAppWidgetInfo(stored.appWidgetId) ?: return@mapNotNull null
            ResolvedHomeWidget(
                stored = stored,
                info = info,
                isReconfigurable = host.isReconfigurable(info),
            )
        }
    }
        .flowOn(ioDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Visible apps only: vault apps never reach pickers, editors or the Hub label map. */
    val allApps: StateFlow<List<AppInfo>> = visibleApps

    /**
     * Liquid Glass home state. Vault, Private Space and paused-profile apps never
     * resolve onto pages/dock/library; their stored keys stay for later. When no
     * layout is stored yet, one is migrated from favorites and persisted once
     * the app list is known (never from an empty pre-load state).
     */
    val iosHome: StateFlow<IosHomeState> = combine(
        homePrefs,
        favorites,
        visibleApps,
    ) { prefs, favs, apps ->
        val usable = apps.filterNot { it.isPrivateSpace || it.isProfilePaused }
        val byKey = usable.associateBy { it.appKey }
        val stored = prefs.iosHomeLayout
        // Seed priority: favorites first, then curated essentials only.
        // Never alphabetical fill (rc.10 first page was essentials + A-C run).
        val favoriteKeys = favs.map { normalizedFavoriteKey(it) }
        val seedKeys = (favoriteKeys + curatedEssentialApps(usable).map { it.appKey })
            .distinct()
        val migrated = when {
            usable.isEmpty() -> null
            prefs.iosHomeResetRequested -> curatedIosHomeLayout(usable)
            stored == null -> migrateToIosHomeLayout(
                favoriteKeys = favoriteKeys,
                visibleAppKeys = byKey.keys.toList(),
                seedKeys = seedKeys,
            )
            // rc.10 auto-seed stored before the autoSeeded flag existed:
            // keep the user's dock, re-seed the page with curated essentials.
            looksLikeRc10AutoSeed(stored, byKey) ->
                curatedIosHomeLayout(usable, keepDock = stored.dock)
            stored.autoSeeded -> {
                // Refresh an auto-seeded page when curation improves, but
                // only if it still holds no user-placed apps: an auto page
                // contains essentials (and dock favorites) exclusively.
                val curated = curatedIosHomeLayout(usable, keepDock = stored.dock)
                val storedPageKeys = stored.pages.flatten().toSet()
                val curatedPageKeys = curated.pages.flatten().toSet()
                if (stored.pages.size <= 1 &&
                    storedPageKeys.all { it in curatedPageKeys }
                ) {
                    curated.takeIf { it != stored }
                } else {
                    repairIosHomeLayout(stored, seedKeys, byKey.keys)
                        .takeIf { it != stored }
                }
            }
            else -> repairIosHomeLayout(stored, seedKeys, byKey.keys)
                .takeIf { it != stored }
        }
        val layout = resolveIosHomeLayout(migrated ?: stored ?: IosHomeLayout(), byKey.keys)
        IosHomeState(
            dock = layout.dock.mapNotNull(byKey::get),
            pages = layout.pages.map { page -> page.mapNotNull(byKey::get) },
            library = groupAppLibrary(usable),
            migratedLayout = migrated,
            resetRequested = prefs.iosHomeResetRequested && usable.isNotEmpty(),
        )
    }.flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, IosHomeState())

    private var lastPersistedIosLayout: IosHomeLayout? = null

    init {
        viewModelScope.launch {
            iosHome.collect { state ->
                val migrated = state.migratedLayout
                if (migrated != null && migrated != lastPersistedIosLayout) {
                    lastPersistedIosLayout = migrated
                    prefsRepository.setIosHomeLayout(migrated)
                    if (state.resetRequested) {
                        prefsRepository.clearIosHomeResetRequest()
                    }
                }
            }
        }
    }

    /** Media widget state; a vault app's playback (package-only signal) never shows. */
    val mediaState: StateFlow<MediaPlaybackState?> = combine(
        mediaPlaybackMonitor.playbackState,
        hiddenAppKeys,
    ) { state, vault ->
        if (state != null && state.packageName in vaultPackages(vault)) null else state
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Badges/previews with vault apps removed, so no count leaks. */
    val notificationPreviews: StateFlow<Map<String, AppNotificationPreview>> = combine(
        NotificationPreviewStore.previews,
        hiddenAppKeys,
    ) { previews, vault -> filterVaultNotificationPreviews(previews, vault) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val todoTasks: StateFlow<List<TodoTask>> = todoTaskDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val calendarEvents: StateFlow<List<CalendarEvent>> = calendarRepository.events

    val hasCalendarPermission: StateFlow<Boolean> = calendarRepository.hasPermission

    val hubNotifications: StateFlow<List<HubNotificationItem>> = combine(
        NotificationPreviewStore.hubItems,
        homePrefs,
        hiddenAppKeys,
    ) { items, prefs, vault ->
        val visible = filterVaultHubNotifications(items, vault)
        if (prefs.mutedHubPackages.isEmpty()) visible
        else visible.filterNot { it.packageName in prefs.mutedHubPackages }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Readable notifications per `appKey`, newest first, for the inline lists under app rows. Muted apps are left out. */
    val inlineNotifications: StateFlow<Map<String, List<HubNotificationItem>>> = hubNotifications
        .map(::groupNotificationsByApp)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val resolvedQuickChips: StateFlow<List<ResolvedQuickChip>> = combine(
        homePrefs,
        visibleApps,
    ) { prefs, apps ->
        val appsByKey = if (apps.isEmpty()) emptyMap() else apps.associateBy { it.appKey }
        prefs.quickChips.mapNotNull { chip ->
            when (chip) {
                is QuickChip.Action -> ResolvedQuickChip.Action(chip)
                is QuickChip.App -> {
                    val app = appsByKey[chip.appKey] ?: return@mapNotNull null
                    if (app.isPrivateSpace || app.isProfilePaused) null
                    else ResolvedQuickChip.App(chip = chip, app = app)
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val searchSuggestions: StateFlow<List<SearchSuggestion>> = combine(
        searchHistoryDao.observeAll(),
        labeledApps,
        hiddenAppKeys,
    ) { history, apps, hidden ->
        if (history.isEmpty() || apps.isEmpty()) return@combine emptyList()
        val appsByKey = apps.associateBy { it.appKey }
        val resolved = history.mapNotNull { entry ->
            val key = "${entry.packageName}|${entry.userHandleString.ifBlank { "0" }}"
            val app = appsByKey[key] ?: return@mapNotNull null
            if (app.isPrivateSpace || app.appKey in hidden) return@mapNotNull null
            entry to app
        }
        if (resolved.isEmpty()) return@combine emptyList()

        val lastEntry = resolved.maxBy { it.first.lastSearchedAt }
        val result = ArrayList<SearchSuggestion>(6)
        result.add(SearchSuggestion(app = lastEntry.second, isLastResult = true))

        resolved
            .asSequence()
            .filter { it.second.appKey != lastEntry.second.appKey }
            .sortedWith(
                compareByDescending<Pair<io.github.bonfiglioalessio.openlauncher.data.model.SearchHistoryEntry, AppInfo>> {
                    it.first.searchCount
                }.thenByDescending { it.first.lastSearchedAt }
            )
            .take(5)
            .forEach { (_, app) ->
                result.add(SearchSuggestion(app = app, isLastResult = false))
            }
        result
    }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredApps: StateFlow<List<AppInfo>> = combine(
        _searchQuery,
        labeledApps,
        hiddenAppKeys,
    ) { query, apps, vault -> searchAppsOutsideVault(apps, query, vault) }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Shortcuts Search can match. Read only while Search is open (one query per profile), and again
     * when an app changes its shortcuts; vault apps' shortcuts are left out.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val searchableShortcuts: StateFlow<List<SearchShortcut>> = _uiMode
        .map { it is HomeUiMode.Search }
        .distinctUntilChanged()
        .flatMapLatest { searchOpen ->
            val repo = shortcutRepository
            if (!searchOpen || repo == null) {
                flowOf(emptyList())
            } else {
                combine(repo.changes, labeledApps, hiddenAppKeys) { _, apps, hidden ->
                    repo.searchableShortcuts(apps.filter { it.appKey !in hidden })
                }
            }
        }
        .flowOn(ioDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** App shortcuts matching the query, shown under the app results. */
    val filteredShortcuts: StateFlow<List<SearchShortcut>> = combine(
        _searchQuery,
        searchableShortcuts,
    ) { query, shortcuts -> matchSearchShortcuts(query, shortcuts) }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Contacts Search can match: read once each time Search opens with Settings → Search contacts
     * on, dropped when it closes. Never stored.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val searchableContacts: StateFlow<List<SearchContact>> = combine(
        _uiMode.map { it is HomeUiMode.Search }.distinctUntilChanged(),
        prefsRepository.homePrefs.map { it.searchContacts }.distinctUntilChanged(),
    ) { searchOpen, enabled -> searchOpen && enabled }
        .distinctUntilChanged()
        .flatMapLatest { active ->
            val repo = contactsRepository
            if (!active || repo == null) flowOf(emptyList()) else flow { emit(repo.searchableContacts()) }
        }
        .flowOn(ioDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Contacts matching the query, shown under the app results. */
    val filteredContacts: StateFlow<List<SearchContact>> = combine(
        _searchQuery,
        searchableContacts,
    ) { query, contacts -> matchSearchContacts(query, contacts) }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Opens a contact found in Search; false when no app can show it. */
    fun openSearchContact(contact: SearchContact): Boolean =
        contactsRepository?.open(contact) ?: false

    init {
        viewModelScope.launch(ioDispatcher) {
            appRepository.refreshApps()
        }
        appRepository.registerCallback()
    }

    override fun onCleared() {
        appRepository.unregisterCallback()
        mediaPlaybackMonitor.stop()
    }

    fun startMediaMonitor() = mediaPlaybackMonitor.start()

    fun stopMediaMonitor() = mediaPlaybackMonitor.stop()

    fun toggleMediaPlayPause() = mediaPlaybackMonitor.togglePlayPause()

    fun skipMediaNext() = mediaPlaybackMonitor.skipToNext()

    fun skipMediaPrevious() = mediaPlaybackMonitor.skipToPrevious()

    fun openMediaApp(context: Context) = mediaPlaybackMonitor.openMediaApp(context)

    fun startScrubbing(entry: RailEntry) {
        _uiMode.value = HomeUiMode.AlphabetScrubbing(entry)
    }

    fun updateScrubbing(entry: RailEntry) {
        if (_uiMode.value != HomeUiMode.AlphabetScrubbing(entry)) {
            _uiMode.value = HomeUiMode.AlphabetScrubbing(entry)
        }
    }

    fun endScrubbing() {
        val current = _uiMode.value as? HomeUiMode.AlphabetScrubbing ?: return
        _uiMode.value = when (val entry = current.entry) {
            RailEntry.Favorites -> HomeUiMode.Home
            is RailEntry.Letter -> HomeUiMode.AlphabetBrowse(targetSection = entry.char)
            RailEntry.Work -> HomeUiMode.AlphabetBrowse(scrollToWorkSection = true)
            RailEntry.Private -> HomeUiMode.AlphabetBrowse(scrollToPrivateSection = true)
            RailEntry.Launcher -> HomeUiMode.AlphabetBrowse(scrollToLauncherFooter = true)
        }
    }

    fun jumpToRailEntry(entry: RailEntry) {
        _uiMode.value = when (entry) {
            RailEntry.Favorites -> HomeUiMode.Home
            is RailEntry.Letter -> HomeUiMode.AlphabetBrowse(targetSection = entry.char)
            RailEntry.Work -> HomeUiMode.AlphabetBrowse(scrollToWorkSection = true)
            RailEntry.Private -> HomeUiMode.AlphabetBrowse(scrollToPrivateSection = true)
            RailEntry.Launcher -> HomeUiMode.AlphabetBrowse(scrollToLauncherFooter = true)
        }
    }

    fun setPrivateSpaceLocked(locked: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            appRepository.setPrivateSpaceLocked(locked)
        }
    }

    fun privateSpaceSettingsIntent(): IntentSender? = appRepository.privateSpaceSettingsIntent()

    fun openRecentInstalls() {
        _uiMode.value = HomeUiMode.RecentInstalls
    }

    fun openAlphabetList() {
        _uiMode.value = HomeUiMode.AlphabetBrowse(
            targetSection = null,
            scrollToLauncherFooter = false,
        )
    }

    fun closeRecentInstalls() {
        _uiMode.value = HomeUiMode.AlphabetBrowse(scrollToLauncherFooter = true)
    }

    fun openSearch() {
        _searchQuery.value = ""
        _uiMode.value = HomeUiMode.Search
    }

    fun openTimeline() {
        _uiMode.value = HomeUiMode.Timeline
    }

    fun openNotificationHub() {
        _uiMode.value = HomeUiMode.NotificationHub
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun closeSearch() {
        _searchQuery.value = ""
        _uiMode.value = HomeUiMode.Home
    }

    fun returnHome() {
        _searchQuery.value = ""
        _uiMode.value = HomeUiMode.Home
    }

    fun toggleFavorite(app: AppInfo) {
        // Private Space apps are never persisted to disk; vault apps stay untouched.
        if (app.isPrivateSpace || app.isInVault(hiddenAppKeys.value)) return
        val repo = folderRepository
        if (repo != null) {
            viewModelScope.launch(ioDispatcher) {
                repo.toggleTopLevelFavorite(app)
            }
            return
        }
        viewModelScope.launch(ioDispatcher) {
            val current = favoriteDao.getAllFavoritesOnce()
            val targetKey = app.appKey
            val exists = current.any { normalizedFavoriteKey(it) == targetKey }
            val updated = if (exists) {
                current
                    .filterNot { normalizedFavoriteKey(it) == targetKey }
                    .mapIndexed { index, fav -> fav.copy(position = index) }
            } else {
                val newEntry = FavoriteApp(
                    position = current.size,
                    packageName = app.packageName,
                    activityClassName = app.activityClassName,
                    displayName = app.appLabel,
                    userHandleString = app.userSerialNumber.toString(),
                )
                current + newEntry
            }
            favoriteDao.replaceAll(updated)
        }
    }

    /** Adds [shortcut] of [app] to Home, or removes it when it is already there. */
    fun toggleShortcutOnHome(app: AppInfo, shortcut: ShortcutInfo) {
        // Private Space shortcuts are never persisted to disk; vault apps stay untouched.
        if (app.isPrivateSpace || app.isInVault(hiddenAppKeys.value)) return
        val repo = shortcutRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.toggleOnHome(app, shortcut)
        }
    }

    fun removeHomeShortcut(shortcut: HomeShortcut) {
        val repo = shortcutRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.remove(shortcut)
        }
    }

    /** Starts a Home shortcut; false when the system refused (e.g. not the default launcher). */
    fun launchHomeShortcut(entry: HomeEntry.Shortcut): Boolean {
        val repo = shortcutRepository ?: return false
        if (!entry.isEnabled) return false
        val launched = repo.launch(entry.shortcut, entry.app.userHandle)
        if (launched) returnHome()
        return launched
    }

    /** Starts a shortcut found in Search; false when the system refused (e.g. not the default launcher). */
    fun launchSearchShortcut(shortcut: SearchShortcut): Boolean {
        val repo = shortcutRepository ?: return false
        val launched = repo.launch(shortcut)
        if (launched) returnHome()
        return launched
    }

    suspend fun acceptPinRequest(request: LauncherApps.PinItemRequest): PinShortcutResult =
        shortcutRepository?.acceptPinRequest(request) ?: PinShortcutResult.FAILED

    fun createFolder(name: String, initialApps: List<AppInfo>, fallbackName: String) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.createFolder(name, initialApps, fallbackName)
        }
    }

    fun moveAppToFolder(app: AppInfo, folderId: Long) {
        if (app.isInVault(hiddenAppKeys.value)) return
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.moveAppToFolder(app, folderId)
        }
    }

    fun toggleAppInFolder(app: AppInfo, folderId: Long) {
        if (app.isInVault(hiddenAppKeys.value)) return
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.toggleAppInFolder(app, folderId)
        }
    }

    fun removeAppFromFolder(folderId: Long, app: AppInfo) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.removeAppFromFolder(folderId, app.packageName, app.userSerialNumber)
        }
    }

    fun updateFolder(folderId: Long, name: String, apps: List<FolderApp>, fallbackName: String) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.updateFolder(
                folderId = folderId,
                name = name,
                apps = apps,
                fallbackName = fallbackName,
                privateKeys = currentPrivateAppKeys(),
            )
        }
    }

    fun deleteFolder(folderId: Long) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.deleteFolder(folderId)
        }
    }

    fun ungroupFolder(folderId: Long) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.ungroupFolder(folderId, privateKeys = currentPrivateAppKeys())
        }
    }

    fun saveHomeLayout(draft: HomeEditDraft, folderFallbackName: String) {
        val repo = folderRepository ?: return
        viewModelScope.launch(ioDispatcher) {
            repo.saveHomeLayout(draft, folderFallbackName, privateKeys = currentPrivateAppKeys())
        }
    }

    private fun currentPrivateAppKeys(): Set<String> =
        appRepository.appList.value
            .asSequence()
            .filter { it.isPrivateSpace }
            .mapTo(HashSet()) { it.appKey }

    /** Sets the icon shown for [app]; null restores the icon pack default. */
    fun setCustomAppIcon(app: AppInfo, override: AppIconOverride?) {
        // Private Space apps are never persisted to disk.
        if (app.isPrivateSpace) return
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setCustomAppIcon(app.appKey, override?.id)
        }
    }

    /** Renames [app]; a blank name, or the system one, restores the original label. */
    fun setCustomAppLabel(app: AppInfo, label: String) {
        // Private Space apps are never persisted to disk.
        if (app.isPrivateSpace) return
        val clean = sanitizeCustomAppLabel(label)
        val stored = clean.takeIf { it.isNotEmpty() && it != app.systemLabel }
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setCustomAppLabel(app.appKey, stored)
        }
    }

    fun setAppHidden(app: AppInfo, hidden: Boolean) {
        // Private Space apps are never persisted to disk (and have their own lockable section).
        if (app.isPrivateSpace) return
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setAppHidden(app.appKey, hidden)
        }
    }

    fun reorderFavorites(reordered: List<FavoriteApp>) {
        viewModelScope.launch(ioDispatcher) {
            favoriteDao.replaceAll(reordered.mapIndexed { index, fav -> fav.copy(position = index) })
        }
    }

    fun recordSearchLaunch(app: AppInfo) {
        // Private Space apps are never persisted to disk; vault launches are never recorded.
        if (app.isPrivateSpace || app.isInVault(hiddenAppKeys.value)) return
        viewModelScope.launch(ioDispatcher) {
            searchHistoryDao.recordLaunch(
                appKey = app.appKey,
                packageName = app.packageName,
                activityClassName = app.activityClassName,
                userHandleString = app.userSerialNumber.toString(),
                timestamp = System.currentTimeMillis(),
            )
        }
    }

    fun resolveApp(favorite: FavoriteApp): AppInfo? {
        val apps = visibleAppsOutsideVault(currentApps(), hiddenAppKeys.value)
        val favKey = normalizedFavoriteKey(favorite)
        return apps.firstOrNull { it.appKey == favKey }
            ?: if (favorite.userHandleString.isBlank() || favorite.userHandleString == "0") {
                apps.firstOrNull { it.packageName == favorite.packageName && it.userSerialNumber == 0L }
            } else {
                null
            }
    }

    fun resolveAppByKey(appKey: String): AppInfo? {
        if (appKey.isBlank() || appKey in hiddenAppKeys.value) return null
        val apps = visibleAppsOutsideVault(currentApps(), hiddenAppKeys.value)
        apps.firstOrNull { it.appKey == appKey }?.let { return it }
        val parts = appKey.split('|', limit = 2)
        val pkg = parts.firstOrNull().orEmpty()
        val serialStr = parts.getOrNull(1).orEmpty()
        if (pkg.isNotBlank() && (serialStr.isBlank() || serialStr == "0")) {
            return apps.firstOrNull { it.packageName == pkg && it.userSerialNumber == 0L }
        }
        return null
    }

    fun refreshAppsIfEmpty() {
        if (appRepository.appList.value.isEmpty()) {
            viewModelScope.launch(ioDispatcher) {
                appRepository.refreshApps()
            }
        }
    }

    fun refreshAppsOnResume(minIntervalMs: Long = 15_000L) {
        viewModelScope.launch(ioDispatcher) {
            appRepository.refreshAppsIfStale(minIntervalMs)
        }
    }

    fun addTodoTask(
        rawInput: String,
        scheduledAt: Long? = null,
        allDay: Boolean = false,
    ) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return
        val task = TodoTask(
            text = trimmed,
            scheduledAt = scheduledAt,
            allDay = scheduledAt != null && allDay,
        )
        viewModelScope.launch(ioDispatcher) {
            todoTaskDao.insert(task)
        }
    }

    fun updateTodoTask(task: TodoTask) {
        if (task.text.isBlank()) return
        viewModelScope.launch(ioDispatcher) {
            todoTaskDao.update(task.copy(text = task.text.trim()))
        }
    }

    fun toggleTodoTask(task: TodoTask) {
        viewModelScope.launch(ioDispatcher) {
            todoTaskDao.setDone(task.id, !task.isDone)
        }
    }

    fun deleteTodoTask(id: Long) {
        viewModelScope.launch(ioDispatcher) {
            todoTaskDao.deleteById(id)
        }
    }

    fun clearDoneTodoTasks() {
        viewModelScope.launch(ioDispatcher) {
            todoTaskDao.deleteAllDone()
        }
    }

    fun refreshCalendar() {
        viewModelScope.launch(ioDispatcher) {
            calendarRepository.refresh()
        }
    }

    fun startCalendarObserver() {
        calendarRepository.startObserving()
    }

    fun stopCalendarObserver() {
        calendarRepository.stopObserving()
    }

    fun ensureCalendarWindow(startMillis: Long, endMillis: Long) {
        viewModelScope.launch(ioDispatcher) {
            calendarRepository.ensureWindowCovers(startMillis, endMillis)
        }
    }

    fun dismissHubNotification(key: String) {
        NotificationPreviewStore.dismissNotification(key)
    }

    fun dismissAllHubNotifications() {
        NotificationPreviewStore.dismissAll(hubNotifications.value.map { it.key })
    }

    /** Dismisses every readable notification of one app (`package|userSerial`), not only the ones shown. */
    fun dismissAppNotifications(appKey: String) {
        val keys = inlineNotifications.value[appKey]?.map { it.key }.orEmpty()
        NotificationPreviewStore.dismissAll(keys)
    }

    fun setHubPackageMuted(packageName: String, muted: Boolean) {
        if (packageName.isBlank()) return
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setHubPackageMuted(packageName, muted)
        }
    }

    fun saveQuickChips(chips: List<QuickChip>) {
        // Private Space apps must never be persisted to quick chips.
        val privateKeys = appRepository.appList.value
            .asSequence()
            .filter { it.isPrivateSpace }
            .map { it.appKey }
            .toSet()
        val sanitized = chips.filterNot { it is QuickChip.App && it.appKey in privateKeys }
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setQuickChips(sanitized)
        }
    }

    fun reconcileHomeWidgets() {
        val host = widgetHostManager ?: return
        if (host.pendingOp != null || host.hasPersistingOps()) return
        viewModelScope.launch(ioDispatcher) {
            if (host.pendingOp != null || host.hasPersistingOps()) return@launch
            val current = prefsRepository.homePrefs.first().homeWidgets
            if (host.pendingOp != null || host.hasPersistingOps()) return@launch
            val result = reconcileStoredWidgets(
                stored = current,
                pausedProfileSerials = appRepository.pausedProfileSerials(),
                privateProfileSerials = appRepository.privateProfileSerials(),
                isBound = { id -> host.getAppWidgetInfo(id) != null },
            )
            if (result.keptStored != current) {
                prefsRepository.setHomeWidgets(result.keptStored)
            }
            result.prunedIds.forEach { host.deleteAppWidgetId(it) }
            host.deleteOrphanedHostIds(result.keptStored.map { it.appWidgetId }.toSet())
            _widgetRefreshTick.value += 1
        }
    }

    fun reorderHomeWidgets(reordered: List<StoredHomeWidget>) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setHomeWidgets(reordered)
        }
    }

    fun removeHomeWidget(appWidgetId: Int) {
        widgetHostManager?.deleteAppWidgetId(appWidgetId)
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.removeHomeWidget(appWidgetId)
        }
    }

    fun setWidgetSize(appWidgetId: Int, size: io.github.bonfiglioalessio.openlauncher.data.model.WidgetSize) {
        viewModelScope.launch(ioDispatcher) { prefsRepository.setWidgetSize(appWidgetId, size) }
    }

    fun setWidgetCarouselHeight(heightId: String) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setWidgetCarouselHeight(heightId)
        }
    }

    fun setWidgetMonochromeTheme(enabled: Boolean) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setWidgetMonochromeTheme(enabled)
        }
    }

    fun setWidgetCornerRadiusDp(radiusDp: Int) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setWidgetCornerRadiusDp(radiusDp)
        }
    }

    suspend fun loadWidgetProviders(): List<WidgetProviderItem> = withContext(ioDispatcher) {
        val host = widgetHostManager ?: return@withContext emptyList()
        val vault = hiddenAppKeys.value
        host.loadInstalledProviders(
            privateProfileSerials = appRepository.privateProfileSerials(),
            pausedProfileSerials = appRepository.pausedProfileSerials(),
        ).filterNot { isVaultAppKey(it.provider.packageName, it.userSerialNumber, vault) }
    }

    suspend fun loadPrivateProfileSerials(): Set<Long> = withContext(ioDispatcher) {
        appRepository.privateProfileSerials()
    }

    private fun normalizedFavoriteKey(favorite: FavoriteApp): String =
        "${favorite.packageName}|${favorite.userHandleString.ifBlank { "0" }}"
}
