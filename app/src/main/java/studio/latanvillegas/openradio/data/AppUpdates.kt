package studio.latanvillegas.openradio.data

import android.content.Context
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
    const val INTERVAL = 24L * 60 * 60 * 1000
    private val tagPattern = Regex("^v([1-9][0-9]{0,2})\\.(0|[1-9][0-9]{0,2})\\.(0|[1-9][0-9]{0,2})$")
    fun code(tag: String): Int? {
        val match = tagPattern.matchEntire(tag) ?: return null
        val (major, minor, patch) = match.destructured
        return major.toInt() * 1_000_000 + minor.toInt() * 1000 + patch.toInt()
    }
    fun due(now: Long, last: Long): Boolean = last == 0L || (now >= last && now - last >= INTERVAL)
    fun shouldOffer(releaseCode: Int, installedCode: Int, omittedCode: Int, manual: Boolean): Boolean =
        releaseCode > installedCode && (manual || releaseCode != omittedCode)
    fun parse(json: JSONObject): AppRelease? {
        if (json.optBoolean("draft", true) || json.optBoolean("prerelease", true)) return null
        val tag = json.optString("tag_name")
        val code = code(tag) ?: return null
        if (json.optString("html_url") != "$OPENRADIO_PROJECT/releases/tag/$tag") return null
        val assets = json.optJSONArray("assets") ?: return null
        val names = (0 until assets.length()).mapNotNull { index ->
            assets.optJSONObject(index)?.takeIf { it.optLong("size") > 0 }?.optString("name")
        }
        if ("OpenRadio-$tag.apk" !in names || "OpenRadio-$tag.apk.sha256" !in names) return null
        val notes = json.optString("body").lineSequence().map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") && !it.startsWith("**Full Changelog") }
            .take(3).joinToString("\n").take(500)
        return AppRelease(tag, code, notes)
    }
}

internal enum class UpdateChannel { GITHUB, PLAY, FDROID, OTHER }
internal fun updateChannel(installer: String?): UpdateChannel = when (installer) {
    null, "com.android.packageinstaller", "com.google.android.packageinstaller",
    "com.android.permissioncontroller", "com.google.android.permissioncontroller",
    "com.android.shell", "dev.imranr.obtainium" -> UpdateChannel.GITHUB
    "com.android.vending" -> UpdateChannel.PLAY
    "org.fdroid.fdroid", "com.looker.droidify", "com.machiav3lli.fdroid" -> UpdateChannel.FDROID
    else -> UpdateChannel.OTHER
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
    private val client = OkHttpClient.Builder().connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS).callTimeout(20, TimeUnit.SECONDS)
        .followRedirects(false).followSslRedirects(false).build()

    @Suppress("DEPRECATION")
    val channel: UpdateChannel = runCatching {
        updateChannel(if (Build.VERSION.SDK_INT >= 30)
            app.packageManager.getInstallSourceInfo(app.packageName).installingPackageName
        else app.packageManager.getInstallerPackageName(app.packageName))
    }.getOrDefault(UpdateChannel.OTHER)

    val storeUrl: String? get() = when (channel) {
        UpdateChannel.PLAY -> "market://details?id=${app.packageName}"
        // F-Droid clients can use independent repositories; do not assume a listing in the official index.
        UpdateChannel.FDROID -> null
        else -> null
    }

    fun requestManual() { requests.tryEmit(true) }

    fun omit(release: AppRelease) {
        preferences.edit().putInt("omitted_code", release.code).apply()
        _status.value = UpdateStatus.Idle
    }

    /** Caller must collect only while the Activity is STARTED. Cancellation cancels the HTTP call. */
    suspend fun whileVisible() {
        val noticeChanges = advanced.settings.map { it.enabled(SettingKey.UPDATE_NOTICES) }
            .distinctUntilChanged().map { false }
        merge(noticeChanges, requests).collectLatest { manual ->
            val enabled = advanced.settings.first().enabled(SettingKey.UPDATE_NOTICES)
            if (!manual && !enabled) {
                _status.value = UpdateStatus.Idle
                return@collectLatest
            }
            if (channel != UpdateChannel.GITHUB) {
                if (manual) _status.value = UpdateStatus.StoreManaged
                return@collectLatest
            }
            if (BuildConfig.DEBUG || !BuildConfig.OFFICIAL_RELEASE) {
                if (manual) _status.value = UpdateStatus.TestBuild
                return@collectLatest
            }
            val now = System.currentTimeMillis()
            if (!manual && !UpdatePolicy.due(now, preferences.getLong("last_attempt", 0L))) return@collectLatest
            preferences.edit().putLong("last_attempt", now).apply()
            _status.value = UpdateStatus.Checking
            try {
                val release = fetch()
                currentCoroutineContext().ensureActive()
                val stillEnabled = advanced.settings.first().enabled(SettingKey.UPDATE_NOTICES)
                _status.value = when {
                    !manual && !stillEnabled -> UpdateStatus.Idle
                    release == null -> if (manual) UpdateStatus.Failed else UpdateStatus.Idle
                    release.code <= BuildConfig.VERSION_CODE -> if (manual) UpdateStatus.Current else UpdateStatus.Idle
                    !UpdatePolicy.shouldOffer(release.code, BuildConfig.VERSION_CODE,
                        preferences.getInt("omitted_code", -1), manual) -> UpdateStatus.Idle
                    else -> UpdateStatus.Available(release)
                }
            } catch (cancelled: CancellationException) {
                _status.value = UpdateStatus.Idle
                throw cancelled
            } catch (_: Exception) {
                _status.value = if (manual) UpdateStatus.Failed else UpdateStatus.Idle
            }
        }
    }

    private suspend fun fetch(): AppRelease? = suspendCancellableCoroutine { continuation ->
        val call = client.newCall(Request.Builder()
            .url("https://api.github.com/repos/latanvillegas/Radio-Escucha/releases/latest")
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
                        UpdatePolicy.parse(JSONObject(source.readUtf8()))
                    }
                    if (continuation.isActive) continuation.resume(result)
                } catch (error: Exception) {
                    if (continuation.isActive) continuation.resumeWithException(error)
                }
            }
        })
    }
}
