package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.update.UpdateInfo
import io.github.bonfiglioalessio.openlauncher.data.update.UpdateManager
import kotlinx.coroutines.launch

private sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data object CheckFailed : UpdateUiState
    data class Available(val info: UpdateInfo) : UpdateUiState
    data class Downloading(val info: UpdateInfo, val percent: Int) : UpdateUiState
    data object DownloadFailed : UpdateUiState
    data object NeedsInstallPermission : UpdateUiState
}

/** Settings → System & Backup → Updates: manual check, download, install. */
@Composable
internal fun UpdateSettingsSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentVersion = remember(context) { UpdateManager.installedVersionName(context) }
    val pendingVersion = remember(context) { UpdateManager.pendingUpdateVersionName(context) }
    var state by remember { mutableStateOf<UpdateUiState>(UpdateUiState.Idle) }
    var downloadPercent by remember { mutableIntStateOf(0) }

    fun startDownload(info: UpdateInfo) {
        if (!UpdateManager.canInstallPackages(context)) {
            state = UpdateUiState.NeedsInstallPermission
            UpdateManager.openInstallPermissionSettings(context)
            return
        }
        downloadPercent = 0
        state = UpdateUiState.Downloading(info, 0)
        scope.launch {
            val ok = UpdateManager.downloadVerifyAndInstall(context, info) { percent ->
                downloadPercent = percent
            }
            state = if (ok) UpdateUiState.Idle else UpdateUiState.DownloadFailed
        }
    }

    SectionHeader(stringResource(R.string.settings_section_update))
    val statusText = when (val s = state) {
        UpdateUiState.Idle -> pendingVersion?.let {
            stringResource(R.string.settings_update_available, it)
        } ?: stringResource(R.string.settings_update_current_version, currentVersion)
        UpdateUiState.Checking -> stringResource(R.string.settings_update_checking)
        UpdateUiState.UpToDate -> stringResource(R.string.settings_update_up_to_date)
        UpdateUiState.CheckFailed -> stringResource(R.string.settings_update_failed)
        is UpdateUiState.Available ->
            stringResource(R.string.settings_update_available, s.info.versionName)
        is UpdateUiState.Downloading ->
            stringResource(R.string.settings_update_downloading, downloadPercent)
        UpdateUiState.DownloadFailed -> stringResource(R.string.settings_update_download_failed)
        UpdateUiState.NeedsInstallPermission ->
            stringResource(R.string.settings_update_install_permission)
    }
    SettingsAction(
        title = stringResource(R.string.settings_update_check),
        subtitle = statusText,
        onClick = {
            if (state is UpdateUiState.Checking || state is UpdateUiState.Downloading) {
                return@SettingsAction
            }
            state = UpdateUiState.Checking
            scope.launch {
                state = when (val result = UpdateManager.check(context)) {
                    is UpdateManager.CheckResult.UpdateAvailable ->
                        UpdateUiState.Available(result.info)
                    UpdateManager.CheckResult.UpToDate -> UpdateUiState.UpToDate
                    UpdateManager.CheckResult.Failed -> UpdateUiState.CheckFailed
                }
            }
        },
    )
    val available = (state as? UpdateUiState.Available)?.info
    if (available != null) {
        SettingsAction(
            title = stringResource(R.string.settings_update_download_install),
            subtitle = stringResource(
                R.string.settings_update_available,
                available.versionName,
            ),
            onClick = { startDownload(available) },
        )
        if (available.releaseNotes.isNotBlank()) {
            Text(
                text = available.releaseNotes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }
    }
    if (state is UpdateUiState.Downloading) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
        ) {
            LinearProgressIndicator(
                progress = { downloadPercent / 100f },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
