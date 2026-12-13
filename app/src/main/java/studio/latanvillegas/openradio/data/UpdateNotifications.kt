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
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import studio.latanvillegas.openradio.BuildConfig
import studio.latanvillegas.openradio.R

/** Conservative foreground equivalent of BatteryNotLow, without a persistent job or receiver. */
internal object ForegroundUpdateConditions {
    const val MIN_BATTERY_PERCENT = 15

    fun allowed(enabled: Boolean, permitted: Boolean, powerSave: Boolean,
                batteryPercent: Int, connected: Boolean): Boolean =
        enabled && permitted && !powerSave &&
            batteryPercent in (MIN_BATTERY_PERCENT + 1)..100 && connected

    fun allowed(context: Context, enabled: Boolean): Boolean {
        if (!enabled || !productionUpdateEligible(context) || !UpdateNotifications.permitted(context))
            return false
        val power = context.getSystemService(PowerManager::class.java)
        val battery = context.getSystemService(BatteryManager::class.java)
        val network = context.getSystemService(ConnectivityManager::class.java)
        val connected = network?.let { manager ->
            manager.getNetworkCapabilities(manager.activeNetwork)
                ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } == true
        return allowed(enabled, true, power?.isPowerSaveMode != false,
            battery?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1, connected)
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
