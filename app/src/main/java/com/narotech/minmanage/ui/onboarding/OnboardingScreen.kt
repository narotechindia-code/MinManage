package com.narotech.minmanage.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.narotech.minmanage.R
import com.narotech.minmanage.permissions.PermissionManager
import com.narotech.minmanage.permissions.PermissionSnapshot
import com.narotech.minmanage.ui.components.MinManageLogo
import com.narotech.minmanage.ui.theme.MinManageColors
import kotlinx.coroutines.delay

enum class OnboardingStep {
    SPLASH, WELCOME, PERMISSIONS, COMPLETE
}

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var step by remember { mutableStateOf(OnboardingStep.SPLASH) }
    var snapshot by remember { mutableStateOf(PermissionManager.getSnapshot(context)) }
    var mediaRequestedOnce by remember { mutableStateOf(false) }
    var notifRequestedOnce by remember { mutableStateOf(false) }
    var showAllFilesExplainDialog by remember { mutableStateOf(false) }
    var permissionGateError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        delay(1400L)
        step = OnboardingStep.WELCOME
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                snapshot = PermissionManager.getSnapshot(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val mediaLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        mediaRequestedOnce = true
        snapshot = PermissionManager.getSnapshot(context)
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        notifRequestedOnce = true
        snapshot = PermissionManager.getSnapshot(context)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface
    ) {
        AnimatedContent(targetState = step, label = "onboarding") { current ->
            when (current) {
                OnboardingStep.SPLASH -> SplashStep()
                OnboardingStep.WELCOME -> WelcomeStep(
                    onGetStarted = { step = OnboardingStep.PERMISSIONS }
                )
                OnboardingStep.PERMISSIONS -> PermissionsStep(
                    snapshot = snapshot,
                    gateError = permissionGateError,
                    onClickAllFiles = {
                        permissionGateError = null
                        if (!snapshot.allFilesAccess) {
                            showAllFilesExplainDialog = true
                        } else {
                            context.startActivity(PermissionManager.createAllFilesSettingsIntent(context))
                        }
                    },
                    onClickMedia = {
                        permissionGateError = null
                        if (!mediaRequestedOnce) {
                            mediaLauncher.launch(PermissionManager.requiredMediaPermissions())
                        } else {
                            context.startActivity(PermissionManager.createAppDetailsSettingsIntent(context))
                        }
                    },
                    onClickNotifications = {
                        permissionGateError = null
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifRequestedOnce) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            context.startActivity(PermissionManager.createAppDetailsSettingsIntent(context))
                        }
                    },
                    onContinue = {
                        val missing = mutableListOf<String>()
                        if (!snapshot.allFilesAccess) missing.add("All files access")
                        if (!snapshot.mediaAccess) missing.add("Media access")
                        if (missing.isEmpty()) {
                            permissionGateError = null
                            step = OnboardingStep.COMPLETE
                        } else {
                            permissionGateError = "Please grant ${missing.joinToString(" and ")} to continue using MinManage."
                        }
                    }
                )
                OnboardingStep.COMPLETE -> CompleteStep(
                    snapshot = snapshot,
                    onStartManaging = onFinished
                )
            }
        }
    }

    // Storyboard Screen 4: Exact Permission Explanation Dialog Overlay
    if (showAllFilesExplainDialog) {
        Dialog(onDismissRequest = { showAllFilesExplainDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Allow MinManage to access all files on this device?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "This permission lets MinManage manage, read, modify and delete all files on your device via Android Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = {
                            showAllFilesExplainDialog = false
                            context.startActivity(PermissionManager.createAllFilesSettingsIntent(context))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text("Allow", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { showAllFilesExplainDialog = false },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text("Deny", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun SplashStep() {
    val waveColor = MinManageColors.SoftHighlightBlue.copy(alpha = 0.65f)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width * 0.72f, 0f)
                quadraticTo(size.width * 0.35f, size.height * 0.14f, 0f, size.height * 0.22f)
                close()
            }
            drawPath(topWave, color = waveColor)

            val bottomWave = Path().apply {
                moveTo(0f, size.height * 0.78f)
                quadraticTo(size.width * 0.55f, size.height * 0.68f, size.width, size.height * 0.85f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(bottomWave, color = waveColor)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MinManageLogo(size = 88.dp)
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "MinManage",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "by Narotech India",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(48.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 3.dp,
                strokeCap = StrokeCap.Round,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun WelcomeStep(onGetStarted: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.welcome_hero),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(24.dp))
            )
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = "Welcome to\nMinManage",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "A minimal and powerful file manager with archive, transfer and more.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            Spacer(modifier = Modifier.height(20.dp))
            // 3-dot indicator matching storyboard
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline)
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline)
                )
            }
        }

        Button(
            onClick = onGetStarted,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text("Get Started", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun PermissionsStep(
    snapshot: PermissionSnapshot,
    gateError: String?,
    onClickAllFiles: () -> Unit,
    onClickMedia: () -> Unit,
    onClickNotifications: () -> Unit,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Let's set up\nMinManage",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "To provide a complete file management experience, we need a few permissions.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(24.dp))

            StoryboardPermissionCard(
                icon = Icons.Outlined.FolderOpen,
                title = "All files access",
                subtitle = "Manage and access all files on your device",
                granted = snapshot.allFilesAccess,
                onClick = onClickAllFiles
            )
            Spacer(modifier = Modifier.height(10.dp))
            StoryboardPermissionCard(
                icon = Icons.Outlined.SdStorage,
                title = "Storage access",
                subtitle = "Read and write files on internal and external storage",
                granted = snapshot.allFilesAccess || snapshot.mediaAccess,
                onClick = onClickAllFiles
            )
            Spacer(modifier = Modifier.height(10.dp))
            StoryboardPermissionCard(
                icon = Icons.Outlined.Notifications,
                title = "Notifications",
                subtitle = "Show transfer and task progress",
                granted = snapshot.notifications,
                onClick = onClickNotifications
            )
            Spacer(modifier = Modifier.height(10.dp))
            StoryboardPermissionCard(
                icon = Icons.Outlined.PermMedia,
                title = "Media access",
                subtitle = "Access photos, videos and audio files",
                granted = snapshot.mediaAccess,
                onClick = onClickMedia
            )
        }

        Column(modifier = Modifier.padding(top = 20.dp)) {
            if (gateError != null) {
                Text(
                    text = gateError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                )
            }
            val requiredGranted = snapshot.allFilesAccess && snapshot.mediaAccess
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (requiredGranted) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                )
            ) {
                Text("Continue", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun StoryboardPermissionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (granted) MinManageColors.SuccessGreen.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(16.dp)
            )
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (granted) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(MinManageColors.SuccessGreen)
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = "Granted", tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@Composable
private fun CompleteStep(
    snapshot: PermissionSnapshot,
    onStartManaging: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "All set!",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "MinManage is ready to use.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(28.dp))

            ChecklistRow("All files access", snapshot.allFilesAccess)
            ChecklistRow("Storage access", snapshot.allFilesAccess || snapshot.mediaAccess)
            ChecklistRow("Notifications", snapshot.notifications)
            ChecklistRow("Media access", snapshot.mediaAccess)
        }

        Button(
            onClick = onStartManaging,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(50)
        ) {
            Text("Start Managing", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ChecklistRow(label: String, granted: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (granted) MinManageColors.SuccessGreen else MaterialTheme.colorScheme.outline)
        ) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
