package com.narotech.minmanage.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.RotateLeft
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.narotech.minmanage.ClipboardMode
import com.narotech.minmanage.R
import com.narotech.minmanage.filesystem.FileOperations
import com.narotech.minmanage.tools.ToolsEngine
import com.narotech.minmanage.ui.components.FileCategory
import com.narotech.minmanage.ui.components.classifyFile
import com.narotech.minmanage.ui.components.formatBytes
import com.narotech.minmanage.ui.components.formatDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.attribute.BasicFileAttributes

private data class FileDetailedInfo(
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val dateAddedMs: Long,
    val lastModifiedMs: Long,
    val resolution: String?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaViewerDialog(
    initialFile: File,
    playlist: List<File> = emptyList(),
    onDismiss: () -> Unit,
    onCopyOrMove: (List<File>, ClipboardMode) -> Unit,
    onCompress: (List<File>) -> Unit,
    onRename: (File, String) -> Unit,
    onDelete: (List<File>) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentFile by remember(initialFile) { mutableStateOf(initialFile) }
    val category = remember(currentFile) { classifyFile(currentFile.name, false) }

    var showMoreSheet by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var isEditingText by remember { mutableStateOf(false) }
    var imageVersion by remember { mutableIntStateOf(0) }
    var isVideoFullscreen by remember { mutableStateOf(false) }

    DisposableEffect(isVideoFullscreen) {
        val act = context.findActivity()
        val window = act?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (isVideoFullscreen) {
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            if (isVideoFullscreen && window != null) {
                WindowCompat.getInsetsController(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    var textContent by remember(currentFile) { mutableStateOf("") }
    LaunchedEffect(currentFile, category) {
        if (category == FileCategory.DOCUMENT || category == FileCategory.OTHER) {
            textContent = withContext(Dispatchers.IO) {
                try {
                    currentFile.readText().take(200_000)
                } catch (_: Exception) {
                    ""
                }
            }
        }
    }

    val isDarkTheme = MaterialTheme.colorScheme.background.red < 0.2f
    val plainBgColor = if (isDarkTheme) Color.Black else Color.White
    val fgColor = if (isDarkTheme) Color.White else Color.Black

    val mediaItems = remember(initialFile, playlist, category) {
        val sameCat = playlist.filter { classifyFile(it.name, false) == category }
        if (sameCat.any { it.absolutePath == initialFile.absolutePath }) sameCat
        else listOf(initialFile)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(plainBgColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (isVideoFullscreen) Modifier else Modifier.statusBarsPadding().navigationBarsPadding())
        ) {
                // Top Bar (hidden during video fullscreen)
                if (!isVideoFullscreen) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close", tint = fgColor)
                        }
                        Text(
                            text = currentFile.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isEditingText) {
                            IconButton(onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        try {
                                            currentFile.writeText(textContent)
                                            true
                                        } catch (_: Exception) {
                                            false
                                        }
                                    }
                                    onShowToast(if (ok) "Saved ${currentFile.name}" else "Save failed")
                                    isEditingText = false
                                }
                            }) {
                                Icon(Icons.Outlined.Save, contentDescription = "Save", tint = fgColor)
                            }
                        }
                        IconButton(onClick = { showMoreSheet = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "More", tint = fgColor)
                        }
                    }
                }

                // Main Content Area with fluid HorizontalPager for Photos & Videos
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    when (category) {
                        FileCategory.IMAGE, FileCategory.VIDEO -> {
                            val startIdx = remember(initialFile, mediaItems) {
                                mediaItems.indexOfFirst { it.absolutePath == initialFile.absolutePath }.coerceAtLeast(0)
                            }
                            val pagerState = rememberPagerState(
                                initialPage = startIdx,
                                pageCount = { mediaItems.size }
                            )
                            LaunchedEffect(pagerState.currentPage, mediaItems) {
                                mediaItems.getOrNull(pagerState.currentPage)?.let { currentFile = it }
                            }
                            HorizontalPager(
                                state = pagerState,
                                beyondViewportPageCount = 1,
                                userScrollEnabled = !isVideoFullscreen,
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                val itemFile = mediaItems[page]
                                val itemCat = classifyFile(itemFile.name, false)
                                if (itemCat == FileCategory.IMAGE) {
                                    ZoomableImageContent(itemFile, imageVersion)
                                } else {
                                    VideoPlayerContent(
                                        file = itemFile,
                                        isFullscreen = isVideoFullscreen,
                                        onToggleFullscreen = { isVideoFullscreen = !isVideoFullscreen },
                                        onShowToast = onShowToast
                                    )
                                }
                            }
                        }
                        FileCategory.AUDIO -> MusicPlayerContent(
                            file = currentFile,
                            playlist = playlist.filter { classifyFile(it.name, false) == FileCategory.AUDIO },
                            onSelectTrack = { currentFile = it }
                        )
                        FileCategory.PDF -> PdfViewerContent(currentFile)
                        else -> TextEditorContent(
                            text = textContent,
                            isEditing = isEditingText,
                            onTextChange = { textContent = it }
                        )
                    }
                }

                // Fluid Theme-Matching Bottom Action Modal Bar (hidden during video fullscreen)
                if (!isVideoFullscreen) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp)),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 10.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp, horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ViewerBottomAction(
                                icon = Icons.Outlined.Share,
                                label = "Share",
                                tint = fgColor,
                                onClick = { FileOperations.shareFiles(context, listOf(currentFile)) }
                            )
                            ViewerBottomAction(
                                icon = Icons.Outlined.Edit,
                                label = if (isEditingText) "Done" else "Edit",
                                tint = fgColor,
                                onClick = {
                                    if (category == FileCategory.DOCUMENT || category == FileCategory.OTHER) {
                                        isEditingText = !isEditingText
                                    } else {
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", currentFile)
                                        val editIntent = Intent(Intent.ACTION_EDIT).apply {
                                            setDataAndType(uri, FileOperations.getMimeType(currentFile))
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                                        }
                                        try {
                                            context.startActivity(Intent.createChooser(editIntent, "Edit ${currentFile.name}"))
                                        } catch (_: Exception) {
                                            onShowToast("No external editor found")
                                        }
                                    }
                                }
                            )
                            ViewerBottomAction(
                                icon = Icons.Outlined.DeleteOutline,
                                label = "Delete",
                                tint = MaterialTheme.colorScheme.error,
                                onClick = { confirmDelete = true }
                            )
                            ViewerBottomAction(
                                icon = Icons.Outlined.MoreVert,
                                label = "More",
                                tint = fgColor,
                                onClick = { showMoreSheet = true }
                            )
                        }
                    }
                }
            }
    }

    // Theme-matching fluid Bottom Sheet for 3-dot Actions
    if (showMoreSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = currentFile.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(4.dp))

                BottomSheetMenuItem(Icons.Outlined.Info, "Information") {
                    showMoreSheet = false
                    showInfoDialog = true
                }
                BottomSheetMenuItem(Icons.Outlined.Archive, "Compress") {
                    showMoreSheet = false
                    onDismiss()
                    onCompress(listOf(currentFile))
                }
                if (category == FileCategory.IMAGE) {
                    BottomSheetMenuItem(Icons.Outlined.CenterFocusStrong, "Google Lens") {
                        showMoreSheet = false
                        launchGoogleLens(context, currentFile, onShowToast)
                    }
                    BottomSheetMenuItem(Icons.AutoMirrored.Outlined.RotateRight, "Rotate Right 90°") {
                        showMoreSheet = false
                        scope.launch {
                            val ok = transformImageFile(currentFile, rotateDeg = 90f)
                            if (ok) { imageVersion++; onShowToast("Rotated right") }
                            else onShowToast("Could not rotate image")
                        }
                    }
                    BottomSheetMenuItem(Icons.AutoMirrored.Outlined.RotateLeft, "Rotate Left 90°") {
                        showMoreSheet = false
                        scope.launch {
                            val ok = transformImageFile(currentFile, rotateDeg = -90f)
                            if (ok) { imageVersion++; onShowToast("Rotated left") }
                            else onShowToast("Could not rotate image")
                        }
                    }
                    BottomSheetMenuItem(Icons.Outlined.Flip, "Flip Horizontal") {
                        showMoreSheet = false
                        scope.launch {
                            val ok = transformImageFile(currentFile, flipH = true)
                            if (ok) { imageVersion++; onShowToast("Flipped horizontally") }
                            else onShowToast("Could not flip image")
                        }
                    }
                }
                BottomSheetMenuItem(Icons.Outlined.ContentCut, "Move") {
                    showMoreSheet = false
                    onCopyOrMove(listOf(currentFile), ClipboardMode.CUT)
                    onDismiss()
                }
                BottomSheetMenuItem(Icons.Outlined.ContentCopy, "Copy") {
                    showMoreSheet = false
                    onCopyOrMove(listOf(currentFile), ClipboardMode.COPY)
                    onDismiss()
                }
                BottomSheetMenuItem(Icons.Outlined.FileCopy, "Duplicate") {
                    showMoreSheet = false
                    scope.launch {
                        val ok = duplicateFile(currentFile)
                        onShowToast(if (ok) "Duplicated ${currentFile.name}" else "Duplicate failed")
                    }
                }
                BottomSheetMenuItem(Icons.Outlined.DriveFileRenameOutline, "Rename") {
                    showMoreSheet = false
                    showRenameDialog = true
                }
                BottomSheetMenuItem(Icons.Outlined.Print, "Print") {
                    showMoreSheet = false
                    printFile(context, currentFile, category, textContent, onShowToast)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showInfoDialog) {
        val info = remember(currentFile, imageVersion) { readDetailedInfo(currentFile, category) }
        var checksums by remember(currentFile, imageVersion) { mutableStateOf<ToolsEngine.FileChecksums?>(null) }
        LaunchedEffect(currentFile, imageVersion) {
            checksums = ToolsEngine.computeChecksums(currentFile)
        }
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = { Text("File Information") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("File name: ${info.name}", style = MaterialTheme.typography.bodyMedium)
                    Text("File path: ${info.path}", style = MaterialTheme.typography.bodySmall)
                    Text("File size: ${formatBytes(info.sizeBytes)} (${info.sizeBytes} bytes)", style = MaterialTheme.typography.bodyMedium)
                    Text("Date added: ${formatDate(info.dateAddedMs)}", style = MaterialTheme.typography.bodyMedium)
                    Text("Last modified: ${formatDate(info.lastModifiedMs)}", style = MaterialTheme.typography.bodyMedium)
                    if (info.resolution != null) {
                        Text("Resolution: ${info.resolution}", style = MaterialTheme.typography.bodyMedium)
                    }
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
                TextButton(onClick = { showInfoDialog = false }) { Text("Close") }
            }
        )
    }

    if (showRenameDialog) {
        TextInputDialog(
            title = "Rename",
            initialValue = currentFile.name,
            placeholder = "New name",
            confirmLabel = "Rename",
            onConfirm = { newName ->
                showRenameDialog = false
                onRename(currentFile, newName)
                val target = File(currentFile.parentFile, newName.trim())
                if (target.exists()) currentFile = target
            },
            onDismiss = { showRenameDialog = false }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${currentFile.name}?") },
            text = { Text("This file will be moved to MinManage Recycle Bin so you can restore it later.") },
            confirmButton = {
                Button(onClick = {
                    confirmDelete = false
                    onDelete(listOf(currentFile))
                    onDismiss()
                }) { Text("Move to Bin") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BottomSheetMenuItem(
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
private fun ViewerBottomAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = tint)
    }
}

@Composable
private fun ZoomableImageContent(file: File, versionKey: Int) {
    var scale by remember(file, versionKey) { mutableFloatStateOf(1f) }
    var offset by remember(file, versionKey) { mutableStateOf(Offset.Zero) }
    var decodedBitmap by remember(file, versionKey) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(file, versionKey) {
        decodedBitmap = withContext(Dispatchers.IO) {
            try {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, opts)
                var sample = 1
                while (opts.outWidth / sample > 2048 || opts.outHeight / sample > 2048) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
            } catch (_: Exception) {
                null
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(file, versionKey) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()
                        val isMultiTouch = event.changes.count { it.pressed } > 1
                        if (isMultiTouch || scale > 1.02f) {
                            scale = (scale * zoomChange).coerceIn(1f, 5f)
                            if (scale > 1.02f) {
                                offset += panChange
                            } else {
                                offset = Offset.Zero
                            }
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val bmp = decodedBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = file.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )
        } else {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(file)
                    .size(1440)
                    .build(),
                contentDescription = file.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun VideoPlayerContent(
    file: File,
    isFullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(true) }
    var isLooping by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var hudLabel by remember { mutableStateOf<String?>(null) }

    val videoUri = remember(file) {
        try {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (_: Exception) {
            Uri.fromFile(file)
        }
    }

    LaunchedEffect(hudLabel) {
        if (hudLabel != null) {
            delay(1100L)
            hudLabel = null
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(isPlaying, videoViewRef) {
        while (true) {
            videoViewRef?.let { vv ->
                try {
                    if (vv.duration > 0) durationMs = vv.duration.toLong()
                    positionMs = vv.currentPosition.toLong()
                    isPlaying = vv.isPlaying
                } catch (_: Exception) {
                }
            }
            delay(350L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(file) {
                detectTapGestures(
                    onTap = { controlsVisible = !controlsVisible },
                    onDoubleTap = { offset ->
                        val third = size.width / 3f
                        when {
                            offset.x < third -> {
                                videoViewRef?.let { vv ->
                                    val target = (vv.currentPosition - 10_000).coerceAtLeast(0)
                                    vv.seekTo(target)
                                    positionMs = target.toLong()
                                }
                                hudLabel = "« 10s"
                            }
                            offset.x > third * 2 -> {
                                videoViewRef?.let { vv ->
                                    val maxDur = if (durationMs > 0) durationMs.toInt() else Int.MAX_VALUE
                                    val target = (vv.currentPosition + 10_000).coerceAtMost(maxDur)
                                    vv.seekTo(target)
                                    positionMs = target.toLong()
                                }
                                hudLabel = "10s »"
                            }
                            else -> {
                                videoViewRef?.let { vv ->
                                    if (vv.isPlaying) {
                                        vv.pause()
                                        isPlaying = false
                                        hudLabel = "Paused"
                                    } else {
                                        vv.start()
                                        isPlaying = true
                                        hudLabel = "Playing"
                                    }
                                }
                            }
                        }
                    }
                )
            }
            .pointerInput(file) {
                var startX = 0f
                var brightness = activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.5f
                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                var currentVolFloat = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()

                detectVerticalDragGestures(
                    onDragStart = { pos ->
                        startX = pos.x
                        brightness = activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.5f
                        currentVolFloat = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()
                    },
                    onVerticalDrag = { _, dragAmount ->
                        val deltaFraction = -dragAmount / (size.height * 0.7f).coerceAtLeast(200f)
                        if (startX < size.width / 2f) {
                            brightness = (brightness + deltaFraction).coerceIn(0.05f, 1f)
                            activity?.window?.let { win ->
                                val lp = win.attributes
                                lp.screenBrightness = brightness
                                win.attributes = lp
                            }
                            hudLabel = "Brightness ${(brightness * 100).toInt()}%"
                        } else {
                            currentVolFloat = (currentVolFloat + deltaFraction * maxVol).coerceIn(0f, maxVol.toFloat())
                            val targetVol = currentVolFloat.toInt()
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                            hudLabel = "Volume ${((targetVol * 100) / maxVol)}%"
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    setVideoURI(videoUri)
                    setOnPreparedListener { mp ->
                        mediaPlayerRef = mp
                        mp.isLooping = isLooping
                        durationMs = mp.duration.toLong()
                        requestFocus()
                        start()
                        isPlaying = true
                    }
                    setOnErrorListener { _, _, _ ->
                        onShowToast("Unable to play video with built-in player")
                        true
                    }
                    videoViewRef = this
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        hudLabel?.let { label ->
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.72f),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(
                    text = label,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }

        if (controlsVisible) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                if (durationMs > 0) {
                    Slider(
                        value = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f),
                        onValueChange = { frac ->
                            val target = (frac * durationMs).toInt()
                            videoViewRef?.seekTo(target)
                            positionMs = target.toLong()
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(formatMs(positionMs), color = Color.White, style = MaterialTheme.typography.labelSmall)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(onClick = {
                            isLooping = !isLooping
                            try { mediaPlayerRef?.isLooping = isLooping } catch (_: Exception) {}
                            hudLabel = if (isLooping) "Loop On" else "Loop Off"
                        }) {
                            Icon(
                                if (isLooping) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat,
                                contentDescription = "Loop",
                                tint = if (isLooping) MaterialTheme.colorScheme.primary else Color.White
                            )
                        }
                        IconButton(onClick = {
                            videoViewRef?.let { vv ->
                                val target = (vv.currentPosition - 10_000).coerceAtLeast(0)
                                vv.seekTo(target)
                                positionMs = target.toLong()
                            }
                            hudLabel = "« 10s"
                        }) {
                            Icon(Icons.Outlined.Replay10, contentDescription = "Back 10s", tint = Color.White)
                        }
                        IconButton(onClick = {
                            videoViewRef?.let { vv ->
                                if (vv.isPlaying) {
                                    vv.pause()
                                    isPlaying = false
                                } else {
                                    vv.start()
                                    isPlaying = true
                                }
                            }
                        }) {
                            Icon(
                                if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        IconButton(onClick = {
                            videoViewRef?.let { vv ->
                                val maxDur = if (durationMs > 0) durationMs.toInt() else Int.MAX_VALUE
                                val target = (vv.currentPosition + 10_000).coerceAtMost(maxDur)
                                vv.seekTo(target)
                                positionMs = target.toLong()
                            }
                            hudLabel = "10s »"
                        }) {
                            Icon(Icons.Outlined.Forward10, contentDescription = "Skip 10s", tint = Color.White)
                        }
                        IconButton(onClick = {
                            isLandscape = !isLandscape
                            activity?.requestedOrientation = if (isLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            }
                        }) {
                            Icon(
                                Icons.Outlined.ScreenRotation,
                                contentDescription = "Rotate",
                                tint = if (isLandscape) MaterialTheme.colorScheme.primary else Color.White
                            )
                        }
                        IconButton(onClick = onToggleFullscreen) {
                            Icon(
                                if (isFullscreen) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen,
                                contentDescription = "Fullscreen",
                                tint = if (isFullscreen) MaterialTheme.colorScheme.primary else Color.White
                            )
                        }
                    }
                    Text(formatMs(durationMs), color = Color.White, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun MusicPlayerContent(
    file: File,
    playlist: List<File>,
    onSelectTrack: (File) -> Unit
) {
    val player = remember { MediaPlayer() }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var shuffleEnabled by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableIntStateOf(0) } // 0=Off, 1=All, 2=One

    val currentIdx = playlist.indexOfFirst { it.absolutePath == file.absolutePath }

    fun playNext() {
        if (playlist.isEmpty()) return
        if (repeatMode == 2) {
            player.seekTo(0)
            player.start()
            return
        }
        val next = if (shuffleEnabled && playlist.size > 1) {
            playlist.filter { it.absolutePath != file.absolutePath }.random()
        } else if (currentIdx in 0 until playlist.lastIndex) {
            playlist[currentIdx + 1]
        } else if (repeatMode == 1) {
            playlist.first()
        } else {
            null
        }
        if (next != null) onSelectTrack(next) else isPlaying = false
    }

    DisposableEffect(file) {
        try {
            player.reset()
            player.setDataSource(file.absolutePath)
            player.prepare()
            durationMs = player.duration.toLong().coerceAtLeast(1L)
            player.setOnCompletionListener { playNext() }
            player.start()
            isPlaying = true
        } catch (_: Exception) {
        }
        onDispose {
            try {
                if (player.isPlaying) player.stop()
            } catch (_: Exception) {
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                player.release()
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(file, isPlaying) {
        while (true) {
            try {
                if (player.isPlaying) {
                    positionMs = player.currentPosition.toLong()
                }
            } catch (_: Exception) {
            }
            delay(350L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.music_art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(180.dp)
                .clip(RoundedCornerShape(32.dp))
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = file.nameWithoutExtension,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = formatBytes(file.length()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        Slider(
            value = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
            onValueChange = { frac ->
                val target = (frac * durationMs).toInt()
                player.seekTo(target)
                positionMs = target.toLong()
            }
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatMs(positionMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(formatMs(durationMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            IconButton(onClick = { shuffleEnabled = !shuffleEnabled }) {
                Icon(
                    Icons.Outlined.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { if (currentIdx > 0) onSelectTrack(playlist[currentIdx - 1]) },
                enabled = currentIdx > 0
            ) {
                Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(32.dp))
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            ) {
                IconButton(onClick = {
                    if (player.isPlaying) {
                        player.pause()
                        isPlaying = false
                    } else {
                        player.start()
                        isPlaying = true
                    }
                }) {
                    Icon(
                        if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            IconButton(
                onClick = { playNext() },
                enabled = playlist.size > 1 || repeatMode != 0
            ) {
                Icon(Icons.Outlined.SkipNext, contentDescription = "Next", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(32.dp))
            }
            IconButton(onClick = { repeatMode = (repeatMode + 1) % 3 }) {
                Icon(
                    if (repeatMode == 2) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat,
                    contentDescription = "Repeat",
                    tint = if (repeatMode != 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PdfViewerContent(file: File) {
    var pages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    DisposableEffect(file) {
        val rendered = mutableListOf<Bitmap>()
        try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = minOf(renderer.pageCount, 20)
                    for (i in 0 until count) {
                        renderer.openPage(i).use { page ->
                            val bmp = Bitmap.createBitmap(
                                (page.width * 2).coerceAtLeast(1),
                                (page.height * 2).coerceAtLeast(1),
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
        onDispose { rendered.forEach { it.recycle() } }
    }

    if (pages.isEmpty()) {
        Text("Unable to render PDF preview.", modifier = Modifier.padding(16.dp))
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(pages) { index, bmp ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Page ${index + 1}",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Text(
                        text = "Page ${index + 1} / ${pages.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TextEditorContent(
    text: String,
    isEditing: Boolean,
    onTextChange: (String) -> Unit
) {
    OutlinedTextField(
        value = text,
        onValueChange = { if (isEditing) onTextChange(it) },
        readOnly = !isEditing,
        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    )
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0L)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return "%d:%02d".format(mins, secs)
}

private fun readDetailedInfo(file: File, category: FileCategory): FileDetailedInfo {
    var added = file.lastModified()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        try {
            val attrs = Files.readAttributes(file.toPath(), BasicFileAttributes::class.java)
            added = attrs.creationTime().toMillis()
        } catch (_: Exception) {
        }
    }
    var resolution: String? = null
    if (category == FileCategory.IMAGE) {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        if (opts.outWidth > 0 && opts.outHeight > 0) {
            resolution = "${opts.outWidth} × ${opts.outHeight}"
        }
    } else if (category == FileCategory.VIDEO) {
        val mmr = MediaMetadataRetriever()
        try {
            mmr.setDataSource(file.absolutePath)
            val w = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            val h = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            if (w != null && h != null) resolution = "$w × $h"
        } catch (_: Exception) {
        } finally {
            try { mmr.release() } catch (_: Exception) {}
        }
    }
    return FileDetailedInfo(
        name = file.name,
        path = file.absolutePath,
        sizeBytes = file.length(),
        dateAddedMs = added,
        lastModifiedMs = file.lastModified(),
        resolution = resolution
    )
}

private suspend fun transformImageFile(
    file: File,
    rotateDeg: Float = 0f,
    flipH: Boolean = false
): Boolean = withContext(Dispatchers.IO) {
    try {
        val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return@withContext false
        val matrix = Matrix().apply {
            if (rotateDeg != 0f) postRotate(rotateDeg)
            if (flipH) postScale(-1f, 1f, bmp.width / 2f, bmp.height / 2f)
        }
        val transformed = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
        val fmt = if (file.extension.equals("png", true)) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        FileOutputStream(file).use { out ->
            transformed.compress(fmt, 95, out)
        }
        if (transformed != bmp) transformed.recycle()
        bmp.recycle()
        true
    } catch (_: Exception) {
        false
    }
}

private suspend fun duplicateFile(file: File): Boolean = withContext(Dispatchers.IO) {
    try {
        val parent = file.parentFile ?: return@withContext false
        val base = file.nameWithoutExtension
        val ext = if (file.extension.isEmpty()) "" else ".${file.extension}"
        var idx = 1
        var target = File(parent, "$base (copy)$ext")
        while (target.exists()) {
            idx++
            target = File(parent, "$base (copy $idx)$ext")
        }
        file.copyTo(target, overwrite = false)
        true
    } catch (_: Exception) {
        false
    }
}

private fun launchGoogleLens(context: Context, file: File, onShowToast: (String) -> Unit) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val lensIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            setPackage("com.google.android.googlequicksearchbox")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(lensIntent)
    } catch (_: Exception) {
        try {
            val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://lens.google.com/")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(web)
        } catch (_: Exception) {
            onShowToast("Google Lens is not installed")
        }
    }
}

private fun printFile(
    context: Context,
    file: File,
    category: FileCategory,
    textContent: String,
    onShowToast: (String) -> Unit
) {
    try {
        val pm = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val wv = WebView(context)
        wv.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val adapter = wv.createPrintDocumentAdapter(file.name)
                pm.print(file.name, adapter, PrintAttributes.Builder().build())
            }
        }
        if (category == FileCategory.IMAGE) {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            wv.settings.allowFileAccess = true
            wv.loadDataWithBaseURL(
                null,
                "<html><body style='margin:0;text-align:center;'><img src='$uri' style='max-width:100%;max-height:100vh;'/></body></html>",
                "text/html",
                "UTF-8",
                null
            )
        } else {
            val escaped = android.text.Html.escapeHtml(textContent.ifBlank { "File: ${file.name}\nPath: ${file.absolutePath}" })
            wv.loadDataWithBaseURL(null, "<pre style='font-family:monospace;white-space:pre-wrap;'>$escaped</pre>", "text/html", "UTF-8", null)
        }
    } catch (_: Exception) {
        onShowToast("Unable to start print job")
    }
}
