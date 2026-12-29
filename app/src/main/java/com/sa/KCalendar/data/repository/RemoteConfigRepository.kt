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
import com.sa.kcalendar.util.NotificationHelper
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
    private val adapter = moshi.adapter(RemoteConfig::class.java).lenient()

    // Primary: Google Sheets Apps Script API / JSON. Secondary Fallback: GitHub Raw JSON
    private val GOOGLE_SHEETS_URL = "https://script.google.com/macros/s/AKfycbyY362P9qb3K_4C8yPww_JnXE45s3fW785cHrX63elqZKbAR_ztir0fvhblGoRna3-ZxQ/exec"
    private val CONFIG_URL = "https://raw.githubusercontent.com/salone1/JKCalendarApp/refs/heads/main/config.json"
    private val FESTIVALS_URL = "https://raw.githubusercontent.com/salone1/JKCalendarApp/refs/heads/main/festivals.json"

    private val _remoteConfigFlow = MutableStateFlow<RemoteConfig?>(null)
    val remoteConfig: StateFlow<RemoteConfig?> = _remoteConfigFlow.asStateFlow()

    private val _syncStatus = MutableStateFlow<SyncResult>(SyncResult.Idle)
    val syncStatus: StateFlow<SyncResult> = _syncStatus.asStateFlow()

    init {
        // Load persistence
        repositoryScope.launch {
            context.dataStore.data.map { it[configKey] }.firstOrNull()?.let { cachedJson ->
                try {
                    val config = adapter.fromJson(cachedJson)
                    if (config != null) {
                        applyEngineUpdate(config)
                        _remoteConfigFlow.value = config
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Cache load failed", e)
                }
            }
        }
    }

    suspend fun syncConfig(): Result<RemoteConfig> {
        if (!com.sa.kcalendar.util.NetworkUtils.isNetworkAvailable(context)) {
            _syncStatus.value = SyncResult.Error("No internet connection")
            return Result.failure(Exception("No network"))
        }

        _syncStatus.value = SyncResult.Syncing
        
        return try {
            val timestamp = System.currentTimeMillis()
            
            // 1. Fetch Config (Attempt Google Sheets first, fallback to GitHub)
            val parsedConfig = try {
                configService.getAppConfig("$GOOGLE_SHEETS_URL?action=getConfig&t=$timestamp")
            } catch (e: Exception) {
                Log.w(TAG, "Google Sheets fetch failed, trying GitHub fallback: ${e.message}")
                try {
                    configService.getAppConfig("$CONFIG_URL?t=$timestamp")
                } catch (e2: Exception) {
                    val response = configService.getRawResponse("$CONFIG_URL?t=$timestamp")
                    val rawConfig = response.string().trim()
                    parseLenientConfig(rawConfig) ?: throw e2
                }
            }
            
            // 2. Fetch Festivals (Optional, won't stop sync if it fails)
            try {
                val remoteFestivals = configService.getExtraFestivals("$FESTIVALS_URL?t=$timestamp")
                if (remoteFestivals.isNotEmpty()) {
                    festivalDao.deleteAllFestivals()
                    val combined = (remoteFestivals + parsedConfig.festivals).distinctBy { 
                        it.name + (it.gregorianDate ?: "") + (it.hijriDate ?: "") + (it.hijriMonth ?: 0) + (it.hijriDay ?: 0)
                    }
                    festivalDao.insertFestivals(combined.map { it.toEntity() })
                }
            } catch (e: Exception) {
                Log.w(TAG, "Optional festivals sync failed: ${e.message}")
            }

            // 3. Apply Engine Logic
            applyEngineUpdate(parsedConfig)

            // 4. Trigger Live Broadcast Notification if present
            parsedConfig.broadcastNotification?.let { broadcast ->
                NotificationHelper.handleBroadcastNotification(context, broadcast)
            }

            // 5. Update Persistence
            val finalizedConfig = parsedConfig.copy(
                lastUpdated = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
            )
            val jsonToCache = adapter.toJson(finalizedConfig)
            context.dataStore.edit { it[configKey] = jsonToCache }
            
            _remoteConfigFlow.value = finalizedConfig
            _syncStatus.value = SyncResult.Success("Update complete!")
            Result.success(finalizedConfig)
            
        } catch (e: Exception) {
            Log.e(TAG, "Sync process failed", e)
            val errorMsg = when {
                e is java.net.UnknownHostException -> "Server not reachable"
                e is java.net.SocketTimeoutException -> "Connection timed out"
                e is retrofit2.HttpException -> "Server error: ${e.code()}"
                e is com.squareup.moshi.JsonDataException -> "Data format error"
                else -> e.localizedMessage ?: "Sync failed"
            }
            _syncStatus.value = SyncResult.Error(errorMsg)
            Result.failure(e)
        }
    }

    private fun parseLenientConfig(jsonString: String): RemoteConfig? {
        if (jsonString.isEmpty()) return null
        
        val reader = JsonReader.of(Buffer().writeUtf8(jsonString))
        reader.isLenient = true
        
        var merged = RemoteConfig()
        var found = false
        
        try {
            while (reader.peek() != JsonReader.Token.END_DOCUMENT) {
                val part = try { adapter.fromJson(reader) } catch (e: Exception) { null }
                if (part != null) {
                    found = true
                    merged = mergeConfigs(merged, part)
                } else if (reader.peek() != JsonReader.Token.END_DOCUMENT) {
                    reader.skipValue()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Streaming parse error", e)
        }
        
        return if (found) merged else null
    }

    private fun mergeConfigs(base: RemoteConfig, update: RemoteConfig): RemoteConfig {
        return base.copy(
            lastUpdated = if (update.lastUpdated.isNotEmpty()) update.lastUpdated else base.lastUpdated,
            adminMessage = update.adminMessage ?: base.adminMessage,
            broadcastNotification = update.broadcastNotification ?: base.broadcastNotification,
            greetings = if (update.greetings.isNotEmpty()) (base.greetings + update.greetings).distinctBy { it.title + it.date } else base.greetings,
            islamicOverrides = if (update.islamicOverrides.isNotEmpty()) (base.islamicOverrides + update.islamicOverrides).distinctBy { it.gregorianDate } else base.islamicOverrides,
            knownMonthLengths = base.knownMonthLengths + update.knownMonthLengths,
            festivals = if (update.festivals.isNotEmpty()) (base.festivals + update.festivals).distinctBy { it.name + it.gregorianDate } else base.festivals,
            donateUrl = if (update.donateUrl.isNotEmpty() && !update.donateUrl.contains("github.com/salone1")) update.donateUrl else base.donateUrl,
            portfolioUrl = if (update.portfolioUrl.isNotEmpty() && !update.portfolioUrl.contains("github.com/salone1")) update.portfolioUrl else base.portfolioUrl,
            feedbackEmail = if (update.feedbackEmail.isNotEmpty()) update.feedbackEmail else base.feedbackEmail,
            adminEmail = update.adminEmail ?: base.adminEmail
        )
    }

    private fun applyEngineUpdate(config: RemoteConfig) {
        try {
            HijriEngine.updateConfig(config.islamicOverrides, config.knownMonthLengths)
        } catch (e: Exception) {
            Log.e(TAG, "Engine logical update failed (skipping logic update)", e)
        }
    }

    fun clearSyncStatus() { _syncStatus.value = SyncResult.Idle }

    private fun Festival.toEntity() = FestivalEntity(
        id = id, name = name, gregorianDate = gregorianDate, 
        hijriDate = hijriDate, hijriMonth = hijriMonth, 
        hijriDay = hijriDay, description = description, festivalType = festivalType
    )

    suspend fun getCachedConfig(): RemoteConfig? = _remoteConfigFlow.value
}
