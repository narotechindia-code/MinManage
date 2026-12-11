package com.narotech.minmanage.ui.screens

import android.content.ClipData
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.narotech.minmanage.ClipboardMode
import com.narotech.minmanage.filesystem.FileEntry
import com.narotech.minmanage.filesystem.FileOperations
import com.narotech.minmanage.ui.components.EmptyStateView
import com.narotech.minmanage.ui.components.FileCategory
import com.narotech.minmanage.ui.components.FileTypeBadge
import com.narotech.minmanage.ui.components.formatBytes
import com.narotech.minmanage.ui.components.formatDate
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CategoryBrowserDialog(
    category: FileCategory,
    items: List<FileEntry>,
    isLoading: Boolean,
    isGrid: Boolean,
    onToggleGrid: () -> Unit,
    onOpenFile: (File, List<File>) -> Unit,
    onCopy: (List<File>, ClipboardMode) -> Unit,
    onCompress: (List<File>) -> Unit,
    onDelete: (List<File>) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var selectionMode by remember { mutableStateOf(false) }
    var selectedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmDeleteFiles by remember { mutableStateOf<List<File>?>(null) }

    val selectedFiles = remember(selectedPaths, items) {
        items.filter { it.path in selectedPaths }.map { it.file }
    }
    val allFiles = remember(items) { items.map { it.file } }

    val title = when (category) {
        FileCategory.IMAGE -> "Photos"
        FileCategory.VIDEO -> "Videos"
        FileCategory.AUDIO -> "Music"
        FileCategory.DOCUMENT -> "Documents"
        FileCategory.ARCHIVE -> "Archives"
        FileCategory.APK -> "Apps & APKs"
        else -> "Files"
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Clean Top Bar (never wraps or crams 6 icons!)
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
                                selectedPaths = if (selectedPaths.size == items.size) {
                                    emptySet()
                                } else {
                                    items.map { it.path }.toSet()
                                }
                            }) {
                                Text(
                                    if (selectedPaths.size == items.size && items.isNotEmpty()) "Deselect All"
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
                            Text(
                                text = "$title (${items.size})",
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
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

                    if (isLoading) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    if (items.isEmpty() && !isLoading) {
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
                            items(items, key = { it.path }) { entry ->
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
                                        .dragAndDropSource {
                                            detectTapGestures(
                                                onLongPress = {
                                                    if (!selectionMode && selectedPaths.isEmpty()) {
                                                        selectionMode = true
                                                        selectedPaths = setOf(entry.path)
                                                    } else {
                                                        val uri = FileProvider.getUriForFile(
                                                            context,
                                                            "${context.packageName}.fileprovider",
                                                            entry.file
                                                        )
                                                        startTransfer(
                                                            DragAndDropTransferData(
                                                                clipData = ClipData.newUri(context.contentResolver, entry.name, uri),
                                                                flags = View.DRAG_FLAG_GLOBAL or View.DRAG_FLAG_GLOBAL_URI_READ
                                                            )
                                                        )
                                                    }
                                                },
                                                onTap = {
                                                    if (selectionMode || selectedPaths.isNotEmpty()) {
                                                        selectedPaths = if (selected) selectedPaths - entry.path else selectedPaths + entry.path
                                                    } else {
                                                        onOpenFile(entry.file, allFiles)
                                                    }
                                                }
                                            )
                                        }
                                ) {
                                    if (entry.category == FileCategory.IMAGE || entry.category == FileCategory.VIDEO) {
                                        val thumbReq = remember(entry.path) {
                                            ImageRequest.Builder(context)
                                                .data(entry.file)
                                                .size(240)
                                                .crossfade(false)
                                                .build()
                                        }
                                        AsyncImage(
                                            model = thumbReq,
                                            contentDescription = entry.name,
                                            contentScale = ContentScale.Crop,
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
                                            FileTypeBadge(name = entry.name, isDirectory = false, boxSize = 44.dp)
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = entry.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (selected) {
                                        Icon(
                                            Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(22.dp)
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
                            items(items, key = { it.path }) { entry ->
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
                                            onLongClick = {
                                                selectionMode = true
                                                selectedPaths = if (selected) selectedPaths - entry.path else selectedPaths + entry.path
                                            }
                                        )
                                        .padding(vertical = 10.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (entry.category == FileCategory.IMAGE || entry.category == FileCategory.VIDEO) {
                                        val thumbReq = remember(entry.path) {
                                            ImageRequest.Builder(context)
                                                .data(entry.file)
                                                .size(120)
                                                .crossfade(false)
                                                .build()
                                        }
                                        AsyncImage(
                                            model = thumbReq,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    } else {
                                        FileTypeBadge(name = entry.name, isDirectory = false)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = "${formatBytes(entry.sizeBytes)} • ${formatDate(entry.lastModified)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                                    } else {
                                        IconButton(onClick = { FileOperations.shareFiles(context, listOf(entry.file)) }) {
                                            Icon(Icons.Outlined.MoreVert, contentDescription = "Share")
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
                            .padding(12.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 12.dp,
                        tonalElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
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
