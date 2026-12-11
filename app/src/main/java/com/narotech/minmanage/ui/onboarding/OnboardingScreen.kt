package com.narotech.minmanage.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
        color = MaterialTheme.colorScheme.background
    ) {
        AnimatedContent(targetState = step, label = "onboarding") { current ->
            when (current) {
                OnboardingStep.SPLASH -> SplashStep()
                OnboardingStep.WELCOME -> WelcomeStep(
                    onGetStarted = { step = OnboardingStep.PERMISSIONS }
                )
                OnboardingStep.PERMISSIONS -> PermissionsStep(
                    snapshot = snapshot,
                    mediaRequestedOnce = mediaRequestedOnce,
                    notifRequestedOnce = notifRequestedOnce,
                    onOpenAllFilesSettings = {
                        context.startActivity(PermissionManager.createAllFilesSettingsIntent(context))
                    },
                    onRequestMedia = {
                        if (!mediaRequestedOnce) {
                            mediaLauncher.launch(PermissionManager.requiredMediaPermissions())
                        } else {
                            context.startActivity(PermissionManager.createAppDetailsSettingsIntent(context))
                        }
                    },
                    onRequestNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifRequestedOnce) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            context.startActivity(PermissionManager.createAppDetailsSettingsIntent(context))
                        }
                    },
                    onContinue = { step = OnboardingStep.COMPLETE }
                )
                OnboardingStep.COMPLETE -> CompleteStep(
                    snapshot = snapshot,
                    onStartManaging = onFinished
                )
            }
        }
    }
}

@Composable
private fun SplashStep() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MinManageLogo(size = 96.dp)
            Spacer(modifier = Modifier.height(20.dp))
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
            Spacer(modifier = Modifier.height(36.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 2.5.dp,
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
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MinManageLogo(size = 36.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "MinManage",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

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
                    .height(250.dp)
                    .clip(RoundedCornerShape(24.dp))
            )
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = "Welcome to MinManage",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "A minimal and powerful file manager with advanced archive, storage, and file-management tools.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Button(
            onClick = onGetStarted,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text("Get Started", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
        }
    }
}

@Composable
private fun PermissionsStep(
    snapshot: PermissionSnapshot,
    mediaRequestedOnce: Boolean,
    notifRequestedOnce: Boolean,
    onOpenAllFilesSettings: () -> Unit,
    onRequestMedia: () -> Unit,
    onRequestNotifications: () -> Unit,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Let's set up MinManage",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "To provide complete file management and archive operations, grant the permissions below. You can still continue with optional permissions disabled.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(24.dp))

            PermissionCard(
                icon = Icons.Outlined.FolderOpen,
                title = "All Files Access",
                subtitle = "Required by Android to browse, compress, extract, and manage files across shared storage. Opens Android Special App Access settings.",
                granted = snapshot.allFilesAccess,
                actionLabel = if (snapshot.allFilesAccess) "Granted" else "Open Settings",
                onAction = onOpenAllFilesSettings
            )
            Spacer(modifier = Modifier.height(12.dp))

            PermissionCard(
                icon = Icons.Outlined.PermMedia,
                title = "Media Access",
                subtitle = if (snapshot.mediaAccess) {
                    "Granted for Photos, Videos, and Audio categories."
                } else if (mediaRequestedOnce) {
                    "Denied — media category counts will be limited unless enabled in Settings."
                } else {
                    "Allows fast indexing of Photos, Videos, and Music in your dashboard."
                },
                granted = snapshot.mediaAccess,
                actionLabel = when {
                    snapshot.mediaAccess -> "Granted"
                    mediaRequestedOnce -> "Settings"
                    else -> "Allow"
                },
                onAction = onRequestMedia
            )
            Spacer(modifier = Modifier.height(12.dp))

            PermissionCard(
                icon = Icons.Outlined.Notifications,
                title = "Notifications",
                subtitle = if (snapshot.notifications) {
                    "Enabled for archive progress and app update alerts."
                } else if (notifRequestedOnce) {
                    "Denied — background progress and update notifications will be silent."
                } else {
                    "Shows progress for long archive tasks and alerts when a new MinManage update is available."
                },
                granted = snapshot.notifications,
                actionLabel = when {
                    snapshot.notifications -> "Granted"
                    notifRequestedOnce -> "Settings"
                    else -> "Allow"
                },
                onAction = onRequestNotifications
            )
        }

        Column(modifier = Modifier.padding(top = 24.dp)) {
            if (!snapshot.allFilesAccess) {
                Text(
                    text = "Note: Without All Files Access, browsing non-media directories and creating/extracting archives in shared storage will be restricted.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MinManageColors.WarningAmber,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Continue", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (granted) MinManageColors.SuccessGreen.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            if (granted) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "Granted",
                    tint = MinManageColors.SuccessGreen
                )
            } else {
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelMedium)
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
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(38.dp)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "All set!",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "MinManage is ready to use. Here is your current permission status:",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(28.dp))

            ChecklistRow("All files access", snapshot.allFilesAccess)
            ChecklistRow("Media access", snapshot.mediaAccess)
            ChecklistRow("Notifications", snapshot.notifications)
        }

        Button(
            onClick = onStartManaging,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp)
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
            .padding(vertical = 8.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (granted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (granted) MinManageColors.SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (granted) "Granted" else "Optional / Not Granted",
            style = MaterialTheme.typography.labelMedium,
            color = if (granted) MinManageColors.SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
