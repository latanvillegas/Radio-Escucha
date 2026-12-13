package studio.latanvillegas.openradio.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import studio.latanvillegas.openradio.BuildConfig
import studio.latanvillegas.openradio.R
import java.util.concurrent.TimeUnit

internal object UpdateSchedule {
    const val WORK_NAME = "openradio-release-notices"

    fun sync(context: Context, enabled: Boolean) {
        if (!enabled || !productionUpdateEligible(context)) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            UpdateNotifications.cancel(context)
            return
        }
        val request = PeriodicWorkRequestBuilder<ReleaseNoticeWorker>(
            UpdatePolicy.HOURS, TimeUnit.HOURS
        ).setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInitialDelay(UpdatePolicy.HOURS, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request
        )
    }
}

/** Persistent high-water mark: one notification attempt per version, even after process death. */
internal object UpdateNotificationPolicy {
    fun canNotify(code: Int, installed: Int, omitted: Int, lastNotified: Int): Boolean =
        code > installed && code != omitted && code > lastNotified

    @Synchronized
    fun claim(prefs: SharedPreferences, code: Int, installed: Int): Boolean {
        if (!canNotify(code, installed, prefs.getInt("omitted_code", -1),
                prefs.getInt("last_notified_code", -1))) return false
        // Commit before posting to prevent duplicate alerts after a crash.
        return prefs.edit().putInt("last_notified_code", code).commit()
    }
}

internal object UpdateNotifications {
    const val CHANNEL = "openradio_updates"
    const val ID = 0x4f52

    fun permitted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED) return false
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return false
            if (manager.getNotificationChannel(CHANNEL)?.importance == NotificationManager.IMPORTANCE_NONE)
                return false
        }
        return true
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(ID)
    }

    @SuppressLint("MissingPermission") // Permission and channel are checked again immediately before notify.
    fun post(context: Context, release: AppRelease) {
        if (!productionUpdateEligible(context) || !permitted(context)) return
        val localized = AppLanguagePreferences.localizedContext(context)
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            manager.createNotificationChannel(NotificationChannel(
                CHANNEL, localized.getString(R.string.settings_updates), NotificationManager.IMPORTANCE_LOW
            ))
        }
        if (!permitted(context)) return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(release.url))
        val pending = PendingIntent.getActivity(context, ID, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_openradio_logo)
            .setContentTitle(localized.getString(R.string.app_name))
            .setContentText(localized.getString(R.string.update_available, release.tag.removePrefix("v")))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pending)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .build()
        val prefs = context.getSharedPreferences("update_checks", Context.MODE_PRIVATE)
        if (!UpdateNotificationPolicy.claim(prefs, release.code, BuildConfig.VERSION_CODE)) return
        // Revoking permission concurrently must not crash or retry with another notification.
        try {
            NotificationManagerCompat.from(context).notify(ID, notification)
        } catch (_: SecurityException) {
            // The user or OS revoked notification access.
        }
    }
}

/** Public constructor for WorkManager's default reflective worker factory. */
class ReleaseNoticeWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext
        val advanced = AdvancedPreferences(app)
        try {
            if (!productionUpdateEligible(app) ||
                !advanced.settings.first().enabled(SettingKey.UPDATE_NOTICES)) {
                UpdateNotifications.cancel(app)
                return@withContext Result.success()
            }
            if (!UpdateNotifications.permitted(app)) return@withContext Result.success()
            val release = ReleaseLookup.check(app, manual = false) ?: return@withContext Result.success()
            currentCoroutineContext().ensureActive()
            if (release.code <= BuildConfig.VERSION_CODE) {
                UpdateNotifications.cancel(app)
            } else if (advanced.settings.first().enabled(SettingKey.UPDATE_NOTICES) &&
                productionUpdateEligible(app) && UpdateNotifications.permitted(app)) {
                currentCoroutineContext().ensureActive()
                UpdateNotifications.post(app, release)
            }
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Bounded network/parse failures: next periodic run, no rapid retries.
            Result.success()
        }
    }
}
