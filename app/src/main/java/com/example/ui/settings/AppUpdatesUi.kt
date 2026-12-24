package com.example.ui.settings

import android.Manifest
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.R
import com.example.settings.AppSettings
import com.example.update.AppUpdateParser
import com.example.update.AppUpdateRelease
import com.example.update.UpdateCheckState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private val LEFTOVER_APK_NAME_REGEX = Regex("^(mewo|app-debug).*\\.apk$", RegexOption.IGNORE_CASE)

private fun hasApkCleanupPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
    }
}

private fun openAllFilesAccessSettings(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
    val appSpecific = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(appSpecific) }.isSuccess) return true
    val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching { context.startActivity(fallback) }.isSuccess
}

private fun isMewoApkFile(context: Context, file: File): Boolean {
    if (!file.isFile || !file.name.endsWith(".apk", ignoreCase = true)) return false
    val pkgName = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageArchiveInfo(
                file.absolutePath,
                PackageManager.PackageInfoFlags.of(0)
            )?.packageName
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)?.packageName
        }
    }.getOrNull()
    return pkgName == context.packageName || LEFTOVER_APK_NAME_REGEX.matches(file.name)
}

private fun findLeftoverMewoApks(context: Context): List<File> {
    if (!hasApkCleanupPermission(context)) return emptyList()
    val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
    if (!downloadsDir.exists() || !downloadsDir.isDirectory) return emptyList()
    val files = runCatching { downloadsDir.listFiles() }.getOrNull() ?: return emptyList()
    return files.filter { isMewoApkFile(context, it) }
}

private fun formatMegabytes(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f", mb.coerceAtLeast(0.0))
}

private fun openDownloadsFolder(context: Context): Boolean {
    val primaryIntent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (runCatching { context.startActivity(primaryIntent) }.isSuccess) return true

    val fallbackUri = Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADownload")
    val fallbackIntent = Intent(Intent.ACTION_VIEW, fallbackUri)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching { context.startActivity(fallbackIntent) }.isSuccess
}

@Composable
fun AppUpdateAvailableDialog(
    release: AppUpdateRelease,
    appSettings: AppSettings,
    onSkipVersion: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val dialogShape = RoundedCornerShape(minOf(appSettings.cardShapeStyle.mediumDp, 10).dp)
    val innerShape = RoundedCornerShape(minOf(appSettings.cardShapeStyle.smallDp, 8).dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = dialogShape,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("app_update_available_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Outlined.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.updates_dialog_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        R.string.updates_version_comparison,
                        BuildConfig.VERSION_CODE,
                        release.tagName
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.updates_dialog_body, release.title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (release.notes.isNotBlank()) {
                    Surface(
                        shape = innerShape,
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.updates_release_notes_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = release.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.updates_keep_data_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeUrl = AppUpdateParser.sanitizeHttpsGitHubUrl(release.downloadUrl)
                        ?: AppUpdateParser.sanitizeHttpsGitHubUrl(release.releasePageUrl)
                    if (safeUrl != null) {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        }
                    }
                    onDismiss()
                },
                shape = innerShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("app_update_download_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudDownload,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(stringResource(R.string.updates_download_apk))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = { onSkipVersion(release.versionCode) },
                    shape = innerShape,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("app_update_skip_button")
                ) {
                    Text(stringResource(R.string.updates_skip_version))
                }
                TextButton(
                    onClick = onDismiss,
                    shape = innerShape,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("app_update_later_button")
                ) {
                    Text(stringResource(R.string.updates_later))
                }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutAppUpdatesCard(
    appSettings: AppSettings,
    effectiveRepo: String,
    updateCheckState: UpdateCheckState,
    onToggleAutoCheck: (Boolean) -> Unit,
    onCheckNow: () -> Unit,
    onSaveRepoOverride: (String) -> Boolean,
    onOpenUpdateDialog: (AppUpdateRelease) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var showRepoDialog by remember { mutableStateOf(false) }
    var repoInput by remember(effectiveRepo) { mutableStateOf(effectiveRepo) }
    var repoError by remember { mutableStateOf<String?>(null) }
    var cleanupStatus by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var hasStoragePermission by remember { mutableStateOf(hasApkCleanupPermission(context)) }
    var leftoverCount by remember { mutableIntStateOf(0) }
    var leftoverBytes by remember { mutableLongStateOf(0L) }
    var isCleaningApks by remember { mutableStateOf(false) }

    val dialogShape = RoundedCornerShape(minOf(appSettings.cardShapeStyle.mediumDp, 10).dp)
    val innerShape = RoundedCornerShape(minOf(appSettings.cardShapeStyle.smallDp, 8).dp)
    val isChecking = updateCheckState is UpdateCheckState.Checking
    val invalidRepoError = stringResource(R.string.updates_repo_invalid)
    val noneToDeleteText = stringResource(R.string.updates_cleanup_none_to_delete)
    val cleanupFailedText = stringResource(R.string.updates_cleanup_failed)
    val noDownloadsAppText = stringResource(R.string.updates_cleanup_no_downloads_app)

    suspend fun refreshLeftoverScan() {
        val granted = hasApkCleanupPermission(context)
        hasStoragePermission = granted
        if (!granted) {
            leftoverCount = 0
            leftoverBytes = 0L
            return
        }
        val (count, totalBytes) = withContext(Dispatchers.IO) {
            val found = findLeftoverMewoApks(context)
            found.size to found.sumOf { it.length() }
        }
        leftoverCount = count
        leftoverBytes = totalBytes
    }

    LaunchedEffect(Unit) {
        refreshLeftoverScan()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch { refreshLeftoverScan() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val legacyPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        scope.launch { refreshLeftoverScan() }
    }

    fun deleteLeftoverApksNow() {
        if (isCleaningApks) return
        isCleaningApks = true
        cleanupStatus = null
        scope.launch {
            val (deleted, freedBytes, failed) = withContext(Dispatchers.IO) {
                val found = findLeftoverMewoApks(context)
                var delCount = 0
                var bytes = 0L
                var failCount = 0
                for (file in found) {
                    val size = file.length()
                    if (runCatching { file.delete() }.getOrDefault(false)) {
                        delCount++
                        bytes += size
                    } else {
                        failCount++
                    }
                }
                Triple(delCount, bytes, failCount)
            }
            refreshLeftoverScan()
            isCleaningApks = false
            val mbText = formatMegabytes(freedBytes)
            cleanupStatus = when {
                deleted == 1 -> context.getString(R.string.updates_cleanup_deleted_one, mbText) to false
                deleted > 1 -> context.getString(R.string.updates_cleanup_deleted_many, deleted, mbText) to false
                failed > 0 -> cleanupFailedText to true
                else -> noneToDeleteText to false
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("about_app_updates_card"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (updateCheckState is UpdateCheckState.UpdateAvailable) 1.5.dp else 1.dp,
            color = if (updateCheckState is UpdateCheckState.UpdateAvailable) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline
            }
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.updates_card_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(
                    R.string.updates_current_version_line,
                    BuildConfig.VERSION_NAME,
                    BuildConfig.VERSION_CODE
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (effectiveRepo.isNotBlank()) {
                    stringResource(R.string.updates_repo_line, effectiveRepo)
                } else {
                    stringResource(R.string.updates_repo_not_set)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.updates_auto_check_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.updates_auto_check_desc),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = appSettings.autoCheckUpdatesEnabled,
                    onCheckedChange = onToggleAutoCheck,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("updates_auto_check_switch")
                )
            }

            AnimatedVisibility(visible = updateCheckState !is UpdateCheckState.Idle) {
                val (statusText, statusColor) = when (updateCheckState) {
                    UpdateCheckState.Idle -> "" to MaterialTheme.colorScheme.onSurfaceVariant
                    UpdateCheckState.Checking ->
                        stringResource(R.string.updates_status_checking) to MaterialTheme.colorScheme.primary
                    is UpdateCheckState.UpToDate ->
                        stringResource(
                            R.string.updates_status_up_to_date,
                            updateCheckState.currentVersionCode
                        ) to MaterialTheme.colorScheme.primary
                    is UpdateCheckState.UpdateAvailable ->
                        stringResource(
                            R.string.updates_status_available,
                            updateCheckState.release.tagName
                        ) to MaterialTheme.colorScheme.primary
                    UpdateCheckState.NoRepoConfigured ->
                        stringResource(R.string.updates_status_no_repo) to MaterialTheme.colorScheme.error
                    is UpdateCheckState.Error ->
                        updateCheckState.message to MaterialTheme.colorScheme.error
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .testTag("updates_status_text")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCheckNow,
                    enabled = !isChecking,
                    shape = innerShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("updates_check_now_button")
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(
                            if (isChecking) R.string.updates_checking_short else R.string.updates_check_now
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = {
                        repoInput = effectiveRepo
                        repoError = null
                        showRepoDialog = true
                    },
                    shape = innerShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("updates_edit_repo_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.updates_edit_repo),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                if (updateCheckState is UpdateCheckState.UpdateAvailable) {
                    OutlinedButton(
                        onClick = {
                            onOpenUpdateDialog(updateCheckState.release)
                        },
                        shape = innerShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("updates_open_available_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.updates_download_apk),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (hasStoragePermission) {
                    when (leftoverCount) {
                        0 -> stringResource(R.string.updates_cleanup_ready_none)
                        1 -> stringResource(R.string.updates_cleanup_ready_one, formatMegabytes(leftoverBytes))
                        else -> stringResource(
                            R.string.updates_cleanup_ready_many,
                            leftoverCount,
                            formatMegabytes(leftoverBytes)
                        )
                    }
                } else {
                    stringResource(R.string.updates_cleanup_hint)
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (hasStoragePermission && leftoverCount > 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            AnimatedVisibility(visible = cleanupStatus != null) {
                val status = cleanupStatus
                if (status != null) {
                    Text(
                        text = status.first,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (status.second) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .testTag("updates_cleanup_status_text")
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (!hasStoragePermission) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                if (!openAllFilesAccessSettings(context)) {
                                    cleanupStatus = cleanupFailedText to true
                                }
                            } else {
                                legacyPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_EXTERNAL_STORAGE,
                                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                                    )
                                )
                            }
                        } else {
                            deleteLeftoverApksNow()
                        }
                    },
                    enabled = !isCleaningApks,
                    shape = innerShape,
                    border = BorderStroke(
                        1.dp,
                        if (hasStoragePermission && leftoverCount > 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline
                        }
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("updates_delete_apk_button")
                ) {
                    if (isCleaningApks) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(
                            if (hasStoragePermission) {
                                R.string.updates_delete_apk
                            } else {
                                R.string.updates_grant_storage
                            }
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (!openDownloadsFolder(context)) {
                            cleanupStatus = noDownloadsAppText to true
                        }
                    },
                    shape = innerShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("updates_open_downloads_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.updates_open_downloads),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }

    if (showRepoDialog) {
        AlertDialog(
            onDismissRequest = { showRepoDialog = false },
            shape = dialogShape,
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.testTag("updates_repo_dialog"),
            title = {
                Text(
                    text = stringResource(R.string.updates_repo_dialog_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.updates_repo_dialog_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = repoInput,
                        onValueChange = {
                            repoInput = it
                            repoError = null
                        },
                        label = { Text(stringResource(R.string.updates_repo_field_label)) },
                        placeholder = { Text(stringResource(R.string.updates_repo_field_placeholder)) },
                        singleLine = true,
                        isError = repoError != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("updates_repo_input")
                    )
                    if (repoError != null) {
                        Text(
                            text = repoError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onSaveRepoOverride(repoInput)) {
                            showRepoDialog = false
                            if (repoInput.isNotBlank()) {
                                onCheckNow()
                            }
                        } else {
                            repoError = invalidRepoError
                        }
                    },
                    shape = innerShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("updates_repo_save_button")
                ) {
                    Text(stringResource(R.string.updates_save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRepoDialog = false },
                    shape = innerShape,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("updates_repo_cancel_button")
                ) {
                    Text(stringResource(R.string.updates_cancel))
                }
            }
        )
    }
}
