package com.sa.kcalendar.data.repository

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sa.kcalendar.data.local.dao.FestivalDao
import com.sa.kcalendar.data.local.entity.FestivalEntity
import com.sa.kcalendar.data.model.Festival
import com.sa.kcalendar.data.model.RemoteConfig
import com.sa.kcalendar.data.remote.ConfigService
import com.sa.kcalendar.util.HijriEngine
import com.squareup.moshi.JsonReader
import com.squareup.moshi.Moshi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import okio.Buffer
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val Context.dataStore by preferencesDataStore(name = "remote_config")

sealed class SyncResult {
    object Idle : SyncResult()
    object Syncing : SyncResult()
    data class Success(val info: String) : SyncResult()
    data class Error(val message: String) : SyncResult()
}

class RemoteConfigRepository(
    private val context: Context,
    private val configService: ConfigService,
    private val festivalDao: FestivalDao,
    private val moshi: Moshi
) {
    private val TAG = "RemoteConfigRepo"
    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val configKey = stringPreferencesKey("cached_config")
    private val adapter = moshi.adapter(RemoteConfig::class.java)

    private val baseUrls = listOf(
        "https://raw.githubusercontent.com/salone1/JKCalendarApp/main/config.json",
        "https://raw.githubusercontent.com/salone1/jkcalendarapp/main/config.json"
    )

    private val _remoteConfigFlow = MutableStateFlow<RemoteConfig?>(null)
    val remoteConfig: StateFlow<RemoteConfig?> = _remoteConfigFlow.asStateFlow()

    private val _syncStatus = MutableStateFlow<SyncResult>(SyncResult.Idle)
    val syncStatus: StateFlow<SyncResult> = _syncStatus.asStateFlow()

    init {
        // Authoritative Initialization
        repositoryScope.launch {
            context.dataStore.data.map { it[configKey] }.collect { cachedJson ->
                if (cachedJson != null) {
                    try {
                        val config = adapter.fromJson(cachedJson)
                        if (config != null) {
                            Log.d(TAG, "Persistence found. Applying logic version: ${config.lastUpdated}")
                            // Ensure Engine is initialized with cached overrides immediately
                            HijriEngine.updateConfig(config.islamicOverrides, config.knownMonthLengths)
                            _remoteConfigFlow.value = config
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Cache decode failed", e)
                    }
                }
            }
        }
    }

    suspend fun syncConfig(): Result<RemoteConfig> {
        _syncStatus.value = SyncResult.Syncing
        
        return try {
            val url = baseUrls.first()
            val timestampedUrl = "$url?t=${System.currentTimeMillis() / 60000}"
            val response = configService.getConfig(timestampedUrl)
            processConfig(response.string())
        } catch (e: Exception) {
            Log.w(TAG, "Primary sync failed, trying mirrors: ${e.message}")
            syncMirrors()
        }
    }

    private suspend fun syncMirrors(): Result<RemoteConfig> {
        var lastError: Exception? = null
        for (url in baseUrls.drop(1)) {
            try {
                val response = configService.getConfig("$url?t=${System.currentTimeMillis() / 60000}")
                return processConfig(response.string())
            } catch (e: Exception) {
                lastError = e
            }
        }
        val errMsg = lastError?.localizedMessage ?: "Sync failed"
        _syncStatus.value = SyncResult.Error(errMsg)
        return Result.failure(lastError ?: Exception(errMsg))
    }

    private suspend fun processConfig(jsonString: String): Result<RemoteConfig> {
        try {
            val reader = JsonReader.of(Buffer().writeUtf8(jsonString))
            reader.isLenient = true
            
            var mergedConfig: RemoteConfig? = null
            
            // Handle potentially multiple top-level JSON objects (lenient mode)
            while (reader.peek() != JsonReader.Token.END_DOCUMENT) {
                val part = try {
                    adapter.fromJson(reader)
                } catch (e: Exception) {
                    Log.e(TAG, "Partial parse error: ${e.message}")
                    null
                }
                
                if (part != null) {
                    if (mergedConfig == null) {
                        mergedConfig = part
                    } else {
                        // Merge fields from subsequent JSON objects
                        mergedConfig = mergedConfig.copy(
                            lastUpdated = if (part.lastUpdated.isNotEmpty()) part.lastUpdated else mergedConfig.lastUpdated,
                            adminMessage = part.adminMessage ?: mergedConfig.adminMessage,
                            greetings = (mergedConfig.greetings + part.greetings).distinctBy { it.title + it.date },
                            islamicOverrides = (mergedConfig.islamicOverrides + part.islamicOverrides).distinctBy { it.gregorianDate },
                            knownMonthLengths = mergedConfig.knownMonthLengths + part.knownMonthLengths,
                            festivals = (mergedConfig.festivals + part.festivals).distinctBy { it.name + it.gregorianDate },
                            donateUrl = if (part.donateUrl.isNotEmpty() && part.donateUrl != "https://github.com/salone1/jkcalendarapp") part.donateUrl else mergedConfig.donateUrl,
                            feedbackEmail = if (part.feedbackEmail.isNotEmpty() && part.feedbackEmail != "lonesalis4@gmail.com") part.feedbackEmail else mergedConfig.feedbackEmail,
                            adminEmail = part.adminEmail ?: mergedConfig.adminEmail,
                            portfolioUrl = if (part.portfolioUrl.isNotEmpty() && part.portfolioUrl != "https://github.com/salone1") part.portfolioUrl else mergedConfig.portfolioUrl
                        )
                    }
                } else if (reader.peek() != JsonReader.Token.END_DOCUMENT) {
                    reader.skipValue() // Skip invalid parts to keep moving
                }
            }

            val config = mergedConfig ?: throw Exception("JSON parse returned null")

            // Check if version is actually newer
            val current = _remoteConfigFlow.value
            if (current != null && current.lastUpdated == config.lastUpdated && config.festivals.isEmpty()) {
                Log.d(TAG, "Config is already up-to-date")
                _syncStatus.value = SyncResult.Success("Up-to-date")
                return Result.success(current)
            }

            // Validate Hijri overrides before applying
            try {
                HijriEngine.updateConfig(config.islamicOverrides, config.knownMonthLengths)
            } catch (e: Exception) {
                Log.e(TAG, "Invalid Hijri Config in remote: ${e.message}")
            }

            if (config.festivals.isNotEmpty()) {
                festivalDao.deleteAllFestivals()
                festivalDao.insertFestivals(config.festivals.map { it.toEntity() })
            }

            val updatedConfig = config.copy(
                lastUpdated = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
            )
            
            val json = adapter.toJson(updatedConfig)
            context.dataStore.edit { preferences ->
                preferences[configKey] = json
            }
            
            _remoteConfigFlow.value = updatedConfig
            _syncStatus.value = SyncResult.Success("Sync Successful!")
            return Result.success(updatedConfig)
        } catch (e: Exception) {
            Log.e(TAG, "Processing failed", e)
            _syncStatus.value = SyncResult.Error("Processing Error: ${e.message}")
            return Result.failure(e)
        }
    }

    fun clearSyncStatus() {
        _syncStatus.value = SyncResult.Idle
    }

    private fun Festival.toEntity() = FestivalEntity(
        id = id,
        name = name,
        gregorianDate = gregorianDate,
        hijriMonth = hijriMonth,
        hijriDay = hijriDay,
        description = description,
        festivalType = festivalType
    )

    suspend fun getCachedConfig(): RemoteConfig? = _remoteConfigFlow.value
}
