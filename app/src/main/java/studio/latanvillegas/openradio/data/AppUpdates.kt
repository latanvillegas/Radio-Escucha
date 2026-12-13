package studio.latanvillegas.openradio.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import android.os.Build
import studio.latanvillegas.openradio.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal const val OPENRADIO_PROJECT = "https://github.com/latanvillegas/Radio-Escucha"
internal data class AppRelease(val tag: String, val code: Int, val notes: String) {
    val url: String get() = "$OPENRADIO_PROJECT/releases/tag/$tag"
}

internal object UpdatePolicy {
    const val HOURS = 6L
    const val INTERVAL = HOURS * 60 * 60 * 1000
    const val CANCEL_RETRY_INTERVAL = 60_000L
    const val RELEASE_IDENTITY = "<!-- openradio-package:studio.latanvillegas.openradio -->"
    private val tagPattern = Regex("^v([1-9][0-9]{0,2})\\.(0|[1-9][0-9]{0,2})\\.(0|[1-9][0-9]{0,2})$")
    fun code(tag: String): Int? {
        val match = tagPattern.matchEntire(tag) ?: return null
        val (major, minor, patch) = match.destructured
        return major.toInt() * 1_000_000 + minor.toInt() * 1000 + patch.toInt()
    }
    fun due(now: Long, last: Long): Boolean = last == 0L || (now >= last && now - last >= INTERVAL)
    fun cancellationRetryDelay(now: Long, cancelledAt: Long): Long =
        when {
            cancelledAt <= 0L -> 0L
            now < cancelledAt -> CANCEL_RETRY_INTERVAL
            else -> (CANCEL_RETRY_INTERVAL - (now - cancelledAt)).coerceAtLeast(0L)
        }
    fun shouldOffer(releaseCode: Int, installedCode: Int, omittedCode: Int, manual: Boolean): Boolean =
        releaseCode > installedCode && (manual || releaseCode != omittedCode)
    fun parse(json: JSONObject): AppRelease? {
        if (json.optBoolean("draft", true) || json.optBoolean("prerelease", true)) return null
        if (json.optString("published_at").isBlank()) return null
        if (json.optString("body").lineSequence().none { it.trim() == RELEASE_IDENTITY }) return null
        val tag = json.optString("tag_name")
        val code = code(tag) ?: return null
        if (json.optString("html_url") != "$OPENRADIO_PROJECT/releases/tag/$tag") return null
        val assets = json.optJSONArray("assets") ?: return null
        val names = (0 until assets.length()).mapNotNull { index ->
            assets.optJSONObject(index)?.takeIf { it.optLong("size") > 0 }?.optString("name")
        }
        if ("OpenRadio-$tag.apk" !in names || "OpenRadio-$tag.apk.sha256" !in names) return null
        val notes = json.optString("body").lineSequence().map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") && !it.startsWith("**Full Changelog") && !it.startsWith("<!--") }
            .take(3).joinToString("\n").take(500)
        return AppRelease(tag, code, notes)
    }
}

internal enum class UpdateChannel { GITHUB, PLAY, FDROID, OTHER }
internal fun updateChannel(installer: String?): UpdateChannel = when (installer) {
    null, "com.android.packageinstaller", "com.google.android.packageinstaller",
    "com.android.permissioncontroller", "com.google.android.permissioncontroller",
    "com.android.shell" -> UpdateChannel.GITHUB
    "dev.imranr.obtainium" -> UpdateChannel.OTHER
    "com.android.vending" -> UpdateChannel.PLAY
    "org.fdroid.fdroid", "com.looker.droidify", "com.machiav3lli.fdroid" -> UpdateChannel.FDROID
    else -> UpdateChannel.OTHER
}

/** Unknown named installers are store-managed; null preserves direct/sideload support. */
@Suppress("DEPRECATION")
internal fun currentUpdateChannel(context: Context): UpdateChannel = runCatching {
    updateChannel(if (Build.VERSION.SDK_INT >= 30)
        context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
    else context.packageManager.getInstallerPackageName(context.packageName))
}.getOrDefault(UpdateChannel.OTHER)

internal fun mayCheckProduction(debug: Boolean, official: Boolean, channel: UpdateChannel): Boolean =
    !debug && official && channel == UpdateChannel.GITHUB

internal fun productionUpdateEligible(context: Context): Boolean =
    mayCheckProduction(BuildConfig.DEBUG, BuildConfig.OFFICIAL_RELEASE, currentUpdateChannel(context))

/**
 * Record a real request before starting network I/O. An ordinary failure or process death
 * retains the normal throttle; cooperative cancellation restores the previous attempt
 * and records a short foreground-only cooldown. Callers serialize access with the mutex.
 */
internal suspend fun recordReleaseAttempt(
    prefs: SharedPreferences,
    clock: () -> Long = System::currentTimeMillis,
    fetch: suspend () -> JSONObject
): AppRelease? {
    currentCoroutineContext().ensureActive()
    val previousAttempt = prefs.getLong("last_attempt", 0L)
    if (!prefs.edit().putLong("last_attempt", clock()).remove("cached_release")
            .remove("last_cancelled_attempt").commit()) {
        throw IOException("Cannot persist update attempt")
    }
    try {
        val json = fetch()
        currentCoroutineContext().ensureActive()
        val release = UpdatePolicy.parse(json)
        if (release != null) prefs.edit().putString("cached_release", json.toString()).commit()
        return release
    } catch (cancelled: CancellationException) {
        // SharedPreferences.commit is synchronous: no background coroutine is created.
        // A disk write failure may retain the in-flight attempt on process restart.
        prefs.edit().putLong("last_attempt", previousAttempt)
            .putLong("last_cancelled_attempt", clock()).remove("cached_release").commit()
        throw cancelled
    }
}

/** Serialize foreground requests and preserve the six-hour throttle across Activity recreation. */
internal object ReleaseLookup {
    private val mutex = Mutex()
    private val client = OkHttpClient.Builder().connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS).callTimeout(20, TimeUnit.SECONDS)
        .followRedirects(false).followSslRedirects(false).build()

    suspend fun check(context: Context, manual: Boolean): AppRelease? = withContext(Dispatchers.IO) {
        mutex.withLock {
            currentCoroutineContext().ensureActive()
            if (!productionUpdateEligible(context)) return@withLock null
            if (!manual && !ForegroundUpdateConditions.allowed(context,
                    AdvancedPreferences(context).settings.first().enabled(SettingKey.UPDATE_NOTICES)))
                return@withLock null
            val prefs = context.getSharedPreferences("update_checks", Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            if (!manual && !UpdatePolicy.due(now, prefs.getLong("last_attempt", 0L))) {
                return@withLock prefs.getString("cached_release", null)?.let {
                    runCatching { UpdatePolicy.parse(JSONObject(it)) }.getOrNull()
                }
            }
            if (!manual) {
                val retryDelay = UpdatePolicy.cancellationRetryDelay(now,
                    prefs.getLong("last_cancelled_attempt", 0L))
                if (retryDelay > 0L) delay(retryDelay)
                currentCoroutineContext().ensureActive()
                if (!ForegroundUpdateConditions.allowed(context,
                        AdvancedPreferences(context).settings.first().enabled(SettingKey.UPDATE_NOTICES)) ||
                    !UpdatePolicy.due(System.currentTimeMillis(), prefs.getLong("last_attempt", 0L))) {
                    return@withLock null
                }
            }
            recordReleaseAttempt(prefs) { fetch() }
        }
    }

    // Internal test seam: the production caller always uses the fixed HTTPS defaults.
    internal suspend fun fetch(
        callFactory: Call.Factory = client,
        url: String = "https://api.github.com/repos/latanvillegas/Radio-Escucha/releases/latest"
    ): JSONObject = suspendCancellableCoroutine { continuation ->
        val call = callFactory.newCall(Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "OpenRadio")
            .build())
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (continuation.isActive) continuation.resumeWithException(e)
            }
            override fun onResponse(call: Call, response: Response) {
                try {
                    val result = response.use {
                        if (!it.isSuccessful) throw IOException("Release request failed")
                        val body = it.body ?: throw IOException("Empty response")
                        val source = body.source()
                        if (source.request(256L * 1024 + 1)) throw IOException("Release response too large")
                        JSONObject(source.readUtf8())
                    }
                    if (continuation.isActive) continuation.resume(result)
                } catch (error: Exception) {
                    if (continuation.isActive) continuation.resumeWithException(error)
                }
            }
        })
    }
}

/** No persistent scheduler: these emissions exist only inside the resumed Activity's scope. */
internal fun foregroundUpdateTriggers(enabled: Boolean): Flow<Boolean> = flow {
    emit(false)
    if (enabled) {
        while (true) {
            delay(UpdatePolicy.INTERVAL)
            emit(false)
        }
    }
}

internal sealed interface UpdateStatus {
    object Idle : UpdateStatus
    object Checking : UpdateStatus
    object Current : UpdateStatus
    object Failed : UpdateStatus
    object StoreManaged : UpdateStatus
    object TestBuild : UpdateStatus
    data class Available(val release: AppRelease) : UpdateStatus
}

internal class AppUpdateCoordinator(context: Context) {
    private val app = context.applicationContext
    private val preferences = app.getSharedPreferences("update_checks", Context.MODE_PRIVATE)
    private val advanced = AdvancedPreferences(app)
    private val _status = MutableStateFlow<UpdateStatus>(UpdateStatus.Idle)
    val status = _status.asStateFlow()
    private val requests = MutableSharedFlow<Boolean>(extraBufferCapacity = 1)
    val channel: UpdateChannel get() = currentUpdateChannel(app)

    val storeUrl: String? get() = when (channel) {
        UpdateChannel.PLAY -> "market://details?id=${app.packageName}"
        // F-Droid clients can use independent repositories; do not assume a listing in the official index.
        UpdateChannel.FDROID -> null
        else -> null
    }

    fun requestManual() { requests.tryEmit(true) }

    fun omit(release: AppRelease) {
        preferences.edit().putInt("omitted_code", release.code).apply()
        UpdateNotifications.cancel(app)
        _status.value = UpdateStatus.Idle
    }

    /** Caller must collect only while the Activity is RESUMED. Cancellation cancels the HTTP call. */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun whileVisible() {
        val noticeChanges = advanced.settings.map { it.enabled(SettingKey.UPDATE_NOTICES) }
            .distinctUntilChanged()
            .flatMapLatest { enabled ->
                foregroundUpdateTriggers(enabled && productionUpdateEligible(app) &&
                    UpdateNotifications.permitted(app))
            }
        merge(noticeChanges, requests).collectLatest { manual ->
            val enabled = advanced.settings.first().enabled(SettingKey.UPDATE_NOTICES)
            if (channel != UpdateChannel.GITHUB) {
                UpdateNotifications.cancel(app)
                _status.value = if (manual) UpdateStatus.StoreManaged else UpdateStatus.Idle
                return@collectLatest
            }
            if (BuildConfig.DEBUG || !BuildConfig.OFFICIAL_RELEASE) {
                UpdateNotifications.cancel(app)
                _status.value = if (manual) UpdateStatus.TestBuild else UpdateStatus.Idle
                return@collectLatest
            }
            if (!manual && !ForegroundUpdateConditions.allowed(app, enabled)) {
                if (!enabled || !UpdateNotifications.permitted(app)) UpdateNotifications.cancel(app)
                _status.value = UpdateStatus.Idle
                return@collectLatest
            }
            _status.value = UpdateStatus.Checking
            try {
                val release = ReleaseLookup.check(app, manual)
                currentCoroutineContext().ensureActive()
                val stillEnabled = advanced.settings.first().enabled(SettingKey.UPDATE_NOTICES)
                if (!stillEnabled || !UpdateNotifications.permitted(app) || !productionUpdateEligible(app))
                    UpdateNotifications.cancel(app)
                currentCoroutineContext().ensureActive()
                _status.value = when {
                    !manual && !ForegroundUpdateConditions.allowed(app, stillEnabled) -> UpdateStatus.Idle
                    release == null -> if (manual) UpdateStatus.Failed else UpdateStatus.Idle
                    release.code <= BuildConfig.VERSION_CODE -> if (manual) UpdateStatus.Current else UpdateStatus.Idle
                    !UpdatePolicy.shouldOffer(release.code, BuildConfig.VERSION_CODE,
                        preferences.getInt("omitted_code", -1), manual) -> UpdateStatus.Idle
                    else -> UpdateStatus.Available(release)
                }
                // Only the resumed Activity can reach this point. Manual requests remain visual only.
                currentCoroutineContext().ensureActive()
                if (!manual && _status.value is UpdateStatus.Available && release != null &&
                    ForegroundUpdateConditions.allowed(app, stillEnabled)) {
                    UpdateNotifications.post(app, release)
                } else if (release != null && release.code <= BuildConfig.VERSION_CODE) {
                    UpdateNotifications.cancel(app)
                }
            } catch (cancelled: CancellationException) {
                _status.value = UpdateStatus.Idle
                throw cancelled
            } catch (_: Exception) {
                _status.value = if (manual) UpdateStatus.Failed else UpdateStatus.Idle
            }
        }
    }

}
