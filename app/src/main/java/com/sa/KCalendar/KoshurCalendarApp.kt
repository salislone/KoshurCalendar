package com.sa.kcalendar

import android.app.Application
import android.util.Log
import androidx.room.Room
import androidx.work.*
import com.sa.kcalendar.data.local.KCalendarDatabase
import com.sa.kcalendar.data.model.Festival
import com.sa.kcalendar.data.model.FestivalType
import com.sa.kcalendar.data.model.Proverb
import com.sa.kcalendar.data.remote.ConfigService
import com.sa.kcalendar.data.repository.KCalendarRepository
import com.sa.kcalendar.data.repository.RemoteConfigRepository
import com.sa.kcalendar.util.HijriEngine
import com.sa.kcalendar.worker.NotificationWorker
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class KoshurCalendarApp : Application() {

    private val TAG = "KoshurApp"
    private val applicationScope = CoroutineScope(SupervisorJob())

    val database: KCalendarDatabase by lazy {
        Room.databaseBuilder(
            this,
            KCalendarDatabase::class.java,
            KCalendarDatabase.DATABASE_NAME
        ).fallbackToDestructiveMigration().build()
    }

    val repository: KCalendarRepository by lazy {
        KCalendarRepository(database.festivalDao(), database.proverbDao())
    }

    val remoteConfigRepository: RemoteConfigRepository by lazy {
        val moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
            
        // Fast 5-second network timeouts for high-speed responsiveness
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "KoshurCalendar-App/1.2.1")
                    .header("Cache-Control", "no-cache")
                    .build()
                chain.proceed(request)
            }
            .build()
            
        val retrofit = Retrofit.Builder()
            .baseUrl("https://raw.githubusercontent.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            
        val configService = retrofit.create(ConfigService::class.java)
        RemoteConfigRepository(this, configService, database.festivalDao(), moshi)
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Application onCreate")
        
        applicationScope.launch {
            try {
                database
                repository
                val configRepo = remoteConfigRepository

                seedDatabase()
                initHijriEngine()
                scheduleAutomatedBackgroundSync()
                
                // Immediate background update on app launch
                configRepo.syncConfig()
            } catch (e: Exception) {
                Log.e(TAG, "Startup init failure", e)
            }
        }
    }

    private fun initHijriEngine() {
        applicationScope.launch {
             try {
                val config = remoteConfigRepository.getCachedConfig()
                if (config != null) {
                    HijriEngine.updateConfig(config.islamicOverrides, config.knownMonthLengths)
                }
            } catch (e: Exception) { }
        }
    }

    private suspend fun seedDatabase() {
        try {
            repository.getAllFestivals().firstOrNull()?.let { existing ->
                if (existing.isNotEmpty()) {
                    val has2027 = existing.any { it.gregorianDate == "2027-01-15" }
                    if (has2027) return
                    database.festivalDao().deleteAllFestivals()
                }
            }
        } catch (e: Exception) { }

        try {
            val h = mutableListOf<Festival>()

            // --- MUSLIM HOLIDAYS (Dynamic Hijri-based for all years) ---
            h.add(Festival(0, "Shab-i-Miraj*", null, null, 7, 27, "Commemorates the Prophet's night journey and ascension. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Shab-i-Qadr*", null, null, 9, 27, "The night when the Quran was first revealed. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Jumat-ul-Vida*", null, null, null, null, "The last Friday of Ramadan. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Eid-ul-Fitr*", null, null, 10, 1, "Festival marking the end of Ramadan. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Eid-ul-Azha*", null, null, 12, 10, "Festival of Sacrifice. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Eid-ul-Azha Day 2*", null, null, 12, 11, "Festival of Sacrifice Day 2. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Ashura*", null, null, 1, 10, "10th Muharram mourning day. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Eid-i-Milad-ul-Nabi*", null, null, 3, 12, "Prophet's Birthday. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Friday following Eid-i-Milad-ul-Nabi*", null, null, null, null, "Special prayers following Eid-i-Milad. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Friday following Shab-i-Miraj*", null, null, null, null, "Provincial Holiday (Kashmir Province).", FestivalType.ANNEXURE_B))
            h.add(Festival(0, "Urs Shah-i-Hamdan Sahib", null, null, 12, 6, "Provincial Holiday (Kashmir Province).", FestivalType.ANNEXURE_B))
            h.add(Festival(0, "Urs Sheikh Noor-ud-Din Sahib", null, null, 4, 26, "Provincial Holiday (Kashmir Province).", FestivalType.ANNEXURE_B))

            // --- 2026 GENERAL & REGIONAL HOLIDAYS ---
            h.add(Festival(0, "Guru Gobind Singh Ji's Birthday", "2026-01-05", null, null, null, "Guru Gobind Singh Ji's Birthday. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Republic Day", "2026-01-26", null, null, null, "National Day of India. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Mahashivratri (Herath)", "2026-02-15", null, null, null, "Kashmiri Pandit Shivratri Festival. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "1st Navratra", "2026-03-19", null, null, null, "Beginning of Navratri. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Nauroz*", "2026-03-21", null, null, null, "Persian New Year. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Ramanavami", "2026-03-26", null, null, null, "Birthday of Lord Rama. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Baisakhi", "2026-04-14", null, null, null, "Harvest festival. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Dr. B.R. Ambedkar Birthday", "2026-04-14", null, null, null, "Birth anniversary of Dr. B.R. Ambedkar. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Buddha Purnima", "2026-05-01", null, null, null, "Birthday of Lord Buddha. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Independence Day", "2026-08-15", null, null, null, "Independence Day of India. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Janmashtami", "2026-09-04", null, null, null, "Birthday of Lord Krishna. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Birthday of Maharaja Hari Singh Ji", "2026-09-23", null, null, null, "Birth anniversary of Maharaja Hari Singh Ji. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Mahatma Gandhi's Birthday", "2026-10-02", null, null, null, "Gandhi Jayanti. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Mahanavami", "2026-10-20", null, null, null, "Ninth day of Navratri. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Dussehra", "2026-10-20", null, null, null, "Victory of good over evil. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Accession Day", "2026-10-26", null, null, null, "Accession of J&K to India. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Diwali", "2026-11-08", null, null, null, "Festival of Lights. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Guru Nanak Dev Ji's Birthday", "2026-11-24", null, null, null, "Guru Nanak Dev Ji Jayanti. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Christmas Day", "2026-12-25", null, null, null, "Christmas Day. (All J&K)", FestivalType.ANNEXURE_A))

            // --- 2027 GENERAL HOLIDAYS ---
            h.add(Festival(0, "Guru Gobind Singh Ji's Birthday", "2027-01-15", null, null, null, "Guru Gobind Singh Ji's Birthday anniversary. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Republic Day", "2027-01-26", null, null, null, "National Day of India. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Mahashivratri (Herath)", "2027-03-06", null, null, null, "Kashmiri Pandit Shivratri Festival. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Nauroz*", "2027-03-21", null, null, null, "Persian New Year. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "1st Navratra", "2027-04-07", null, null, null, "Beginning of Navratri festival. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Baisakhi", "2027-04-14", null, null, null, "Sikh New Year and harvest festival. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Dr. B.R. Ambedkar Birthday", "2027-04-14", null, null, null, "Birth anniversary of Dr. B.R. Ambedkar. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Ramnavami", "2027-04-15", null, null, null, "Birthday of Lord Rama. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Buddha Purnima", "2027-05-20", null, null, null, "Birthday of Gautama Buddha. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Guru Hargobind Ji's Birthday", "2027-07-05", null, null, null, "Birth anniversary of Guru Hargobind Ji. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Independence Day", "2027-08-15", null, null, null, "Independence Day of India. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Janmashtami", "2027-08-25", null, null, null, "Birthday of Lord Krishna. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Birthday of Maharaja Hari Singh Ji", "2027-09-23", null, null, null, "Birth anniversary of Maharaja Hari Singh Ji. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Mahatma Gandhi's Birthday", "2027-10-02", null, null, null, "Gandhi Jayanti. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Mahanavami", "2027-10-08", null, null, null, "Ninth day of Navratri. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Dussehra", "2027-10-09", null, null, null, "Victory of good over evil. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Accession Day", "2027-10-26", null, null, null, "Accession of J&K to India. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Diwali", "2027-10-29", null, null, null, "Festival of Lights. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Guru Nanak Dev Ji's Birthday", "2027-11-14", null, null, null, "Birth anniversary of Guru Nanak Dev Ji. (All J&K)", FestivalType.ANNEXURE_A))
            h.add(Festival(0, "Christmas Day", "2027-12-25", null, null, null, "Christmas Day. (All J&K)", FestivalType.ANNEXURE_A))

            // --- 2027 PROVINCIAL / LOCAL / RESTRICTED HOLIDAYS ---
            h.add(Festival(0, "Lohri", "2027-01-13", null, null, null, "Provincial Holiday (Jammu Province).", FestivalType.ANNEXURE_B))
            h.add(Festival(0, "Shri Guru Ravi Das Ji's Birthday", "2027-02-20", null, null, null, "Provincial Holiday (Jammu Province).", FestivalType.ANNEXURE_B))
            h.add(Festival(0, "Holi", "2027-03-23", null, null, null, "Provincial Holiday (Jammu Province).", FestivalType.ANNEXURE_B))
            h.add(Festival(0, "Mela Khir Bhawani", "2027-06-11", null, null, null, "Provincial Holiday (Kashmir Province).", FestivalType.ANNEXURE_B))

            h.add(Festival(0, "Good Friday", "2027-03-26", null, null, null, "District Specific Holiday (Jammu District).", FestivalType.ANNEXURE_C))
            h.add(Festival(0, "Mela Bahu Fort", "2027-04-15", null, null, null, "District Specific Holiday (Jammu District).", FestivalType.ANNEXURE_C))
            h.add(Festival(0, "Mahavir Jayanti", "2027-04-19", null, null, null, "District Specific Holiday (Jammu District).", FestivalType.ANNEXURE_C))
            h.add(Festival(0, "Sarthal Devi Ji Yatra", "2027-07-11", null, null, null, "District Specific Holiday (Kishtwar District Day 1).", FestivalType.ANNEXURE_C))
            h.add(Festival(0, "Sarthal Devi Ji Yatra Day 2", "2027-07-12", null, null, null, "District Specific Holiday (Kishtwar District Day 2).", FestivalType.ANNEXURE_C))
            h.add(Festival(0, "Kailash Yatra", "2027-08-30", null, null, null, "District Specific Holiday (Bhaderwah & Bhalla Tehsils Day 1).", FestivalType.ANNEXURE_C))
            h.add(Festival(0, "Kailash Yatra Day 2", "2027-08-31", null, null, null, "District Specific Holiday (Bhaderwah & Bhalla Tehsils Day 2).", FestivalType.ANNEXURE_C))
            h.add(Festival(0, "Mela Pat", "2027-09-05", null, null, null, "District Specific Holiday (Bhaderwah & Bhalla Tehsils Day 1).", FestivalType.ANNEXURE_C))
            h.add(Festival(0, "Mela Pat Day 2", "2027-09-06", null, null, null, "District Specific Holiday (Bhaderwah & Bhalla Tehsils Day 2).", FestivalType.ANNEXURE_C))

            h.add(Festival(0, "Parshuram Jayanti", "2027-05-08", null, null, null, "Restricted Holiday (Jammu Province).", FestivalType.ANNEXURE_D))
            h.add(Festival(0, "Kabir Jayanti", "2027-06-18", null, null, null, "Restricted Holiday (Jammu Province).", FestivalType.ANNEXURE_D))
            h.add(Festival(0, "Raksha Bandhan", "2027-08-17", null, null, null, "Restricted Holiday.", FestivalType.ANNEXURE_D))

            repository.insertFestivals(h)

            repository.insertProverbs(listOf(
                Proverb(kashmiriText = "Koshur mahaniv banun chu mushkil.", transliteration = "Koshur mahaniv banun chu mushkil.", meaning = "It is difficult to be a (true) Kashmiri."),
                Proverb(kashmiriText = "Yath maali thap, tath maali daph.", transliteration = "Yath maali thap, tath maali daph.", meaning = "Whatever you hold, hold it firmly.")
            ))
            
            initHijriEngine()
        } catch (e: Exception) {
            Log.e(TAG, "Database seed failure", e)
        }
    }

    private fun scheduleAutomatedBackgroundSync() {
        try {
            // Automated WorkManager Sync every 15 Minutes when Connected
            val syncConstraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = PeriodicWorkRequestBuilder<NotificationWorker>(15, TimeUnit.MINUTES)
                .setConstraints(syncConstraints)
                .build()

            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "realtime_broadcast_sync",
                ExistingPeriodicWorkPolicy.REPLACE,
                workRequest
            )
        } catch (e: Exception) { }
    }
}
