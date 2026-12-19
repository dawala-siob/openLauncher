package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.bonfiglioalessio.openlauncher.data.backup.LauncherBackupRepository
import io.github.bonfiglioalessio.openlauncher.data.db.FavoriteDao
import io.github.bonfiglioalessio.openlauncher.data.db.FolderDao
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FavoriteApp
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.HomeShortcut
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChip
import io.github.bonfiglioalessio.openlauncher.data.model.StoredHomeWidget
import io.github.bonfiglioalessio.openlauncher.data.model.applyCustomAppIcons
import io.github.bonfiglioalessio.openlauncher.data.model.applyCustomAppLabels
import io.github.bonfiglioalessio.openlauncher.data.model.isVaultAppKey
import io.github.bonfiglioalessio.openlauncher.data.model.visibleAppsOutsideVault
import io.github.bonfiglioalessio.openlauncher.data.repository.AppRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.HomeFolderRepository
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.data.widget.HomeWidgetHostManager
import io.github.bonfiglioalessio.openlauncher.data.widget.WidgetProviderItem
import io.github.bonfiglioalessio.openlauncher.ui.home.HomeEditDraft
import io.github.bonfiglioalessio.openlauncher.util.AppIconCache
import io.github.bonfiglioalessio.openlauncher.util.ThemeMode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel internal constructor(
    val prefsRepository: PrefsRepository,
    favoriteDao: FavoriteDao,
    folderDao: FolderDao,
    private val homeFolderRepository: HomeFolderRepository,
    private val appRepository: AppRepository,
    val widgetHostManager: HomeWidgetHostManager,
    val backupRepository: LauncherBackupRepository,
    private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    @Inject
    constructor(
        prefsRepository: PrefsRepository,
        favoriteDao: FavoriteDao,
        folderDao: FolderDao,
        homeFolderRepository: HomeFolderRepository,
        appRepository: AppRepository,
        widgetHostManager: HomeWidgetHostManager,
        backupRepository: LauncherBackupRepository,
    ) : this(
        prefsRepository = prefsRepository,
        favoriteDao = favoriteDao,
        folderDao = folderDao,
        homeFolderRepository = homeFolderRepository,
        appRepository = appRepository,
        widgetHostManager = widgetHostManager,
        backupRepository = backupRepository,
        ioDispatcher = Dispatchers.IO,
    )

    val homePrefs: StateFlow<HomePrefs> = prefsRepository.homePrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomePrefs())

    val themeMode: StateFlow<ThemeMode> = prefsRepository.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)

    val favorites: StateFlow<List<FavoriteApp>> = favoriteDao.getAllFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val folders: StateFlow<List<HomeFolder>> = folderDao.observeAllFolders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val folderAppsByFolderId: StateFlow<Map<Long, List<FolderApp>>> = folderDao.observeAllFolderApps()
        .map { rows -> rows.groupBy { it.folderId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val homeShortcuts: StateFlow<List<HomeShortcut>> = homeFolderRepository.observeHomeShortcuts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val appList: StateFlow<List<AppInfo>> = combine(
        appRepository.appList,
        prefsRepository.customAppLabels,
        prefsRepository.customAppIcons,
    ) { raw, labels, icons ->
        applyCustomAppIcons(applyCustomAppLabels(raw, labels), icons)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Vault membership (legacy `hidden_app_keys`); only the Privacy manager may list these. */
    val vaultKeys: StateFlow<Set<String>> = prefsRepository.hiddenAppKeys
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /** Apps for every Settings picker/editor: vault apps are never offered. */
    val visibleAppList: StateFlow<List<AppInfo>> = combine(
        appList,
        vaultKeys,
    ) { apps, vault -> visibleAppsOutsideVault(apps, vault) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val hiddenApps: StateFlow<List<AppInfo>> = combine(
        appList,
        prefsRepository.hiddenAppKeys,
    ) { apps, hiddenKeys ->
        if (hiddenKeys.isEmpty()) {
            emptyList()
        } else {
            apps.filter { !it.isPrivateSpace && it.appKey in hiddenKeys }.sorted()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun saveHomeLayout(draft: HomeEditDraft, folderFallbackName: String) {
        val privateKeys = appList.value
            .asSequence()
            .filter { it.isPrivateSpace }
            .mapTo(HashSet()) { it.appKey }
        viewModelScope.launch(ioDispatcher) {
            homeFolderRepository.saveHomeLayout(
                draft = draft,
                folderFallbackName = folderFallbackName,
                privateKeys = privateKeys,
            )
        }
    }

    /** Creates preset folders that do not exist yet (case-insensitive); returns how many were created. */
    fun createPresetFolders(names: List<String>, onDone: (Int) -> Unit) {
        viewModelScope.launch(ioDispatcher) {
            val existing = folders.value.map { it.name.trim().lowercase() }.toHashSet()
            var created = 0
            names.forEach { name ->
                if (existing.add(name.trim().lowercase())) {
                    homeFolderRepository.createFolder(name, emptyList(), name)
                    created++
                }
            }
            withContext(Dispatchers.Main) { onDone(created) }
        }
    }

    fun saveQuickChips(chips: List<QuickChip>) {
        // Private Space apps must never be persisted to quick chips.
        val privateKeys = appList.value
            .asSequence()
            .filter { it.isPrivateSpace }
            .mapTo(HashSet()) { it.appKey }
        val sanitized = chips.filterNot { it is QuickChip.App && it.appKey in privateKeys }
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setQuickChips(sanitized)
        }
    }

    suspend fun loadWidgetProvidersWithPrivateSerials(): Pair<Set<Long>, List<WidgetProviderItem>> =
        withContext(ioDispatcher) {
            val priv = appRepository.privateProfileSerials()
            val paused = appRepository.pausedProfileSerials()
            val vault = vaultKeys.value
            priv to widgetHostManager.loadInstalledProviders(
                privateProfileSerials = priv,
                pausedProfileSerials = paused,
            ).filterNot { isVaultAppKey(it.provider.packageName, it.userSerialNumber, vault) }
        }

    fun reorderHomeWidgets(reordered: List<StoredHomeWidget>) {
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.setHomeWidgets(reordered)
        }
    }

    fun removeHomeWidget(appWidgetId: Int) {
        widgetHostManager.deleteAppWidgetId(appWidgetId)
        viewModelScope.launch(ioDispatcher) {
            prefsRepository.removeHomeWidget(appWidgetId)
        }
    }

    suspend fun refreshAppsAndClearIconCache(): Int = withContext(ioDispatcher) {
        AppIconCache.clear()
        appRepository.refreshApps()
        // Count only visible apps so the toast never hints at vault contents.
        visibleAppsOutsideVault(appRepository.appList.value, vaultKeys.value).size
    }
}
