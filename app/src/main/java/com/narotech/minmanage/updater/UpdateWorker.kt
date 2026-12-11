package com.narotech.minmanage.updater

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.narotech.minmanage.MainActivity
import com.narotech.minmanage.R
import com.narotech.minmanage.data.settings.SettingsRepository
import com.narotech.minmanage.permissions.PermissionManager
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settingsRepo = SettingsRepository(applicationContext)
        val settings = settingsRepo.settingsFlow.first()

        val result = UpdateManager.checkForUpdates(includePrerelease = settings.betaUpdatesEnabled)
        settingsRepo.setLastUpdateCheckMs(System.currentTimeMillis())

        if (result is UpdateCheckResult.UpdateAvailable) {
            val release = result.release
            if (release.tagName != settings.dismissedReleaseTag) {
                showUpdateNotification(applicationContext, release)
            }
        }
        return Result.success()
    }

    companion object {
        const val CHANNEL_UPDATES = "minmanage_updates"
        const val CHANNEL_TASKS = "minmanage_tasks"
        private const val WORK_NAME = "minmanage_periodic_update_check"

        fun createChannels(context: Context) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val updateChannel = NotificationChannel(
                CHANNEL_UPDATES,
                "App Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications when a new MinManage release is available on GitHub."
            }
            val taskChannel = NotificationChannel(
                CHANNEL_TASKS,
                "File & Archive Tasks",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Background archive extraction, compression, and file transfer progress."
            }
            nm.createNotificationChannels(listOf(updateChannel, taskChannel))
        }

        fun schedulePeriodicCheck(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(12, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun showUpdateNotification(context: Context, release: ReleaseInfo) {
            if (!PermissionManager.hasNotificationPermission(context)) return
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_update_dialog", true)
            }
            val pi = PendingIntent.getActivity(
                context,
                1001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val notif = NotificationCompat.Builder(context, CHANNEL_UPDATES)
                .setSmallIcon(R.drawable.minmanage_logo)
                .setContentTitle("MinManage ${release.versionName} Available")
                .setContentText("Tap to review release notes and update.")
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            nm.notify(release.tagName.hashCode(), notif)
        }
    }
}
