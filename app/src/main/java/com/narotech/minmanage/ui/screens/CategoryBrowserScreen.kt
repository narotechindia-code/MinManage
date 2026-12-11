package com.narotech.minmanage.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.narotech.minmanage.ClipboardMode
import com.narotech.minmanage.archive.ArchiveEngine
import com.narotech.minmanage.filesystem.FileEntry
import com.narotech.minmanage.filesystem.FileOperations
import com.narotech.minmanage.tools.ToolsEngine
import com.narotech.minmanage.ui.components.EmptyStateView
import com.narotech.minmanage.ui.components.FileCategory
import com.narotech.minmanage.ui.components.FileTypeBadge
import com.narotech.minmanage.ui.components.MediaThumbnail
import com.narotech.minmanage.ui.components.formatBytes
import com.narotech.minmanage.ui.components.formatDate
import java.io.File

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CategoryBrowserDialog(
    category: FileCategory?,
    items: List<FileEntry>,
    isLoading: Boolean,
    isGrid: Boolean,
    onSelectCategory: (FileCategory?) -> Unit,
    onToggleGrid: () -> Unit,
    onOpenFile: (File, List<File>) -> Unit,
    onCopy: (List<File>, ClipboardMode) -> Unit,
    onCompress: (List<File>) -> Unit,
    onRename: (File, String) -> Unit,
    onDuplicate: (File) -> Unit,
    onFavorite: (File) -> Unit,
    onExtractHere: (File) -> Unit,
    onExtractToFolder: (File) -> Unit,
    onDelete: (List<File>) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var selectionMode by remember { mutableStateOf(false) }
    var selectedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmDeleteFiles by remember { mutableStateOf<List<File>?>(null) }
    var categoryMenuOpen by remember { mutableStateOf(false) }
    var selectedAlbumPath by remember(category) { mutableStateOf<String?>(null) }
    var showFilterBar by remember { mutableStateOf(false) }
    var filterQuery by remember { mutableStateOf("") }
    var contextEntry by remember { mutableStateOf<FileEntry?>(null) }
    var renameTarget by remember { mutableStateOf<File?>(null) }
    var infoTarget by remember { mutableStateOf<FileEntry?>(null) }

    val albums = remember(items) {
        items.mapNotNull { it.file.parentFile }
            .groupingBy { it.absolutePath }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { (path, count) ->
                Triple(path, File(path).name.ifBlank { "Root" }, count)
            }
    }

    val filteredItems = remember(items, selectedAlbumPath, filterQuery) {
        val byAlbum = if (selectedAlbumPath == null) {
            items
        } else {
            items.filter { it.file.parentFile?.absolutePath == selectedAlbumPath }
        }
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) byAlbum else byAlbum.filter { it.name.lowercase().contains(q) }
    }

    val selectedFiles = remember(selectedPaths, filteredItems) {
        filteredItems.filter { it.path in selectedPaths }.map { it.file }
    }
    val allFiles = remember(filteredItems) { filteredItems.map { it.file } }

    val title = categoryLabel(category)

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (selectionMode || selectedPaths.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            selectionMode = false
                            selectedPaths = emptySet()
                        }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Cancel selection")
                        }
                        Text(
                            text = "${selectedPaths.size} selected",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            selectedPaths = if (selectedPaths.size == filteredItems.size) {
                                emptySet()
                            } else {
                                filteredItems.map { it.path }.toSet()
                            }
                        }) {
                            Text(
                                if (selectedPaths.size == filteredItems.size && filteredItems.isNotEmpty()) "Deselect All"
                                else "Select All"
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onClose) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        // Folder / Album Dropdown for current category (Camera, Downloads, Screenshots, etc.)
                        Box(modifier = Modifier.weight(1f)) {
                            val headerName = if (selectedAlbumPath == null) {
                                "$title (${filteredItems.size})"
                            } else {
                                "${File(selectedAlbumPath!!).name} (${filteredItems.size})"
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { categoryMenuOpen = true }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = headerName,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Select folder or album")
                            }
                            DropdownMenu(
                                expanded = categoryMenuOpen,
                                onDismissRequest = { categoryMenuOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "All $title (${items.size})",
                                            fontWeight = if (selectedAlbumPath == null) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selectedAlbumPath == null) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        categoryMenuOpen = false
                                        selectedAlbumPath = null
                                    }
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                albums.forEach { (albumPath, albumName, count) ->
                                    val isCurrent = selectedAlbumPath == albumPath
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "$albumName ($count)",
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isCurrent) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = {
                                            categoryMenuOpen = false
                                            selectedAlbumPath = albumPath
                                        }
                                    )
                                }
                            }
                        }

                        IconButton(onClick = { showFilterBar = !showFilterBar }) {
                            Icon(Icons.Outlined.Search, contentDescription = "Filter")
                        }
                        IconButton(onClick = { selectionMode = true }) {
                            Icon(Icons.Outlined.SelectAll, contentDescription = "Multi-select")
                        }
                        IconButton(onClick = onToggleGrid) {
                            Icon(
                                if (isGrid) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                                contentDescription = "Toggle View"
                            )
                        }
                    }
                }

                if (showFilterBar) {
                    OutlinedTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        placeholder = { Text("Filter $title...") },
                        singleLine = true,
                        trailingIcon = {
                            if (filterQuery.isNotEmpty()) {
                                IconButton(onClick = { filterQuery = "" }) {
                                    Icon(Icons.Outlined.Close, null)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                if (isLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                if (filteredItems.isEmpty() && !isLoading) {
                    EmptyStateView(
                        title = "No $title Found",
                        subtitle = "Items in this category will appear here."
                    )
                } else if (isGrid) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = 12.dp,
                            bottom = if (selectedPaths.isNotEmpty()) 96.dp else 12.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filteredItems, key = { it.path }) { entry ->
                            val selected = entry.path in selectedPaths
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .combinedClickable(
                                        onClick = {
                                            if (selectionMode || selectedPaths.isNotEmpty()) {
                                                selectedPaths = if (selected) selectedPaths - entry.path else selectedPaths + entry.path
                                            } else {
                                                onOpenFile(entry.file, allFiles)
                                            }
                                        },
                                        onLongClick = { contextEntry = entry }
                                    )
                            ) {
                                if (entry.category == FileCategory.IMAGE || entry.category == FileCategory.VIDEO) {
                                    MediaThumbnail(
                                        file = entry.file,
                                        contentUri = entry.contentUri,
                                        targetPx = 240,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (entry.category == FileCategory.VIDEO) {
                                        Icon(
                                            Icons.Outlined.PlayCircleOutline,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(32.dp)
                                        )
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        FileTypeBadge(name = entry.name, isDirectory = entry.isDirectory, boxSize = 44.dp)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = entry.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Tapping top-left icon/circle toggles selection directly
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else Color.Black.copy(alpha = 0.28f)
                                        )
                                        .clickable {
                                            selectionMode = true
                                            selectedPaths = if (selected) selectedPaths - entry.path else selectedPaths + entry.path
                                        }
                                ) {
                                    Icon(
                                        Icons.Outlined.CheckCircle,
                                        contentDescription = "Select",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = if (selectedPaths.isNotEmpty()) 96.dp else 12.dp
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filteredItems, key = { it.path }) { entry ->
                            val selected = entry.path in selectedPaths
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        else MaterialTheme.colorScheme.surface
                                    )
                                    .combinedClickable(
                                        onClick = {
                                            if (selectionMode || selectedPaths.isNotEmpty()) {
                                                selectedPaths = if (selected) selectedPaths - entry.path else selectedPaths + entry.path
                                            } else {
                                                onOpenFile(entry.file, allFiles)
                                            }
                                        },
                                        onLongClick = { contextEntry = entry }
                                    )
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Clicking the file icon/thumbnail toggles selection!
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            selectionMode = true
                                            selectedPaths = if (selected) selectedPaths - entry.path else selectedPaths + entry.path
                                        }
                                ) {
                                    if (entry.category == FileCategory.IMAGE || entry.category == FileCategory.VIDEO) {
                                        MediaThumbnail(
                                            file = entry.file,
                                            contentUri = entry.contentUri,
                                            targetPx = 128,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    } else {
                                        FileTypeBadge(name = entry.name, isDirectory = entry.isDirectory)
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = if (entry.isDirectory) "${entry.childCount} items • ${formatDate(entry.lastModified)}"
                                        else "${formatBytes(entry.sizeBytes)} • ${formatDate(entry.lastModified)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                                } else {
                                    IconButton(onClick = { contextEntry = entry }) {
                                        Icon(Icons.Outlined.MoreVert, contentDescription = "Options")
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }

            // Fluid Bottom Multi-Select Modal Bar
            AnimatedVisibility(
                visible = selectedPaths.isNotEmpty(),
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it }),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp)),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 12.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BottomSelectAction(Icons.Outlined.Share, "Share") {
                            FileOperations.shareFiles(context, selectedFiles)
                        }
                        BottomSelectAction(Icons.Outlined.ContentCopy, "Copy") {
                            onCopy(selectedFiles, ClipboardMode.COPY)
                            selectionMode = false
                            selectedPaths = emptySet()
                        }
                        BottomSelectAction(Icons.Outlined.ContentCut, "Move") {
                            onCopy(selectedFiles, ClipboardMode.CUT)
                            selectionMode = false
                            selectedPaths = emptySet()
                        }
                        BottomSelectAction(Icons.Outlined.Archive, "Compress") {
                            onCompress(selectedFiles)
                            selectionMode = false
                            selectedPaths = emptySet()
                        }
                        BottomSelectAction(
                            icon = Icons.Outlined.DeleteOutline,
                            label = "Delete",
                            tint = MaterialTheme.colorScheme.error
                        ) {
                            confirmDeleteFiles = selectedFiles
                        }
                    }
                }
            }
        }
    }

    // Long-press / 3-dot Context Options Bottom Sheet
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
                        Text(item.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = if (item.isDirectory) "${item.childCount} items" else formatBytes(item.sizeBytes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (isArchive) {
                    CatSheetRow(Icons.Outlined.Unarchive, "Extract Here") {
                        contextEntry = null
                        onExtractHere(item.file)
                    }
                    CatSheetRow(Icons.Outlined.FolderOpen, "Extract to Folder") {
                        contextEntry = null
                        onExtractToFolder(item.file)
                    }
                } else {
                    CatSheetRow(Icons.Outlined.Archive, "Compress") {
                        contextEntry = null
                        onCompress(listOf(item.file))
                    }
                }
                CatSheetRow(Icons.Outlined.Share, "Share") {
                    contextEntry = null
                    FileOperations.shareFiles(context, listOf(item.file))
                }
                CatSheetRow(Icons.Outlined.DriveFileRenameOutline, "Rename") {
                    contextEntry = null
                    renameTarget = item.file
                }
                CatSheetRow(Icons.Outlined.FileCopy, "Duplicate") {
                    contextEntry = null
                    onDuplicate(item.file)
                }
                CatSheetRow(Icons.Outlined.ContentCut, "Move") {
                    contextEntry = null
                    onCopy(listOf(item.file), ClipboardMode.CUT)
                }
                CatSheetRow(Icons.Outlined.ContentCopy, "Copy") {
                    contextEntry = null
                    onCopy(listOf(item.file), ClipboardMode.COPY)
                }
                CatSheetRow(Icons.Outlined.StarOutline, "Toggle Favorite") {
                    contextEntry = null
                    onFavorite(item.file)
                }
                CatSheetRow(Icons.Outlined.Info, "Information & Checksums") {
                    contextEntry = null
                    infoTarget = item
                }
                CatSheetRow(
                    icon = Icons.Outlined.DeleteOutline,
                    label = "Delete",
                    tint = MaterialTheme.colorScheme.error
                ) {
                    contextEntry = null
                    confirmDeleteFiles = listOf(item.file)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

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

    infoTarget?.let { item ->
        var checksums by remember(item) { mutableStateOf<ToolsEngine.FileChecksums?>(null) }
        LaunchedEffect(item) {
            checksums = ToolsEngine.computeChecksums(item.file)
        }
        AlertDialog(
            onDismissRequest = { infoTarget = null },
            title = { Text("Information") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Name: ${item.name}", style = MaterialTheme.typography.bodyMedium)
                    Text("Path: ${item.path}", style = MaterialTheme.typography.bodySmall)
                    Text("Size: ${formatBytes(item.sizeBytes)} (${item.sizeBytes} bytes)", style = MaterialTheme.typography.bodyMedium)
                    Text("Modified: ${formatDate(item.lastModified)}", style = MaterialTheme.typography.bodyMedium)
                    checksums?.let { cs ->
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text("CRC32: ${cs.crc32}", style = MaterialTheme.typography.labelSmall)
                        Text("MD5: ${cs.md5}", style = MaterialTheme.typography.labelSmall)
                        Text("SHA-1: ${cs.sha1}", style = MaterialTheme.typography.labelSmall)
                        Text("SHA-256: ${cs.sha256}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { infoTarget = null }) { Text("Close") }
            }
        )
    }

    confirmDeleteFiles?.let { files ->
        AlertDialog(
            onDismissRequest = { confirmDeleteFiles = null },
            title = { Text("Move ${files.size} item(s) to Recycle Bin?") },
            text = { Text("You can restore deleted items anytime from the Recycle Bin.") },
            confirmButton = {
                Button(onClick = {
                    val toDelete = files
                    confirmDeleteFiles = null
                    selectionMode = false
                    selectedPaths = emptySet()
                    onDelete(toDelete)
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteFiles = null }) { Text("Cancel") }
            }
        )
    }
}

private fun categoryLabel(category: FileCategory?): String = when (category) {
    null -> "All"
    FileCategory.IMAGE -> "Photos"
    FileCategory.VIDEO -> "Videos"
    FileCategory.AUDIO -> "Music"
    FileCategory.DOCUMENT -> "Documents"
    FileCategory.ARCHIVE -> "Archives"
    FileCategory.APK -> "Apps & APKs"
    FileCategory.FOLDER -> "Folders"
    else -> "Files"
}

@Composable
private fun CatSheetRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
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
private fun BottomSelectAction(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1)
    }
}
