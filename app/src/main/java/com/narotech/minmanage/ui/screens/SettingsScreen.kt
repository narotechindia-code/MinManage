package com.narotech.minmanage.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.narotech.minmanage.BuildConfig
import com.narotech.minmanage.data.settings.AppSettings
import com.narotech.minmanage.data.settings.ConflictPolicy
import com.narotech.minmanage.permissions.PermissionManager
import com.narotech.minmanage.permissions.PermissionSnapshot
import com.narotech.minmanage.ui.components.MinManageLogo
import com.narotech.minmanage.ui.theme.AccentPreset
import com.narotech.minmanage.ui.theme.ThemeMode
import com.narotech.minmanage.UpdateUiState

@Composable
fun SettingsDialog(
    settings: AppSettings,
    permissions: PermissionSnapshot,
    updateState: UpdateUiState,
    onClose: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentPresetChange: (AccentPreset) -> Unit,
    onCustomAccentHexChange: (Long) -> Unit,
    onGridLayoutChange: (Boolean) -> Unit,
    onShowHiddenChange: (Boolean) -> Unit,
    onConfirmDeleteChange: (Boolean) -> Unit,
    onConflictPolicyChange: (ConflictPolicy) -> Unit,
    onBetaUpdatesChange: (Boolean) -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenUpdateDialog: () -> Unit
) {
    val context = LocalContext.current
    var showLicenses by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showCustomColorPicker by remember { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text("Settings", style = MaterialTheme.typography.titleLarge)
                }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // General
                    item {
                        SettingsSection("General") {
                            SwitchRow(
                                title = "Default Grid Layout",
                                subtitle = "Show files in a grid instead of a list",
                                checked = settings.isGridLayout,
                                onCheckedChange = onGridLayoutChange
                            )
                            SwitchRow(
                                title = "Show Hidden Files",
                                subtitle = "Display files and folders starting with '.'",
                                checked = settings.showHiddenFiles,
                                onCheckedChange = onShowHiddenChange
                            )
                            SwitchRow(
                                title = "Confirm Before Deletion",
                                subtitle = "Ask before moving items to Recycle Bin",
                                checked = settings.confirmBeforeDelete,
                                onCheckedChange = onConfirmDeleteChange
                            )
                        }
                    }

                    // Appearance
                    item {
                        SettingsSection("Appearance") {
                            Text("Theme Mode", style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ThemeMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = settings.themeMode == mode,
                                        onClick = { onThemeModeChange(mode) },
                                        label = { Text(mode.label) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Accent Color (Presets & Custom)", style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AccentPreset.entries.filter { it != AccentPreset.CUSTOM }.forEach { preset ->
                                    val selected = settings.accentPreset == preset
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(preset.primaryLight)
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                                shape = CircleShape
                                            )
                                            .clickable { onAccentPresetChange(preset) }
                                    )
                                }
                                val customSelected = settings.accentPreset == AccentPreset.CUSTOM
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(settings.customAccentHex))
                                        .border(
                                            width = if (customSelected) 3.dp else 1.dp,
                                            color = if (customSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape
                                        )
                                        .clickable { showCustomColorPicker = true }
                                ) {
                                    Icon(Icons.Outlined.Palette, contentDescription = "Custom Color", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // File Management
                    item {
                        SettingsSection("File Management") {
                            Text("File Conflict Handling", style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ConflictPolicy.entries.forEach { policy ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onConflictPolicyChange(policy) }
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = policy.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (settings.conflictPolicy == policy) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (settings.conflictPolicy == policy) {
                                            Text("Selected", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Permissions
                    item {
                        SettingsSection("Permissions") {
                            Text(
                                text = "All Files Access: ${if (permissions.allFilesAccess) "Granted" else "Not Granted"}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Media Access: ${if (permissions.mediaAccess) "Granted" else "Not Granted"}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Notifications: ${if (permissions.notifications) "Granted" else "Not Granted"}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Install Unknown Apps: ${if (permissions.installPackages) "Granted" else "Not Granted"}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        context.startActivity(PermissionManager.createAllFilesSettingsIntent(context))
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("All Files")
                                }
                                OutlinedButton(
                                    onClick = {
                                        context.startActivity(PermissionManager.createAppDetailsSettingsIntent(context))
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("App Settings")
                                }
                            }
                        }
                    }

                    // Updates & About
                    item {
                        SettingsSection("Updates & About") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MinManageLogo(size = 44.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("MinManage", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Narotech India • v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            SwitchRow(
                                title = "Include Beta / Pre-releases",
                                subtitle = "Discover prerelease builds from GitHub Releases",
                                checked = settings.betaUpdatesEnabled,
                                onCheckedChange = onBetaUpdatesChange
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            if (updateState.statusMessage != null) {
                                Text(
                                    text = updateState.statusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (updateState.error != null) {
                                Text(
                                    text = updateState.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onCheckUpdates,
                                    enabled = !updateState.isChecking,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.SystemUpdate, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (updateState.isChecking) "Checking..." else "Check for Updates")
                                }
                                if (updateState.availableRelease != null) {
                                    OutlinedButton(onClick = onOpenUpdateDialog) {
                                        Text("View Update")
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                TextButton(onClick = { showPrivacy = true }) { Text("Privacy Policy") }
                                TextButton(onClick = { showLicenses = true }) { Text("Open-Source Licenses") }
                            }
                        }
                }
            }
        }
    }

    if (showPrivacy) {
        AlertDialog(
            onDismissRequest = { showPrivacy = false },
            title = { Text("Privacy Policy") },
            text = {
                Text(
                    "MinManage by Narotech India operates 100% locally on your device. No personal files, filenames, or analytics are uploaded to any server. Network access is used solely to check and download official MinManage releases from GitHub."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacy = false }) { Text("Close") }
            }
        )
    }

    if (showCustomColorPicker) {
        var hexInput by remember {
            mutableStateOf("%06X".format(settings.customAccentHex and 0xFFFFFFL))
        }
        val swatches = listOf(
            0xFF1045DDL, 0xFF6860FFL, 0xFF0EA5E9L, 0xFF16A34AL,
            0xFFE11D48L, 0xFFD97706L, 0xFF9333EAL, 0xFF0D9488L
        )
        AlertDialog(
            onDismissRequest = { showCustomColorPicker = false },
            title = { Text("Custom Accent Color") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        swatches.forEach { colorVal ->
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(colorVal))
                                    .clickable {
                                        hexInput = "%06X".format(colorVal and 0xFFFFFFL)
                                    }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { hexInput = it.uppercase().take(6) },
                        label = { Text("HEX Color (#RRGGBB)") },
                        prefix = { Text("#") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = hexInput.toLongOrNull(16)
                        if (parsed != null) {
                            onCustomAccentHexChange(0xFF000000L or parsed)
                            showCustomColorPicker = false
                        }
                    },
                    enabled = hexInput.length == 6 && hexInput.toLongOrNull(16) != null
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomColorPicker = false }) { Text("Cancel") }
            }
        )
    }

    if (showLicenses) {
        AlertDialog(
            onDismissRequest = { showLicenses = false },
            title = { Text("Open-Source Libraries") },
            text = {
                Text(
                    "• Jetpack Compose & AndroidX (Apache 2.0)\n" +
                        "• Apache Commons Compress & Commons IO (Apache 2.0)\n" +
                        "• Zip4j (Apache 2.0)\n" +
                        "• XZ for Java (Public Domain)\n" +
                        "• Zstd-JNI (BSD 2-Clause)\n" +
                        "• Junrar (UnRAR / Open Source)\n" +
                        "• OkHttp & Coil (Apache 2.0)"
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicenses = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
