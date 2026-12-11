package com.narotech.minmanage.ui.screens

import android.content.ClipData
import android.view.View
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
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
    var selectedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }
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

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (selectedPaths.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { selectedPaths = emptySet() }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear")
                        }
                        Text("${selectedPaths.size} selected", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { selectedPaths = items.map { it.path }.toSet() }) {
                            Icon(Icons.Outlined.SelectAll, contentDescription = "Select All")
                        }
                        IconButton(onClick = { FileOperations.shareFiles(context, selectedFiles) }) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share")
                        }
                        IconButton(onClick = {
                            onCopy(selectedFiles, ClipboardMode.COPY)
                            selectedPaths = emptySet()
                        }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy")
                        }
                        IconButton(onClick = {
                            onCopy(selectedFiles, ClipboardMode.CUT)
                            selectedPaths = emptySet()
                        }) {
                            Icon(Icons.Outlined.ContentCut, contentDescription = "Move")
                        }
                        IconButton(onClick = {
                            onCompress(selectedFiles)
                            selectedPaths = emptySet()
                        }) {
                            Icon(Icons.Outlined.Archive, contentDescription = "Compress")
                        }
                        IconButton(onClick = {
                            onDelete(selectedFiles)
                            selectedPaths = emptySet()
                        }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete")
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
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { selectedPaths = items.map { it.path }.toSet() }) {
                            Icon(Icons.Outlined.SelectAll, contentDescription = "Multi-select")
                        }
                        IconButton(onClick = onToggleGrid) {
                            Icon(
                                if (isGrid) Icons.Outlined.ViewList else Icons.Outlined.GridView,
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
                        contentPadding = PaddingValues(12.dp),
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
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .dragAndDropSource {
                                        detectTapGestures(
                                            onLongPress = {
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
                                            },
                                            onTap = {
                                                if (selectedPaths.isNotEmpty()) {
                                                    selectedPaths = if (selected) selectedPaths - entry.path else selectedPaths + entry.path
                                                } else {
                                                    onOpenFile(entry.file, allFiles)
                                                }
                                            }
                                        )
                                    }
                            ) {
                                if (entry.category == FileCategory.IMAGE || entry.category == FileCategory.VIDEO) {
                                    AsyncImage(
                                        model = entry.file,
                                        contentDescription = entry.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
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
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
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
                                            if (selectedPaths.isNotEmpty()) {
                                                selectedPaths = if (selected) selectedPaths - entry.path else selectedPaths + entry.path
                                            } else {
                                                onOpenFile(entry.file, allFiles)
                                            }
                                        },
                                        onLongClick = {
                                            selectedPaths = if (selected) selectedPaths - entry.path else selectedPaths + entry.path
                                        }
                                    )
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (entry.category == FileCategory.IMAGE || entry.category == FileCategory.VIDEO) {
                                    AsyncImage(
                                        model = entry.file,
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
        }
    }
}
