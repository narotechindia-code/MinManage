package com.narotech.minmanage.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.narotech.minmanage.filesystem.CategorySummary
import com.narotech.minmanage.filesystem.StorageVolumeInfo
import com.narotech.minmanage.ui.components.FileTypeBadge
import com.narotech.minmanage.ui.components.formatBytes
import com.narotech.minmanage.ui.theme.MinManageColors
import java.io.File

private data class StorageSlice(
    val label: String,
    val bytes: Long,
    val color: Color
)

@Composable
fun StorageScreen(
    volumes: List<StorageVolumeInfo>,
    categories: CategorySummary,
    largeFiles: List<File>,
    recycleBinBytes: Long,
    onScanLargeFiles: () -> Unit,
    onOpenFile: (File) -> Unit,
    onOpenRecycleBin: () -> Unit
) {
    LaunchedEffect(Unit) {
        onScanLargeFiles()
    }

    val primary = volumes.firstOrNull()
    val totalBytes = primary?.totalBytes ?: 1L
    val usedBytes = primary?.usedBytes ?: 0L
    val knownMediaBytes = categories.photosBytes + categories.videosBytes +
        categories.musicBytes + categories.docsBytes +
        categories.archivesBytes + categories.apksBytes
    val otherBytes = (usedBytes - knownMediaBytes).coerceAtLeast(0L)

    val slices = listOf(
        StorageSlice("Apps & APKs", categories.apksBytes, MinManageColors.CategoryApk),
        StorageSlice("Videos", categories.videosBytes, MinManageColors.CategoryVideo),
        StorageSlice("Photos", categories.photosBytes, MinManageColors.CategoryPhoto),
        StorageSlice("Music", categories.musicBytes, MinManageColors.CategoryMusic),
        StorageSlice("Documents", categories.docsBytes, MinManageColors.CategoryDoc),
        StorageSlice("Archives", categories.archivesBytes, MinManageColors.CategoryArchive),
        StorageSlice("Other & System", otherBytes, MinManageColors.CategoryOther)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Storage",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Donut Chart Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(180.dp)) {
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        Canvas(modifier = Modifier.size(164.dp)) {
                            val stroke = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Butt)
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = stroke
                            )
                            var startAngle = -90f
                            val denom = usedBytes.coerceAtLeast(1L).toFloat()
                            val totalSweep = ((usedBytes.toFloat() / totalBytes.toFloat()) * 360f).coerceIn(0f, 360f)
                            slices.forEach { slice ->
                                if (slice.bytes > 0L) {
                                    val sweep = (slice.bytes / denom) * totalSweep
                                    drawArc(
                                        color = slice.color,
                                        startAngle = startAngle,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        style = stroke
                                    )
                                    startAngle += sweep
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formatBytes(usedBytes),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Used of ${formatBytes(totalBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    slices.forEach { slice ->
                        val pct = if (totalBytes > 0) ((slice.bytes * 100.0) / totalBytes).toInt() else 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(slice.color)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = slice.label,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatBytes(slice.bytes),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(36.dp)
                            )
                        }
                    }
                }
            }
        }

        // Cleanup Suggestions
        if (recycleBinBytes > 0L) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Cleanup Suggestion", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Recycle Bin is holding ${formatBytes(recycleBinBytes)} of deleted items.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(onClick = onOpenRecycleBin) {
                            Text("Review")
                        }
                    }
                }
            }
        }

        // Large Files
        item {
            Text(
                text = "Large Files (>20 MB)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (largeFiles.isEmpty()) {
            item {
                Text(
                    text = "No files larger than 20 MB found in accessible storage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(largeFiles, key = { it.absolutePath }) { file ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenFile(file) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FileTypeBadge(name = file.name, isDirectory = false)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = file.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = file.parent ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = formatBytes(file.length()),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
