package com.narotech.minmanage.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.narotech.minmanage.ClipboardMode
import com.narotech.minmanage.ClipboardState
import com.narotech.minmanage.archive.ArchiveEngine
import com.narotech.minmanage.data.settings.AppSettings
import com.narotech.minmanage.data.settings.SortField
import com.narotech.minmanage.data.settings.SortOrder
import com.narotech.minmanage.filesystem.FileEntry
import com.narotech.minmanage.filesystem.FileOperations
import com.narotech.minmanage.filesystem.StorageVolumeInfo
import com.narotech.minmanage.ui.components.EmptyStateView
import com.narotech.minmanage.ui.components.FileCategory
import com.narotech.minmanage.ui.components.FileTypeBadge
import com.narotech.minmanage.ui.components.MediaThumbnail
import com.narotech.minmanage.ui.components.formatBytes
import com.narotech.minmanage.ui.components.formatDate
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FilesScreen(
    currentDir: File,
    entries: List<FileEntry>,
    volumes: List<StorageVolumeInfo>,
    settings: AppSettings,
    selectedPaths: Set<String>,
    activeFilter: FileCategory?,
    clipboard: ClipboardState?,
    onNavigateDir: (File) -> Unit,
    onNavigateUp: () -> Unit,
    onOpenFile: (File) -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onToggleGrid: () -> Unit,
    onChangeSort: (SortField, SortOrder) -> Unit,
    onChangeFilter: (FileCategory?) -> Unit,
    onToggleHidden: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onCreateFile: (String) -> Unit,
    onRename: (File, String) -> Unit,
    onCopy: (List<File>, ClipboardMode) -> Unit,
    onPaste: () -> Unit,
    onClearClipboard: () -> Unit,
    onDelete: (List<File>) -> Unit,
    onFavorite: (File) -> Unit,
    onExtractHere: (File) -> Unit,
    onExtractToFolder: (File) -> Unit,
    onRequestCreateArchive: (List<File>) -> Unit,
    onOpenSearch: () -> Unit
) {
    val context = LocalContext.current
    var sortMenuOpen by remember { mutableStateOf(false) }
    var moreMenuOpen by remember { mutableStateOf(false) }
    var fabMenuOpen by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showCreateFileDialog by remember { mutableStateOf(false) }
    var contextEntry by remember { mutableStateOf<FileEntry?>(null) }
    var renameTarget by remember { mutableStateOf<File?>(null) }
    var propertiesTarget by remember { mutableStateOf<FileEntry?>(null) }
    var confirmDeleteFiles by remember { mutableStateOf<List<File>?>(null) }

    val selectedFiles = remember(selectedPaths, entries) {
        entries.filter { it.path in selectedPaths }.map { it.file }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (selectedPaths.isEmpty()) {
                Box {
                    FloatingActionButton(
                        onClick = { fabMenuOpen = true },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "New")
                    }
                    DropdownMenu(
                        expanded = fabMenuOpen,
                        onDismissRequest = { fabMenuOpen = false }
                    ) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Outlined.CreateNewFolder, null) },
                            text = { Text("New Folder") },
                            onClick = {
                                fabMenuOpen = false
                                showCreateFolderDialog = true
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Outlined.NoteAdd, null) },
                            text = { Text("New File") },
                            onClick = {
                                fabMenuOpen = false
                                showCreateFileDialog = true
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top Bar (Selection vs Normal)
            if (selectedPaths.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClearSelection) {
                        Icon(Icons.Outlined.Close, contentDescription = "Clear selection")
                    }
                    Text(
                        text = "${selectedPaths.size} selected",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onSelectAll) {
                        Icon(Icons.Outlined.SelectAll, contentDescription = "Select all")
                    }
                    IconButton(onClick = { onCopy(selectedFiles, ClipboardMode.COPY) }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy")
                    }
                    IconButton(onClick = { onCopy(selectedFiles, ClipboardMode.CUT) }) {
                        Icon(Icons.Outlined.ContentCut, contentDescription = "Cut")
                    }
                    IconButton(onClick = { onRequestCreateArchive(selectedFiles) }) {
                        Icon(Icons.Outlined.Archive, contentDescription = "Compress")
                    }
                    IconButton(onClick = {
                        if (settings.confirmBeforeDelete) {
                            confirmDeleteFiles = selectedFiles
                        } else {
                            onDelete(selectedFiles)
                        }
                    }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete")
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Up")
                    }
                    Text(
                        text = currentDir.name.ifBlank { "Storage" },
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onOpenSearch) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search")
                    }
                    IconButton(onClick = onToggleGrid) {
                        Icon(
                            imageVector = if (settings.isGridLayout) Icons.Outlined.ViewList else Icons.Outlined.GridView,
                            contentDescription = "Toggle layout"
                        )
                    }
                    Box {
                        IconButton(onClick = { sortMenuOpen = true }) {
                            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort")
                        }
                        DropdownMenu(
                            expanded = sortMenuOpen,
                            onDismissRequest = { sortMenuOpen = false }
                        ) {
                            SortField.entries.forEach { field ->
                                DropdownMenuItem(
                                    text = {
                                        val active = settings.sortField == field
                                        val arrow = if (active) {
                                            if (settings.sortOrder == SortOrder.ASC) " ↑" else " ↓"
                                        } else ""
                                        Text("${field.label}$arrow")
                                    },
                                    onClick = {
                                        sortMenuOpen = false
                                        val nextOrder = if (settings.sortField == field && settings.sortOrder == SortOrder.ASC) {
                                            SortOrder.DESC
                                        } else {
                                            SortOrder.ASC
                                        }
                                        onChangeSort(field, nextOrder)
                                    }
                                )
                            }
                        }
                    }
                    Box {
                        IconButton(onClick = { moreMenuOpen = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "More")
                        }
                        DropdownMenu(
                            expanded = moreMenuOpen,
                            onDismissRequest = { moreMenuOpen = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Select All") },
                                onClick = {
                                    moreMenuOpen = false
                                    onSelectAll()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (settings.showHiddenFiles) "Hide Hidden Files" else "Show Hidden Files") },
                                onClick = {
                                    moreMenuOpen = false
                                    onToggleHidden()
                                }
                            )
                        }
                    }
                }
            }

            // Storage Volumes & Path Breadcrumb Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                volumes.forEach { vol ->
                    val isCurrentRoot = currentDir.absolutePath.startsWith(vol.path)
                    FilterChip(
                        selected = isCurrentRoot,
                        onClick = { onNavigateDir(File(vol.path)) },
                        label = { Text(vol.label) },
                        leadingIcon = { Icon(Icons.Outlined.FolderOpen, null, modifier = Modifier.size(16.dp)) }
                    )
                }
                Text(
                    text = currentDir.absolutePath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            // Category Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val chips = listOf(
                    null to "All",
                    FileCategory.IMAGE to "Images",
                    FileCategory.VIDEO to "Videos",
                    FileCategory.AUDIO to "Audio",
                    FileCategory.DOCUMENT to "Docs",
                    FileCategory.ARCHIVE to "Archives",
                    FileCategory.APK to "APKs"
                )
                items(chips) { (cat, label) ->
                    FilterChip(
                        selected = activeFilter == cat,
                        onClick = { onChangeFilter(cat) },
                        label = { Text(label) }
                    )
                }
            }

            // Clipboard Paste Banner
            if (clipboard != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.ContentPaste, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${clipboard.files.size} item(s) to ${if (clipboard.mode == ClipboardMode.COPY) "copy" else "move"} here",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = onPaste) {
                            Text("Paste")
                        }
                        IconButton(onClick = onClearClipboard) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear clipboard")
                        }
                    }
                }
            }

            // Directory Listing
            if (entries.isEmpty()) {
                EmptyStateView(
                    title = "This folder is empty",
                    subtitle = "No files or folders match your current view.",
                    modifier = Modifier.weight(1f)
                )
            } else if (settings.isGridLayout) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(112.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(entries, key = { it.path }) { entry ->
                        val isSelected = entry.path in selectedPaths
                        FileGridItem(
                            entry = entry,
                            isSelected = isSelected,
                            onClick = {
                                if (selectedPaths.isNotEmpty()) onToggleSelect(entry.path)
                                else onOpenFile(entry.file)
                            },
                            onLongClick = { onToggleSelect(entry.path) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(entries, key = { it.path }) { entry ->
                        val isSelected = entry.path in selectedPaths
                        FileListItem(
                            entry = entry,
                            isSelected = isSelected,
                            onClick = {
                                if (selectedPaths.isNotEmpty()) onToggleSelect(entry.path)
                                else onOpenFile(entry.file)
                            },
                            onIconClick = { onToggleSelect(entry.path) },
                            onLongClick = { contextEntry = entry },
                            onMoreClick = { contextEntry = entry }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }

    // Item Context Bottom Sheet
    contextEntry?.let { item ->
        val isArchive = !item.isDirectory && ArchiveEngine.isSupportedArchive(item.file)
        ModalBottomSheet(onDismissRequest = { contextEntry = null }) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    FileTypeBadge(name = item.name, isDirectory = item.isDirectory)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(item.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (item.isDirectory) "${item.childCount} items" else formatBytes(item.sizeBytes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (isArchive) {
                    SheetActionRow(Icons.Outlined.Unarchive, "Extract Here") {
                        contextEntry = null
                        onExtractHere(item.file)
                    }
                    SheetActionRow(Icons.Outlined.FolderOpen, "Extract to Folder") {
                        contextEntry = null
                        onExtractToFolder(item.file)
                    }
                    SheetActionRow(Icons.Outlined.Archive, "View Files") {
                        contextEntry = null
                        onOpenFile(item.file)
                    }
                } else {
                    SheetActionRow(Icons.Outlined.Archive, "Compress") {
                        contextEntry = null
                        onRequestCreateArchive(listOf(item.file))
                    }
                }
                SheetActionRow(Icons.Outlined.DriveFileRenameOutline, "Rename") {
                    contextEntry = null
                    renameTarget = item.file
                }
                SheetActionRow(Icons.Outlined.ContentCut, "Move") {
                    contextEntry = null
                    onCopy(listOf(item.file), ClipboardMode.CUT)
                }
                SheetActionRow(Icons.Outlined.ContentCopy, "Copy") {
                    contextEntry = null
                    onCopy(listOf(item.file), ClipboardMode.COPY)
                }
                SheetActionRow(Icons.Outlined.StarOutline, "Toggle Favorite") {
                    contextEntry = null
                    onFavorite(item.file)
                }
                if (!item.isDirectory) {
                    SheetActionRow(Icons.Outlined.Share, "Share") {
                        contextEntry = null
                        FileOperations.shareFiles(context, listOf(item.file))
                    }
                }
                SheetActionRow(Icons.Outlined.Info, "Properties") {
                    contextEntry = null
                    propertiesTarget = item
                }
                SheetActionRow(
                    icon = Icons.Outlined.DeleteOutline,
                    label = "Delete",
                    tint = MaterialTheme.colorScheme.error
                ) {
                    contextEntry = null
                    if (settings.confirmBeforeDelete) {
                        confirmDeleteFiles = listOf(item.file)
                    } else {
                        onDelete(listOf(item.file))
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Create Folder Dialog
    if (showCreateFolderDialog) {
        TextInputDialog(
            title = "New Folder",
            initialValue = "",
            placeholder = "Folder name",
            confirmLabel = "Create",
            onConfirm = {
                showCreateFolderDialog = false
                onCreateFolder(it)
            },
            onDismiss = { showCreateFolderDialog = false }
        )
    }

    // Create File Dialog
    if (showCreateFileDialog) {
        TextInputDialog(
            title = "New File",
            initialValue = "untitled.txt",
            placeholder = "File name",
            confirmLabel = "Create",
            onConfirm = {
                showCreateFileDialog = false
                onCreateFile(it)
            },
            onDismiss = { showCreateFileDialog = false }
        )
    }

    // Rename Dialog
    renameTarget?.let { target ->
        TextInputDialog(
            title = "Rename",
            initialValue = target.name,
            placeholder = "New name",
            confirmLabel = "Rename",
            onConfirm = {
                renameTarget = null
                onRename(target, it)
            },
            onDismiss = { renameTarget = null }
        )
    }

    // Properties Dialog
    propertiesTarget?.let { item ->
        AlertDialog(
            onDismissRequest = { propertiesTarget = null },
            title = { Text("Properties") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Name: ${item.name}", style = MaterialTheme.typography.bodyMedium)
                    Text("Path: ${item.path}", style = MaterialTheme.typography.bodySmall)
                    Text("Type: ${if (item.isDirectory) "Folder" else item.category.name}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = if (item.isDirectory) "Items: ${item.childCount}" else "Size: ${formatBytes(item.sizeBytes)} (${item.sizeBytes} bytes)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text("Modified: ${formatDate(item.lastModified)}", style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { propertiesTarget = null }) { Text("Close") }
            }
        )
    }

    // Delete Confirmation Dialog
    confirmDeleteFiles?.let { files ->
        AlertDialog(
            onDismissRequest = { confirmDeleteFiles = null },
            title = { Text("Delete ${files.size} item(s)?") },
            text = { Text("Items will be moved to MinManage Recycle Bin so you can restore them later.") },
            confirmButton = {
                Button(onClick = {
                    val toDelete = files
                    confirmDeleteFiles = null
                    onDelete(toDelete)
                }) {
                    Text("Move to Bin")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteFiles = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileListItem(
    entry: FileEntry,
    isSelected: Boolean,
    onClick: () -> Unit,
    onIconClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val bgColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    else MaterialTheme.colorScheme.surface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onIconClick)
        ) {
            if (entry.category == FileCategory.IMAGE || entry.category == FileCategory.VIDEO) {
                MediaThumbnail(
                    file = entry.file,
                    contentUri = entry.contentUri,
                    targetPx = 128,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                FileTypeBadge(name = entry.name, isDirectory = entry.isDirectory)
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = if (entry.isDirectory) {
                "${entry.childCount} items • ${formatDate(entry.lastModified)}"
            } else {
                "${formatBytes(entry.sizeBytes)} • ${formatDate(entry.lastModified)}"
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isSelected) {
            Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
        } else {
            IconButton(onClick = onMoreClick) {
                Icon(Icons.Outlined.MoreVert, contentDescription = "Options")
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileGridItem(
    entry: FileEntry,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Card(
        modifier = Modifier
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (entry.category == FileCategory.IMAGE || entry.category == FileCategory.VIDEO) {
                AsyncImage(
                    model = entry.file,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                FileTypeBadge(name = entry.name, isDirectory = entry.isDirectory, boxSize = 52.dp)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = entry.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (entry.isDirectory) "${entry.childCount} items" else formatBytes(entry.sizeBytes),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@Composable
fun TextInputDialog(
    title: String,
    initialValue: String,
    placeholder: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(placeholder) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(text) }, enabled = text.isNotBlank()) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun FilePreviewDialog(
    file: File,
    onDismiss: () -> Unit,
    onOpenWithSystem: () -> Unit
) {
    val ext = file.extension.lowercase()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close")
                    }
                    Text(
                        text = file.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onOpenWithSystem) {
                        Text("Open With")
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        ext in listOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic") -> {
                            AsyncImage(
                                model = file,
                                contentDescription = file.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        ext == "pdf" -> {
                            PdfPreviewContent(file)
                        }
                        else -> {
                            val textContent = remember(file) {
                                try {
                                    file.bufferedReader().use { r ->
                                        val buf = CharArray(32 * 1024)
                                        val read = r.read(buf)
                                        if (read > 0) String(buf, 0, read) else "(Empty file)"
                                    }
                                } catch (e: Exception) {
                                    "Cannot preview file: ${e.message}"
                                }
                            }
                            Text(
                                text = textContent,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPreviewContent(file: File) {
    var pages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    DisposableEffect(file) {
        val rendered = mutableListOf<Bitmap>()
        try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = minOf(renderer.pageCount, 12)
                    for (i in 0 until count) {
                        renderer.openPage(i).use { page ->
                            val bmp = Bitmap.createBitmap(
                                page.width.coerceAtLeast(1),
                                page.height.coerceAtLeast(1),
                                Bitmap.Config.ARGB_8888
                            )
                            bmp.eraseColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            rendered.add(bmp)
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
        pages = rendered
        onDispose {
            rendered.forEach { it.recycle() }
        }
    }

    if (pages.isEmpty()) {
        Text("Unable to render PDF preview.")
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(pages) { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                )
            }
        }
    }
}
