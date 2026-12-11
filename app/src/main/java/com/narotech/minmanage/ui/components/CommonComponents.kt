package com.narotech.minmanage.ui.components

import android.graphics.Bitmap
import android.net.Uri
import android.os.CancellationSignal
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.narotech.minmanage.R
import com.narotech.minmanage.filesystem.StorageHelper
import com.narotech.minmanage.ui.theme.MinManageColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

@Composable
fun MinManageLogo(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    Image(
        painter = painterResource(id = R.drawable.minmanage_logo),
        contentDescription = "MinManage Logo",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
    val value = bytes / 1024.0.pow(digitGroups.toDouble())
    return if (digitGroups == 0) {
        "$bytes B"
    } else {
        String.format(Locale.US, "%.1f %s", value, units[digitGroups])
    }
}

fun formatDate(millis: Long): String {
    if (millis <= 0L) return ""
    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    return sdf.format(Date(millis))
}

fun formatSpeed(bytesPerSec: Long): String = "${formatBytes(bytesPerSec)}/s"

fun formatEta(seconds: Long): String {
    if (seconds <= 0L) return "--"
    val mins = seconds / 60
    val secs = seconds % 60
    return if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
}

enum class FileCategory {
    FOLDER, IMAGE, VIDEO, AUDIO, PDF, DOCUMENT, ARCHIVE, APK, OTHER
}

fun classifyFile(name: String, isDirectory: Boolean): FileCategory {
    if (isDirectory) return FileCategory.FOLDER
    val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    return when (ext) {
        "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif" -> FileCategory.IMAGE
        "mp4", "mkv", "avi", "mov", "webm", "3gp", "m4v" -> FileCategory.VIDEO
        "mp3", "wav", "ogg", "flac", "aac", "m4a", "opus" -> FileCategory.AUDIO
        "pdf" -> FileCategory.PDF
        "txt", "md", "log", "json", "xml", "csv", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "rtf" -> FileCategory.DOCUMENT
        "zip", "7z", "tar", "gz", "tgz", "bz2", "tbz2", "xz", "txz", "zst", "tzst", "lz4", "rar", "jar" -> FileCategory.ARCHIVE
        "apk", "apks", "xapk" -> FileCategory.APK
        else -> FileCategory.OTHER
    }
}

fun categoryIconAndTint(category: FileCategory): Pair<ImageVector, Color> = when (category) {
    FileCategory.FOLDER -> Icons.Outlined.Folder to MinManageColors.RoyalBlue
    FileCategory.IMAGE -> Icons.Outlined.Image to MinManageColors.CategoryPhoto
    FileCategory.VIDEO -> Icons.Outlined.VideoFile to MinManageColors.CategoryVideo
    FileCategory.AUDIO -> Icons.Outlined.AudioFile to MinManageColors.CategoryMusic
    FileCategory.PDF -> Icons.Outlined.PictureAsPdf to MinManageColors.ErrorRed
    FileCategory.DOCUMENT -> Icons.Outlined.Description to MinManageColors.CategoryDoc
    FileCategory.ARCHIVE -> Icons.Outlined.Archive to MinManageColors.CategoryArchive
    FileCategory.APK -> Icons.Outlined.Android to MinManageColors.CategoryApk
    FileCategory.OTHER -> Icons.AutoMirrored.Outlined.InsertDriveFile to MinManageColors.CategoryOther
}

@Composable
fun MediaThumbnail(
    file: File,
    contentUri: Uri?,
    modifier: Modifier = Modifier,
    targetPx: Int = 240
) {
    val context = LocalContext.current
    var bitmap by remember(file.absolutePath) {
        mutableStateOf(StorageHelper.getCachedThumbnail("${file.absolutePath}_$targetPx"))
    }
    val signal = remember(file.absolutePath) { CancellationSignal() }

    DisposableEffect(file.absolutePath) {
        onDispose { signal.cancel() }
    }

    LaunchedEffect(file.absolutePath, contentUri) {
        if (bitmap == null) {
            bitmap = StorageHelper.loadMediaThumbnail(context, file, contentUri, targetPx, signal)
        }
    }

    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = file.name,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(contentUri ?: file)
                .size(targetPx)
                .build(),
            contentDescription = file.name,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

@Composable
fun FileTypeBadge(
    name: String,
    isDirectory: Boolean,
    modifier: Modifier = Modifier,
    boxSize: Dp = 42.dp
) {
    val category = classifyFile(name, isDirectory)
    val (icon, tint) = categoryIconAndTint(category)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(boxSize)
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.12f))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(boxSize * 0.56f)
        )
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.empty_folder),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(160.dp)
                .clip(RoundedCornerShape(20.dp))
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun InAppUpdateCard(
    currentVersion: String,
    newVersion: String,
    releaseSummary: String,
    onUpdateClick: () -> Unit,
    onLaterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                shape = RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MinManage Update Available",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "v$currentVersion → v$newVersion",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            if (releaseSummary.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = releaseSummary.take(180),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onLaterClick) {
                    Text("Later")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onUpdateClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text("Update")
                }
            }
        }
    }
}
