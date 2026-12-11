package com.narotech.minmanage.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.FolderDelete
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.narotech.minmanage.R
import com.narotech.minmanage.filesystem.FileEntry
import com.narotech.minmanage.filesystem.FileOperations
import com.narotech.minmanage.permissions.PermissionManager
import com.narotech.minmanage.tools.ApkFileInfo
import com.narotech.minmanage.tools.DuplicateGroup
import com.narotech.minmanage.tools.ToolsEngine
import com.narotech.minmanage.ui.components.formatBytes
import com.narotech.minmanage.ui.theme.MinManageColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun CleanUpScreen(
    currentEntries: List<FileEntry>,
    apks: List<ApkFileInfo>,
    duplicates: List<DuplicateGroup>,
    duplicateStatus: String?,
    recycleBinBytes: Long,
    onOpenStorageTab: () -> Unit,
    onOpenFilesTab: () -> Unit,
    onOpenRecycleBin: () -> Unit,
    onScanApks: () -> Unit,
    onScanDuplicates: () -> Unit,
    onDeleteFiles: (List<File>) -> Unit,
    onRefreshDir: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showApkManager by remember { mutableStateOf(false) }
    var showDuplicateFinder by remember { mutableStateOf(false) }
    var confirmCleanEmpty by remember { mutableStateOf(false) }

    val duplicateSavings = duplicates.sumOf { it.sizeBytes * (it.files.size - 1).coerceAtLeast(0) }
    val reclaimableBytes = recycleBinBytes + duplicateSavings

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "CleanUp",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // CleanUp Hero Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.cleanup_hero_bg),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.25f,
                        modifier = Modifier.matchParentSize()
                    )
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Outlined.CleaningServices, null, tint = Color.White, modifier = Modifier.size(26.dp))
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (reclaimableBytes > 0) "${formatBytes(reclaimableBytes)} Reclaimable" else "Smart Storage CleanUp",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Clean empty folders, duplicates, APKs & trash",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { confirmCleanEmpty = true },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Clean Empty")
                            }
                            Button(
                                onClick = onOpenRecycleBin,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Recycle Bin")
                            }
                        }
                    }
                }
            }
        }

        // Featured Nearby Share Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .clickable {
                        val files = currentEntries.filter { !it.isDirectory }.take(5).map { it.file }
                        if (files.isEmpty()) {
                            // Launch Android Quick Share / Nearby Share intent directly if available
                            val quickShare = Intent("com.google.android.gms.SHARE_NEARBY").apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            try {
                                context.startActivity(quickShare)
                            } catch (_: Exception) {
                                onShowToast("Select files in Files tab to send via Nearby Share")
                                onOpenFilesTab()
                            }
                        } else {
                            FileOperations.shareFiles(context, files)
                        }
                    },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                    ) {
                        Icon(
                            Icons.Outlined.NearMe,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Nearby Share",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Send files wirelessly to nearby devices via Quick Share",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // CleanUp Actions Grid (2x3)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CleanUpGridCard(
                        icon = Icons.Outlined.FileCopy,
                        title = "Duplicate Files",
                        tint = MinManageColors.WarningAmber,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onScanDuplicates()
                            showDuplicateFinder = true
                        }
                    )
                    CleanUpGridCard(
                        icon = Icons.Outlined.PieChart,
                        title = "Storage Analyzer",
                        tint = MinManageColors.RoyalBlue,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenStorageTab
                    )
                    CleanUpGridCard(
                        icon = Icons.Outlined.Android,
                        title = "APK Cleaner",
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
                    CleanUpGridCard(
                        icon = Icons.Outlined.FolderDelete,
                        title = "Empty Folders",
                        tint = MinManageColors.ElectricBlue,
                        modifier = Modifier.weight(1f),
                        onClick = { confirmCleanEmpty = true }
                    )
                    CleanUpGridCard(
                        icon = Icons.Outlined.Storage,
                        title = "Large Files",
                        tint = MinManageColors.VioletBlue,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenStorageTab
                    )
                    CleanUpGridCard(
                        icon = Icons.Outlined.DeleteOutline,
                        title = "Recycle Bin",
                        tint = MinManageColors.ErrorRed,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenRecycleBin
                    )
                }
            }
        }
    }

    if (showApkManager) {
        ApkManagerDialog(
            apks = apks,
            onClose = { showApkManager = false },
            onInstall = { apk ->
                if (!PermissionManager.hasInstallPackagesPermission(context)) {
                    onShowToast("Allow 'Install unknown apps' for MinManage in Settings")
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

    if (confirmCleanEmpty) {
        AlertDialog(
            onDismissRequest = { confirmCleanEmpty = false },
            title = { Text("Clean Empty Folders?") },
            text = { Text("MinManage will scan shared storage and remove empty directories (excluding Android system folders).") },
            confirmButton = {
                Button(onClick = {
                    confirmCleanEmpty = false
                    scope.launch {
                        val removed = withContext(Dispatchers.IO) {
                            cleanEmptyFolders(android.os.Environment.getExternalStorageDirectory())
                        }
                        onShowToast(
                            if (removed > 0) "Cleaned $removed empty folder(s)" else "No empty folders found"
                        )
                        onRefreshDir()
                    }
                }) { Text("Clean Now") }
            },
            dismissButton = {
                TextButton(onClick = { confirmCleanEmpty = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CleanUpGridCard(
    icon: ImageVector,
    title: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .border(0.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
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

private fun cleanEmptyFolders(root: File, depth: Int = 0): Int {
    if (depth > 6 || !root.isDirectory) return 0
    if (depth == 1 && root.name == "Android") return 0
    var count = 0
    root.listFiles()?.forEach { child ->
        if (child.isDirectory && !child.name.startsWith(".")) {
            count += cleanEmptyFolders(child, depth + 1)
            if (child.listFiles()?.isEmpty() == true) {
                if (child.delete()) count++
            }
        }
    }
    return count
}
