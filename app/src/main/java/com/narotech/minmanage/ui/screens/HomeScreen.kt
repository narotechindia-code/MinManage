package com.narotech.minmanage.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.narotech.minmanage.BuildConfig
import com.narotech.minmanage.filesystem.CategorySummary
import com.narotech.minmanage.filesystem.StorageVolumeInfo
import com.narotech.minmanage.ui.components.FileCategory
import com.narotech.minmanage.ui.components.InAppUpdateCard
import com.narotech.minmanage.ui.components.MinManageLogo
import com.narotech.minmanage.ui.components.formatBytes
import com.narotech.minmanage.ui.theme.MinManageColors
import com.narotech.minmanage.UpdateUiState

@Composable
fun HomeScreen(
    volumes: List<StorageVolumeInfo>,
    categories: CategorySummary,
    favoritesCount: Int,
    recentCount: Int,
    recycleBinCount: Int,
    updateState: UpdateUiState,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onCheckUpdates: () -> Unit,
    onUpdateClick: () -> Unit,
    onDismissUpdateCard: () -> Unit,
    onOpenStorageTab: () -> Unit,
    onOpenVolume: (StorageVolumeInfo) -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenRecent: () -> Unit,
    onOpenRecycleBin: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val primaryVolume = volumes.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MinManageLogo(size = 40.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MinManage",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "by Narotech India",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onOpenSearch) {
                    Icon(Icons.Outlined.Search, contentDescription = "Search")
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = "Menu")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Settings") },
                            onClick = {
                                menuExpanded = false
                                onOpenSettings()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Check for Updates") },
                            onClick = {
                                menuExpanded = false
                                onCheckUpdates()
                            }
                        )
                    }
                }
            }
        }

        // Dynamic GitHub Update Card
        if (updateState.availableRelease != null) {
            item {
                InAppUpdateCard(
                    currentVersion = BuildConfig.VERSION_NAME.substringBefore("-"),
                    newVersion = updateState.availableRelease.versionName,
                    releaseSummary = updateState.availableRelease.releaseNotes,
                    onUpdateClick = onUpdateClick,
                    onLaterClick = onDismissUpdateCard
                )
            }
        }

        // Internal Storage Card
        if (primaryVolume != null) {
            item {
                StorageSummaryCard(
                    volume = primaryVolume,
                    onClick = { onOpenVolume(primaryVolume) }
                )
            }
        }

        // Additional Removable Volumes (SD Card / USB)
        if (volumes.size > 1) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    volumes.drop(1).forEach { vol ->
                        StorageSummaryCard(
                            volume = vol,
                            onClick = { onOpenVolume(vol) }
                        )
                    }
                }
            }
        }

        // Categories 3x2 Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Categories",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CategoryTile(
                        title = "Photos",
                        sizeText = formatBytes(categories.photosBytes),
                        countText = "${categories.photosCount} items",
                        icon = Icons.Outlined.Image,
                        tint = MinManageColors.CategoryPhoto,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenCategory(FileCategory.IMAGE) }
                    )
                    CategoryTile(
                        title = "Videos",
                        sizeText = formatBytes(categories.videosBytes),
                        countText = "${categories.videosCount} items",
                        icon = Icons.Outlined.VideoLibrary,
                        tint = MinManageColors.CategoryVideo,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenCategory(FileCategory.VIDEO) }
                    )
                    CategoryTile(
                        title = "Music",
                        sizeText = formatBytes(categories.musicBytes),
                        countText = "${categories.musicCount} items",
                        icon = Icons.Outlined.MusicNote,
                        tint = MinManageColors.CategoryMusic,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenCategory(FileCategory.AUDIO) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CategoryTile(
                        title = "Documents",
                        sizeText = formatBytes(categories.docsBytes),
                        countText = "${categories.docsCount} items",
                        icon = Icons.Outlined.Description,
                        tint = MinManageColors.CategoryDoc,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenCategory(FileCategory.DOCUMENT) }
                    )
                    CategoryTile(
                        title = "Archives",
                        sizeText = formatBytes(categories.archivesBytes),
                        countText = "${categories.archivesCount} items",
                        icon = Icons.Outlined.Archive,
                        tint = MinManageColors.CategoryArchive,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenCategory(FileCategory.ARCHIVE) }
                    )
                    CategoryTile(
                        title = "Apps",
                        sizeText = formatBytes(categories.apksBytes),
                        countText = "${categories.apksCount} APKs",
                        icon = Icons.Outlined.Android,
                        tint = MinManageColors.CategoryApk,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenCategory(FileCategory.APK) }
                    )
                }
            }
        }

        // Quick Access
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Quick Access",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                ) {
                    Column {
                        QuickAccessRow(
                            icon = Icons.Outlined.StarOutline,
                            tint = MinManageColors.RoyalBlue,
                            title = "Favorites",
                            badge = if (favoritesCount > 0) "$favoritesCount" else null,
                            onClick = onOpenFavorites
                        )
                        QuickAccessRow(
                            icon = Icons.Outlined.Download,
                            tint = MinManageColors.ElectricBlue,
                            title = "Downloads",
                            badge = null,
                            onClick = onOpenDownloads
                        )
                        QuickAccessRow(
                            icon = Icons.Outlined.History,
                            tint = MinManageColors.VioletBlue,
                            title = "Recent Files",
                            badge = if (recentCount > 0) "$recentCount" else null,
                            onClick = onOpenRecent
                        )
                        QuickAccessRow(
                            icon = Icons.Outlined.DeleteOutline,
                            tint = MinManageColors.ErrorRed,
                            title = "Recycle Bin",
                            badge = if (recycleBinCount > 0) "$recycleBinCount" else null,
                            onClick = onOpenRecycleBin
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StorageSummaryCard(
    volume: StorageVolumeInfo,
    onClick: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = volume.usedFraction,
        animationSpec = tween(durationMillis = 700),
        label = "storage_bar"
    )
    val percent = (volume.usedFraction * 100).toInt()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Smartphone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = volume.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${formatBytes(volume.usedBytes)} of ${formatBytes(volume.totalBytes)} used • ${formatBytes(volume.freeBytes)} free",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun CategoryTile(
    title: String,
    sizeText: String,
    countText: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.12f))
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sizeText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = countText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun QuickAccessRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    badge: String?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (badge != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
