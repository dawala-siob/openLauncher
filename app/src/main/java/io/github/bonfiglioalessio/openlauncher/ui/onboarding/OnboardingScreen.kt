package io.github.bonfiglioalessio.openlauncher.ui.onboarding

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.bonfiglioalessio.openlauncher.MainActivity
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.backup.BackupReadResult
import io.github.bonfiglioalessio.openlauncher.data.backup.LauncherBackup
import io.github.bonfiglioalessio.openlauncher.data.backup.LauncherBackupRepository
import io.github.bonfiglioalessio.openlauncher.service.MediaNotificationListener
import io.github.bonfiglioalessio.openlauncher.ui.settings.RestoreBackupDialog
import io.github.bonfiglioalessio.openlauncher.util.AppLocale
import io.github.bonfiglioalessio.openlauncher.util.openDefaultLauncherSettings
import io.github.bonfiglioalessio.openlauncher.util.showToast
import kotlinx.coroutines.launch

/** True when this app currently answers the HOME intent. */
internal fun isDefaultLauncher(context: Context): Boolean {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val resolved = runCatching {
        context.packageManager.resolveActivity(intent, 0)?.activityInfo?.packageName
    }.getOrNull()
    return resolved == context.packageName
}

/**
 * First-run guide: default launcher, language, notification access, and
 * optional backup import. Every step is optional and the whole guide can be
 * skipped; it can be reopened from Settings > System & Backup.
 */
@Composable
fun OnboardingScreen(
    backupRepository: LauncherBackupRepository,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var isDefault by remember { mutableStateOf(isDefaultLauncher(context)) }
    var notifEnabled by remember { mutableStateOf(MediaNotificationListener.isEnabled(context)) }
    var pendingRestore by remember { mutableStateOf<LauncherBackup?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isDefault = isDefaultLauncher(context)
                notifEnabled = MediaNotificationListener.isEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                when (val result = backupRepository.read(uri)) {
                    is BackupReadResult.Valid -> pendingRestore = result.backup
                    BackupReadResult.NotABackup ->
                        context.showToast(resources.getString(R.string.backup_import_invalid))
                    BackupReadResult.NewerVersion ->
                        context.showToast(resources.getString(R.string.backup_import_newer))
                    BackupReadResult.ReadFailed ->
                        context.showToast(resources.getString(R.string.backup_import_read_failed))
                }
            }
        }
    }

    val applyLanguage: (String) -> Unit = { tag ->
        if (tag != AppLocale.selectedTag(context)) {
            AppLocale.select(context, tag)
            // Same explicit restart as Settings (Activity.recreate() is unsafe on MIUI).
            // The guide is not marked done yet, so it reappears in the new language.
            (context as? Activity)?.let { activity ->
                activity.startActivity(
                    Intent(activity, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    },
                )
            }
        }
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
            Text(
                text = stringResource(R.string.onboarding_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.onboarding_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(20.dp))

            OnboardingStep(
                title = stringResource(R.string.onboarding_default_title),
                body = stringResource(
                    if (isDefault) R.string.onboarding_default_done else R.string.onboarding_default_body,
                ),
                actionLabel = stringResource(R.string.onboarding_default_action),
                actionEnabled = !isDefault,
                onAction = { context.openDefaultLauncherSettings() },
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

            Text(
                text = stringResource(R.string.onboarding_language_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.onboarding_language_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { applyLanguage("in") }) {
                    Text(stringResource(R.string.onboarding_language_indonesian))
                }
                TextButton(onClick = { applyLanguage("en") }) {
                    Text(stringResource(R.string.onboarding_language_english))
                }
                TextButton(onClick = { applyLanguage(AppLocale.SYSTEM) }) {
                    Text(stringResource(R.string.settings_language_system))
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

            OnboardingStep(
                title = stringResource(R.string.onboarding_notif_title),
                body = stringResource(
                    if (notifEnabled) R.string.onboarding_notif_done else R.string.onboarding_notif_body,
                ),
                actionLabel = stringResource(R.string.onboarding_notif_action),
                actionEnabled = !notifEnabled,
                onAction = { MediaNotificationListener.openSettings(context) },
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

            OnboardingStep(
                title = stringResource(R.string.onboarding_backup_title),
                body = stringResource(R.string.onboarding_backup_body),
                actionLabel = stringResource(R.string.onboarding_backup_action),
                actionEnabled = true,
                onAction = {
                    importLauncher.launch(
                        arrayOf("application/json", "text/plain", "application/octet-stream"),
                    )
                },
            )

            Spacer(modifier = Modifier.height(28.dp))
            Button(onClick = onFinish, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.onboarding_finish))
            }
            TextButton(onClick = onFinish, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.onboarding_skip))
            }
        }
    }

    pendingRestore?.let { backup ->
        val folderFallbackName = stringResource(R.string.folder_default_name)
        RestoreBackupDialog(
            replacesTodos = backup.todos != null,
            onConfirm = {
                pendingRestore = null
                scope.launch {
                    val plan = runCatching { backupRepository.restore(backup, folderFallbackName) }
                        .getOrElse {
                            context.showToast(resources.getString(R.string.backup_restore_failed))
                            return@launch
                        }
                    context.showToast(resources.getString(R.string.backup_restore_done))
                    plan.language?.let(applyLanguage)
                }
            },
            onDismiss = { pendingRestore = null },
        )
    }
}

@Composable
private fun OnboardingStep(
    title: String,
    body: String,
    actionLabel: String,
    actionEnabled: Boolean,
    onAction: () -> Unit,
) {
    Text(text = title, style = MaterialTheme.typography.titleMedium)
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = body,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(10.dp))
    OutlinedButton(onClick = onAction, enabled = actionEnabled) {
        Text(actionLabel)
    }
}
