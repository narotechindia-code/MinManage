package com.narotech.minmanage.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.narotech.minmanage.BuildConfig
import com.narotech.minmanage.data.db.FavoriteEntity
import com.narotech.minmanage.data.db.RecentFileEntity
import com.narotech.minmanage.data.db.RecycleBinEntity
import com.narotech.minmanage.filesystem.FileEntry
import com.narotech.minmanage.permissions.PermissionManager
import com.narotech.minmanage.ui.components.EmptyStateView
import com.narotech.minmanage.ui.components.FileCategory
import com.narotech.minmanage.ui.components.FileTypeBadge
import com.narotech.minmanage.ui.components.formatBytes
import com.narotech.minmanage.ui.components.formatDate
import com.narotech.minmanage.updater.UpdateManager
import com.narotech.minmanage.UpdateUiState
import java.io.File

@Composable
fun SearchDialog(
    query: String,
    results: List<FileEntry>,
    isSearching: Boolean,
    initialCategory: FileCategory?,
    onSearch: (String, FileCategory?) -> Unit,
    onOpenFile: (File) -> Unit,
    onClose: () -> Unit
) {
    var text by remember { mutableStateOf(query) }
    var selectedCat by remember { mutableStateOf(initialCategory) }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    OutlinedTextField(
                        value = text,
                        onValueChange = {
                            text = it
                            onSearch(it, selectedCat)
                        },
                        placeholder = { Text("Search files, extensions, folders...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, null) },
                        trailingIcon = {
                            if (text.isNotEmpty()) {
                                IconButton(onClick = {
                                    text = ""
                                    onSearch("", selectedCat)
                                }) {
                                    Icon(Icons.Outlined.Close, null)
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val chips = listOf(
                        null to "All",
                        FileCategory.IMAGE to "Images",
                        FileCategory.VIDEO to "Videos",
                        FileCategory.AUDIO to "Audio",
                        FileCategory.DOCUMENT to "Documents",
                        FileCategory.ARCHIVE to "Archives",
                        FileCategory.APK to "APKs"
                    )
                    items(chips) { (cat, label) ->
                        FilterChip(
                            selected = selectedCat == cat,
                            onClick = {
                                selectedCat = cat
                                onSearch(text, cat)
                            },
                            label = { Text(label) }
                        )
                    }
                }

                if (isSearching) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                if (results.isEmpty() && !isSearching) {
                    EmptyStateView(
                        title = "Search MinManage",
                        subtitle = "Type a filename, extension, or pick a category filter."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(results, key = { it.path }) { entry ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onClose()
                                        onOpenFile(entry.file)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FileTypeBadge(name = entry.name, isDirectory = entry.isDirectory)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(entry.path, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (!entry.isDirectory) {
                                        Text(formatBytes(entry.sizeBytes), style = MaterialTheme.typography.labelSmall)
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
fun FavoritesDialog(
    items: List<FavoriteEntity>,
    onOpen: (File) -> Unit,
    onRemove: (File) -> Unit,
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) }
                    Text("Favorites (${items.size})", style = MaterialTheme.typography.titleLarge)
                }
                if (items.isEmpty()) {
                    EmptyStateView("No Favorites Yet", "Star any file or folder from its menu for quick access.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(items, key = { it.path }) { fav ->
                            val file = File(fav.path)
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                                    .clickable {
                                        onClose()
                                        onOpen(file)
                                    }
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    FileTypeBadge(name = fav.name, isDirectory = fav.isDirectory)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(fav.name, style = MaterialTheme.typography.titleSmall)
                                        Text(fav.path, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { onRemove(file) }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Remove")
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
fun RecentFilesDialog(
    items: List<RecentFileEntity>,
    onOpen: (File) -> Unit,
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) }
                    Text("Recent Files (${items.size})", style = MaterialTheme.typography.titleLarge)
                }
                if (items.isEmpty()) {
                    EmptyStateView("No Recent Files", "Files you open in MinManage will appear here.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(items, key = { it.path }) { rec ->
                            val file = File(rec.path)
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                                    .clickable {
                                        onClose()
                                        onOpen(file)
                                    }
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    FileTypeBadge(name = rec.name, isDirectory = false)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rec.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${formatBytes(rec.sizeBytes)} • ${formatDate(rec.accessedAt)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
fun RecycleBinDialog(
    items: List<RecycleBinEntity>,
    onRestore: (RecycleBinEntity) -> Unit,
    onDeleteForever: (RecycleBinEntity) -> Unit,
    onEmptyBin: () -> Unit,
    onClose: () -> Unit
) {
    val totalBytes = items.sumOf { it.sizeBytes }
    var confirmEmpty by remember { mutableStateOf(false) }
    var confirmPermanentItem by remember { mutableStateOf<RecycleBinEntity?>(null) }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Recycle Bin", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${items.size} items • ${formatBytes(totalBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (items.isNotEmpty()) {
                        TextButton(onClick = { confirmEmpty = true }) { Text("Empty Bin") }
                    }
                }

                Text(
                    text = "Files deleted within MinManage are stored in a private app trash folder for recovery. Files deleted by external apps or Android system cleaners cannot be recovered here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )

                if (items.isEmpty()) {
                    EmptyStateView("Recycle Bin is Empty", "Deleted items will appear here for safe restoration.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(items, key = { it.id }) { item ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    FileTypeBadge(name = item.name, isDirectory = item.isDirectory)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = "${formatBytes(item.sizeBytes)} • Deleted ${formatDate(item.deletedAt)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onRestore(item) }) {
                                        Icon(Icons.Outlined.RestoreFromTrash, contentDescription = "Restore", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { confirmPermanentItem = item }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Forever", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            title = { Text("Empty Recycle Bin?") },
            text = { Text("All ${items.size} item(s) will be permanently deleted and cannot be recovered.") },
            confirmButton = {
                Button(onClick = {
                    confirmEmpty = false
                    onEmptyBin()
                }) { Text("Empty Bin") }
            },
            dismissButton = {
                TextButton(onClick = { confirmEmpty = false }) { Text("Cancel") }
            }
        )
    }

    confirmPermanentItem?.let { item ->
        AlertDialog(
            onDismissRequest = { confirmPermanentItem = null },
            title = { Text("Delete permanently?") },
            text = { Text("\"${item.name}\" will be permanently deleted and cannot be recovered.") },
            confirmButton = {
                Button(onClick = {
                    val target = item
                    confirmPermanentItem = null
                    onDeleteForever(target)
                }) { Text("Delete Forever") }
            },
            dismissButton = {
                TextButton(onClick = { confirmPermanentItem = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun UpdateReleaseDialog(
    state: UpdateUiState,
    onDownloadAndInstall: () -> Unit,
    onLater: () -> Unit
) {
    val context = LocalContext.current
    val release = state.availableRelease ?: return

    AlertDialog(
        onDismissRequest = { if (!state.isDownloading) onLater() },
        title = { Text("MinManage ${release.versionName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Current: ${BuildConfig.VERSION_NAME.substringBefore("-")} → New: ${release.versionName}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                if (release.apkSizeBytes > 0) {
                    Text(
                        text = "Download size: ${formatBytes(release.apkSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (release.releaseNotes.isNotBlank()) {
                    Text(
                        text = release.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .height(140.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
                if (state.isDownloading) {
                    val frac = if (state.totalBytes > 0) (state.downloadedBytes.toFloat() / state.totalBytes).coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                    Text(
                        text = "${formatBytes(state.downloadedBytes)} / ${formatBytes(state.totalBytes)}",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                if (state.error != null) {
                    Text(
                        text = state.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (!PermissionManager.hasInstallPackagesPermission(context)) {
                    Text(
                        text = "Note: Android requires 'Install unknown apps' permission to launch the system installer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            if (state.verifiedApk != null) {
                Button(onClick = {
                    if (!PermissionManager.hasInstallPackagesPermission(context)) {
                        context.startActivity(PermissionManager.createInstallPackagesSettingsIntent(context))
                    } else {
                        UpdateManager.launchInstaller(context, state.verifiedApk)
                    }
                }) {
                    Text("Install Now")
                }
            } else {
                Button(
                    onClick = {
                        if (!PermissionManager.hasInstallPackagesPermission(context)) {
                            context.startActivity(PermissionManager.createInstallPackagesSettingsIntent(context))
                        } else {
                            onDownloadAndInstall()
                        }
                    },
                    enabled = !state.isDownloading
                ) {
                    Text(if (state.isDownloading) "Downloading..." else "Update")
                }
            }
        },
        dismissButton = {
            if (!state.isDownloading) {
                TextButton(onClick = onLater) { Text("Later") }
            }
        }
    )
}
