package com.sa.kcalendar

import android.app.Application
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

    private val applicationScope = CoroutineScope(SupervisorJob())

    lateinit var database: KCalendarDatabase
    lateinit var repository: KCalendarRepository
    lateinit var remoteConfigRepository: RemoteConfigRepository

    override fun onCreate() {
        super.onCreate()
        
        database = Room.databaseBuilder(
            this,
            KCalendarDatabase::class.java,
            KCalendarDatabase.DATABASE_NAME
        ).fallbackToDestructiveMigration().build()

        repository = KCalendarRepository(database.festivalDao(), database.proverbDao())

        val moshi = Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
            
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
            
        val retrofit = Retrofit.Builder()
            .baseUrl("https://raw.githubusercontent.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            
        val configService = retrofit.create(ConfigService::class.java)
        remoteConfigRepository = RemoteConfigRepository(this, configService, database.festivalDao(), moshi)

        seedDatabase()
        initHijriEngine()
        scheduleNotificationWorker()
    }

    private fun initHijriEngine() {
        applicationScope.launch {
            val config = remoteConfigRepository.getCachedConfig()
            if (config != null) {
                HijriEngine.updateConfig(config.islamicOverrides, config.knownMonthLengths)
            }
        }
    }

    private fun seedDatabase() {
        applicationScope.launch {
            // Check if festivals already exist to avoid heavy re-seeding on every launch
            repository.getAllFestivals().firstOrNull()?.let { existing ->
                if (existing.isNotEmpty()) {
                    // Update engine immediately if we have data
                    initHijriEngine()
                    return@launch 
                }
            }

            // Seed 2026 J&K Holidays
            repository.insertFestivals(listOf(
                // Annexure A: UT Wide Public Holidays
                Festival(name = "Guru Gobind Singh Ji's Birthday", gregorianDate = "2026-01-05", description = "Guru Gobind Singh Ji's Birthday anniversary.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Republic Day", gregorianDate = "2026-01-26", description = "National Day of India.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Shab-i-Miraj*", hijriMonth = 7, hijriDay = 27, description = "Commemorates the Prophet's night journey and ascension.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Mahashivratri (Herath)", gregorianDate = "2026-02-15", description = "Significant festival for Kashmiri Pandits.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Shab-i-Qadr*", hijriMonth = 9, hijriDay = 27, description = "The night when the Quran was first revealed.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Jumat-ul-Vida*", description = "The last Friday of Ramadan.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Nauroz*", gregorianDate = "2026-03-21", description = "Persian New Year.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Eid-ul-Fitr*", hijriMonth = 10, hijriDay = 1, description = "Festival marking the end of Ramadan.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Ramanavami", gregorianDate = "2026-03-26", description = "Birthday of Lord Rama.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Baisakhi", gregorianDate = "2026-04-14", description = "Sikh New Year and harvest festival.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Dr. B.R. Ambedkar Birthday", gregorianDate = "2026-04-14", description = "Birth anniversary of the architect of the Indian Constitution.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Buddha Purnima", gregorianDate = "2026-05-01", description = "Birthday of Gautama Buddha.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Eid-ul-Azha*", hijriMonth = 12, hijriDay = 10, description = "Festival of Sacrifice.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Ashura*", hijriMonth = 1, hijriDay = 10, description = "Day of mourning.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Independence Day", gregorianDate = "2026-08-15", description = "Independence Day of India.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Janmashtami", gregorianDate = "2026-09-04", description = "Birthday of Lord Krishna.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Birthday of Maharaja Hari Singh Ji", gregorianDate = "2026-09-23", description = "Birth anniversary of Maharaja Hari Singh Ji.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Eid-i-Milad-ul-Nabi*", hijriMonth = 3, hijriDay = 12, description = "Prophet's Birthday.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Friday following Eid-i-Milad-ul-Nabi*", hijriMonth = 3, hijriDay = 19, description = "Special prayers following Eid-i-Milad.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Mahatma Gandhi's Birthday", gregorianDate = "2026-10-02", description = "Gandhi Jayanti.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Mahanavami", gregorianDate = "2026-10-20", description = "Ninth day of Navratri.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Dussehra", gregorianDate = "2026-10-20", description = "Victory of good over evil.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Accession Day", gregorianDate = "2026-10-26", description = "Accession of J&K to India.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Diwali", gregorianDate = "2026-11-08", description = "Festival of Lights.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Guru Nanak Dev Ji's Birthday", gregorianDate = "2026-11-24", description = "Birth anniversary of Guru Nanak Dev Ji.", festivalType = FestivalType.ANNEXURE_A),
                Festival(name = "Christmas Day", gregorianDate = "2026-12-25", description = "Christmas.", festivalType = FestivalType.ANNEXURE_A),

                // Annexure B: Provincial Public Holidays
                Festival(name = "Holi", gregorianDate = "2026-03-03", description = "Provincial Holiday (Jammu Province).", festivalType = FestivalType.ANNEXURE_B),
                Festival(name = "1st Navratra", gregorianDate = "2026-03-19", description = "Provincial Holiday (Jammu Province).", festivalType = FestivalType.ANNEXURE_B),
                Festival(name = "Guru Nabha Dass Ji's Birthday", gregorianDate = "2026-04-08", description = "Provincial Holiday (Jammu Province).", festivalType = FestivalType.ANNEXURE_B),
                Festival(name = "Urs Shah-i-Hamdan Sahib", gregorianDate = "2026-05-24", description = "Provincial Holiday (Kashmir Province).", festivalType = FestivalType.ANNEXURE_B),
                Festival(name = "Mela Khir Bhawani", gregorianDate = "2026-06-23", description = "Provincial Holiday (Kashmir Province).", festivalType = FestivalType.ANNEXURE_B),
                Festival(name = "Urs Sheikh Noor-ud-Din Sahib", gregorianDate = "2026-10-09", description = "Provincial Holiday (Kashmir Province).", festivalType = FestivalType.ANNEXURE_B),

                // Annexure C: District Specific Holidays
                Festival(name = "Urs Mir Syed Ali Hamadani", gregorianDate = "2026-06-21", description = "District Specific Holiday (Kulgam).", festivalType = FestivalType.ANNEXURE_C),
                Festival(name = "Urs Shah Asrar-ud-Din Sahib", gregorianDate = "2026-11-10", description = "District Specific Holiday (Kishtwar).", festivalType = FestivalType.ANNEXURE_C),

                // Annexure D: Restricted Holidays
                Festival(name = "Parshuram Jayanti", gregorianDate = "2026-04-19", description = "Restricted Holiday.", festivalType = FestivalType.ANNEXURE_D),
                Festival(name = "Martyr's Day of Guru Arjan Dev Ji", gregorianDate = "2026-06-16", description = "Restricted Holiday.", festivalType = FestivalType.ANNEXURE_D),
                Festival(name = "Kabir Jayanti", gregorianDate = "2026-06-29", description = "Restricted Holiday.", festivalType = FestivalType.ANNEXURE_D),
                Festival(name = "Raksha Bandhan", gregorianDate = "2026-08-28", description = "Restricted Holiday.", festivalType = FestivalType.ANNEXURE_D),
                Festival(name = "Guru Teg Bahadur Ji's Martyrdom Day", gregorianDate = "2026-12-14", description = "Restricted Holiday.", festivalType = FestivalType.ANNEXURE_D)
            ))

            repository.insertProverbs(listOf(
                Proverb(kashmiriText = "Koshur mahaniv banun chu mushkil.", transliteration = "Koshur mahaniv banun chu mushkil.", meaning = "It is difficult to be a (true) Kashmiri."),
                Proverb(kashmiriText = "Yath maali thap, tath maali daph.", transliteration = "Yath maali thap, tath maali daph.", meaning = "Whatever you hold, hold it firmly.")
            ))
            
            // Re-initialize Hijri Engine after seeding
            initHijriEngine()
            
            // Sync with remote server (GitHub) for the latest overrides
            try {
                remoteConfigRepository.syncConfig()
            } catch (e: Exception) {
                // Silently handle sync failure during background seed
            }
        }
    }

    private fun scheduleNotificationWorker() {
        val workRequest = PeriodicWorkRequestBuilder<NotificationWorker>(24, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork("festival_notification_work", ExistingPeriodicWorkPolicy.KEEP, workRequest)
    }
}
