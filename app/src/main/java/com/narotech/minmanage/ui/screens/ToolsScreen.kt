package com.narotech.minmanage.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import com.narotech.minmanage.filesystem.FileEntry
import com.narotech.minmanage.filesystem.FileOperations
import com.narotech.minmanage.permissions.PermissionManager
import com.narotech.minmanage.tools.ApkFileInfo
import com.narotech.minmanage.tools.DuplicateGroup
import com.narotech.minmanage.tools.ToolsEngine
import com.narotech.minmanage.ui.components.EmptyStateView
import com.narotech.minmanage.ui.components.FileCategory
import com.narotech.minmanage.ui.components.MinManageLogo
import com.narotech.minmanage.ui.components.formatBytes
import com.narotech.minmanage.ui.theme.MinManageColors
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ToolsScreen(
    currentDir: File,
    currentEntries: List<FileEntry>,
    apks: List<ApkFileInfo>,
    duplicates: List<DuplicateGroup>,
    duplicateStatus: String?,
    onOpenFilesTabForArchive: (FileCategory?) -> Unit,
    onOpenStorageTab: () -> Unit,
    onScanApks: () -> Unit,
    onScanDuplicates: () -> Unit,
    onDeleteFiles: (List<File>) -> Unit,
    onEncryptFiles: (List<File>, File, String) -> Unit,
    onRefreshDir: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showApkManager by remember { mutableStateOf(false) }
    var showDuplicateFinder by remember { mutableStateOf(false) }
    var showBatchRename by remember { mutableStateOf(false) }
    var showEncryptionDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Tools",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Featured Archive Manager Card matching storyboard Screen 8
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onOpenFilesTabForArchive(FileCategory.ARCHIVE) },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Archive Manager",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Compress, extract and manage archives",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    MinManageLogo(size = 52.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // 3x3 Tools Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ToolGridCard(
                        icon = Icons.Outlined.Archive,
                        title = "Compress",
                        tint = MinManageColors.RoyalBlue,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenFilesTabForArchive(null) }
                    )
                    ToolGridCard(
                        icon = Icons.Outlined.Unarchive,
                        title = "Extract",
                        tint = MinManageColors.ElectricBlue,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenFilesTabForArchive(FileCategory.ARCHIVE) }
                    )
                    ToolGridCard(
                        icon = Icons.Outlined.CreateNewFolder,
                        title = "Create Archive",
                        tint = MinManageColors.VioletBlue,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenFilesTabForArchive(null) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ToolGridCard(
                        icon = Icons.Outlined.DriveFileRenameOutline,
                        title = "Batch Rename",
                        tint = MinManageColors.CobaltDeep,
                        modifier = Modifier.weight(1f),
                        onClick = { showBatchRename = true }
                    )
                    ToolGridCard(
                        icon = Icons.Outlined.SwapHoriz,
                        title = "File Transfer",
                        tint = MinManageColors.CategoryMusic,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val files = currentEntries.filter { !it.isDirectory }.take(5).map { it.file }
                            if (files.isEmpty()) {
                                onShowToast("Open a folder with files to share via Nearby / System Share")
                            } else {
                                FileOperations.shareFiles(context, files)
                            }
                        }
                    )
                    ToolGridCard(
                        icon = Icons.Outlined.Android,
                        title = "APK Manager",
                        tint = MinManageColors.CategoryApk,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onScanApks()
                            showApkManager = true
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ToolGridCard(
                        icon = Icons.Outlined.PieChart,
                        title = "Storage Analyzer",
                        tint = MinManageColors.RoyalBlue,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenStorageTab
                    )
                    ToolGridCard(
                        icon = Icons.Outlined.FileCopy,
                        title = "Duplicate Finder",
                        tint = MinManageColors.WarningAmber,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onScanDuplicates()
                            showDuplicateFinder = true
                        }
                    )
                    ToolGridCard(
                        icon = Icons.Outlined.Lock,
                        title = "File Encryption",
                        tint = MinManageColors.CobaltDeep,
                        modifier = Modifier.weight(1f),
                        onClick = { showEncryptionDialog = true }
                    )
                }
            }
        }
    }

    // APK Manager Dialog
    if (showApkManager) {
        ApkManagerDialog(
            apks = apks,
            onClose = { showApkManager = false },
            onInstall = { apk ->
                if (!PermissionManager.hasInstallPackagesPermission(context)) {
                    onShowToast("Please allow 'Install unknown apps' for MinManage in Settings")
                    context.startActivity(PermissionManager.createInstallPackagesSettingsIntent(context))
                } else {
                    ToolsEngine.installApk(context, apk.file)
                }
            },
            onShare = { apk -> FileOperations.shareFiles(context, listOf(apk.file)) },
            onDelete = { apk ->
                onDeleteFiles(listOf(apk.file))
                onScanApks()
            }
        )
    }

    // Duplicate Finder Dialog
    if (showDuplicateFinder) {
        DuplicateFinderDialog(
            groups = duplicates,
            status = duplicateStatus,
            onRescan = onScanDuplicates,
            onDeleteFiles = { files ->
                onDeleteFiles(files)
                onScanDuplicates()
            },
            onClose = { showDuplicateFinder = false }
        )
    }

    // Batch Rename Dialog
    if (showBatchRename) {
        BatchRenameDialog(
            currentDir = currentDir,
            entries = currentEntries,
            onApply = { files, prefix, suffix, find, replace, numbering ->
                scope.launch {
                    val renamed = ToolsEngine.batchRename(files, prefix, suffix, find, replace, numbering)
                    onShowToast("Renamed $renamed file(s)")
                    onRefreshDir()
                    showBatchRename = false
                }
            },
            onDismiss = { showBatchRename = false }
        )
    }

    // File Encryption (AES-256 ZIP) Dialog
    if (showEncryptionDialog) {
        FileEncryptionDialog(
            currentDir = currentDir,
            entries = currentEntries,
            onEncrypt = { files, outFile, pwd ->
                showEncryptionDialog = false
                onEncryptFiles(files, outFile, pwd)
            },
            onDismiss = { showEncryptionDialog = false }
        )
    }
}

@Composable
private fun ToolGridCard(
    icon: ImageVector,
    title: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f))
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ApkManagerDialog(
    apks: List<ApkFileInfo>,
    onClose: () -> Unit,
    onInstall: (ApkFileInfo) -> Unit,
    onShare: (ApkFileInfo) -> Unit,
    onDelete: (ApkFileInfo) -> Unit
) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text("APK Manager (${apks.size})", style = MaterialTheme.typography.titleLarge)
                }

                if (apks.isEmpty()) {
                    EmptyStateView(
                        title = "No APK files found",
                        subtitle = "APK installers in shared storage will appear here."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(apks, key = { it.file.absolutePath }) { apk ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (apk.icon != null) {
                                            Image(
                                                bitmap = apk.icon.toBitmap(96, 96).asImageBitmap(),
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            )
                                        } else {
                                            Icon(
                                                Icons.Outlined.Android,
                                                null,
                                                tint = MinManageColors.CategoryApk,
                                                modifier = Modifier.size(44.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(apk.appName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = apk.packageName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "v${apk.versionName} (${apk.versionCode}) • ${formatBytes(apk.sizeBytes)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onInstall(apk) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Install")
                                        }
                                        IconButton(onClick = { onShare(apk) }) {
                                            Icon(Icons.Outlined.Share, contentDescription = "Share")
                                        }
                                        IconButton(onClick = { onDelete(apk) }) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DuplicateFinderDialog(
    groups: List<DuplicateGroup>,
    status: String?,
    onRescan: () -> Unit,
    onDeleteFiles: (List<File>) -> Unit,
    onClose: () -> Unit
) {
    var confirmGroup by remember { mutableStateOf<List<File>?>(null) }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = "Duplicate Finder",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onRescan) { Text("Rescan") }
                }

                if (status != null) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(status, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                } else if (groups.isEmpty()) {
                    EmptyStateView(
                        title = "No duplicate files found",
                        subtitle = "Your storage has no exact SHA-256 duplicate files."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(groups, key = { it.sha256 }) { grp ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "${grp.files.size} identical copies • ${formatBytes(grp.sizeBytes)} each",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    grp.files.forEachIndexed { idx, file ->
                                        Text(
                                            text = "${if (idx == 0) "[Keep] " else "• "}${file.absolutePath}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OutlinedButton(
                                        onClick = { confirmGroup = grp.files.drop(1) },
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Text("Delete ${grp.files.size - 1} Duplicate(s)")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    confirmGroup?.let { toDelete ->
        AlertDialog(
            onDismissRequest = { confirmGroup = null },
            title = { Text("Delete ${toDelete.size} duplicate(s)?") },
            text = { Text("The first copy will be kept, and the extra duplicates will be moved to Recycle Bin.") },
            confirmButton = {
                Button(onClick = {
                    val targets = toDelete
                    confirmGroup = null
                    onDeleteFiles(targets)
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmGroup = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun BatchRenameDialog(
    currentDir: File,
    entries: List<FileEntry>,
    onApply: (List<File>, String, String, String, String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val files = remember(entries) { entries.filter { !it.isDirectory }.take(50) }
    var selected by remember { mutableStateOf(files.map { it.file }.toSet()) }
    var prefix by remember { mutableStateOf("") }
    var suffix by remember { mutableStateOf("") }
    var find by remember { mutableStateOf("") }
    var replace by remember { mutableStateOf("") }
    var numbering by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Batch Rename (${currentDir.name})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${selected.size} of ${files.size} files in current folder selected",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(value = prefix, onValueChange = { prefix = it }, label = { Text("Prefix") }, singleLine = true)
                OutlinedTextField(value = suffix, onValueChange = { suffix = it }, label = { Text("Suffix") }, singleLine = true)
                OutlinedTextField(value = find, onValueChange = { find = it }, label = { Text("Find text") }, singleLine = true)
                OutlinedTextField(value = replace, onValueChange = { replace = it }, label = { Text("Replace with") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = numbering, onCheckedChange = { numbering = it })
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Append sequence numbers (_1, _2...)")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(selected.toList(), prefix, suffix, find, replace, numbering) },
                enabled = selected.isNotEmpty()
            ) { Text("Rename") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun FileEncryptionDialog(
    currentDir: File,
    entries: List<FileEntry>,
    onEncrypt: (List<File>, File, String) -> Unit,
    onDismiss: () -> Unit
) {
    val available = remember(entries) { entries.take(30) }
    var selected by remember { mutableStateOf(setOf<File>()) }
    var archiveName by remember { mutableStateOf("Encrypted_${System.currentTimeMillis() / 1000}") }
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("AES-256 File Encryption") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Creates an AES-256 encrypted ZIP archive in ${currentDir.name}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = archiveName,
                    onValueChange = { archiveName = it },
                    label = { Text("Output Name") },
                    suffix = { Text(".zip") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Encryption Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                Text("Select items (${selected.size} chosen):", style = MaterialTheme.typography.labelMedium)
                LazyColumn(modifier = Modifier.height(140.dp)) {
                    items(available) { entry ->
                        val checked = entry.file in selected
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = if (checked) selected - entry.file else selected + entry.file
                                }
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selected = if (checked) selected - entry.file else selected + entry.file
                                }
                            )
                            Text(
                                text = entry.name,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val out = File(currentDir, "${archiveName.trim()}.zip")
                    onEncrypt(selected.toList(), out, password)
                },
                enabled = selected.isNotEmpty() && password.isNotBlank() && archiveName.isNotBlank()
            ) { Text("Encrypt") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
