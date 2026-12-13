package studio.latanvillegas.openradio.ui

import studio.latanvillegas.openradio.data.AdvancedPreferences
import studio.latanvillegas.openradio.data.AdvancedSettings
import studio.latanvillegas.openradio.data.SettingKey
import studio.latanvillegas.openradio.data.DiscoverCacheManager
import studio.latanvillegas.openradio.util.LogoImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import studio.latanvillegas.openradio.data.AppFontSize
import studio.latanvillegas.openradio.data.AppIconSize
import studio.latanvillegas.openradio.data.AppTheme
import studio.latanvillegas.openradio.data.RadioRepository
import studio.latanvillegas.openradio.data.RadioStation
import studio.latanvillegas.openradio.data.StationTransfer
import kotlinx.coroutines.CancellationException
import studio.latanvillegas.openradio.data.ThemePreferences
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

class SettingsViewModel(
    application: Application,
    private val repository: RadioRepository
) : AndroidViewModel(application) {

    private val advancedPreferences = AdvancedPreferences(application)
    val advancedSettings = advancedPreferences.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AdvancedSettings())
    private val _cacheStatus = MutableStateFlow<Boolean?>(null)
    val cacheStatus = _cacheStatus.asStateFlow()
    private val _cacheBusy = MutableStateFlow(false)
    val cacheBusy = _cacheBusy.asStateFlow()
    private val _storageUsage = MutableStateFlow<studio.latanvillegas.openradio.data.SettingsStorageUsage?>(null)
    val storageUsage = _storageUsage.asStateFlow()

    fun refreshStorage() {
        viewModelScope.launch {
            _storageUsage.value = withContext(Dispatchers.IO) {
                runCatching { studio.latanvillegas.openradio.data.SettingsStorageUsage.measure(getApplication<Application>()) }.getOrNull()
            }
        }
    }

    fun setAdvanced(key: SettingKey, value: String) {
        viewModelScope.launch { advancedPreferences.set(key, value) }
    }

    internal suspend fun savePaletteLibrary(expected: String, updated: String) {
        val key = SettingKey.PALETTE_LIBRARY.storageKey.name
        studio.latanvillegas.openradio.data.SettingsBackup.apply(getApplication<Application>(),
            mapOf(key to updated), expected = mapOf(key to expected))
    }

    fun resetPreferences(onComplete: () -> Unit) {
        viewModelScope.launch {
            advancedPreferences.reset()
            onComplete()
        }
    }

    fun clearCaches() {
        if (_cacheBusy.value) return
        _cacheBusy.value = true
        viewModelScope.launch {
            _cacheStatus.value = null
            try {
                _cacheStatus.value = withContext(Dispatchers.IO) {
                    runCatching {
                        val app = getApplication<Application>()
                        DiscoverCacheManager.clear(app)
                        val loader = LogoImageLoader.get(app)
                        loader.memoryCache?.clear()
                        loader.diskCache?.clear()
                    }.isSuccess
                }
                refreshStorage()
            } finally {
                _cacheBusy.value = false
            }
        }
    }

    private val themePreferences = ThemePreferences(application)
    val stationAnimationsEnabled: StateFlow<Boolean> = themePreferences.stationAnimationsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    fun setStationAnimationsEnabled(enabled: Boolean) {
        viewModelScope.launch { themePreferences.setStationAnimationsEnabled(enabled) }
    }

    val appTheme: StateFlow<AppTheme> = themePreferences.themeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppTheme.COSMICO
        )

    val appFontSize: StateFlow<AppFontSize> = themePreferences.fontSizeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppFontSize.NORMAL
        )

    val appIconSize: StateFlow<AppIconSize> = themePreferences.iconSizeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppIconSize.NORMAL
        )

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()
    private val listType = Types.newParameterizedType(List::class.java, RadioStation::class.java)
    private val adapter = moshi.adapter<List<RadioStation>>(listType)

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch {
            themePreferences.setTheme(theme)
        }
    }

    fun setFontSize(fontSize: AppFontSize) {
        viewModelScope.launch {
            themePreferences.setFontSize(fontSize)
        }
    }

    fun setIconSize(iconSize: AppIconSize) {
        viewModelScope.launch {
            themePreferences.setIconSize(iconSize)
        }
    }

    fun exportFavorites(context: Context, onComplete: (File?) -> Unit) {
        viewModelScope.launch {
            try {
                val favorites = repository.allStations.first().filter { it.isFavorite }
                val json = adapter.toJson(favorites)
                val file = withContext(Dispatchers.IO) {
                    val directory = File(context.cacheDir, "shared_exports")
                    check(directory.isDirectory || directory.mkdirs())
                    File.createTempFile("favorites-", ".json", directory).also { export ->
                        FileOutputStream(export).use { it.write(json.toByteArray(Charsets.UTF_8)) }
                    }
                }
                onComplete(file)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                onComplete(null)
            }
        }
    }

    fun exportFavorites(context: Context, uri: Uri, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            try {
                val favorites = repository.allStations.first().filter { it.isFavorite }
                val json = adapter.toJson(favorites)
                withContext(Dispatchers.IO) {
                    requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use {
                        it.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
                onComplete(true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                onComplete(false)
            }
        }
    }

    fun importFavorites(context: Context, uri: Uri, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val json = requireNotNull(context.contentResolver.openInputStream(uri)).use(StationTransfer::readText)
                    StationTransfer.importFavorites(repository, StationTransfer.decode(json, adapter))
                }
                onComplete(true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                onComplete(false)
            }
        }
    }
}

class SettingsViewModelFactory(
    private val application: Application,
    private val repository: RadioRepository
) : androidx.lifecycle.ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        return SettingsViewModel(application, repository) as T
    }
}
