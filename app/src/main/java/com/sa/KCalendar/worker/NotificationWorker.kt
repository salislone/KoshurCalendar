package com.sa.kcalendar.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sa.kcalendar.KoshurCalendarApp
import com.sa.kcalendar.data.model.Festival
import com.sa.kcalendar.util.HijriEngine
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

class NotificationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as KoshurCalendarApp
        val repository = app.repository
        val remoteConfigRepository = app.remoteConfigRepository
        
        return try {
            // Background Remote Config & Live Push Broadcast Sync
            remoteConfigRepository.syncConfig()

            val festivals = repository.getAllFestivals().first()
            val today = LocalDate.now()
            
            festivals.forEach { festival ->
                festival.gregorianDate?.let { dateStr ->
                    try {
                        val festivalDate = if (dateStr.length == 5) {
                            LocalDate.parse("${today.year}-$dateStr")
                        } else {
                            LocalDate.parse(dateStr)
                        }
                        
                        val daysUntil = ChronoUnit.DAYS.between(today, festivalDate)
                        
                        if (daysUntil in 0..2) {
                            showNotification(festival, festivalDate)
                        }
                    } catch (e: Exception) {
                        if (dateStr.length == 5 && dateStr.startsWith("01")) {
                             try {
                                val nextYearDate = LocalDate.parse("${today.year + 1}-$dateStr")
                                val daysUntil = ChronoUnit.DAYS.between(today, nextYearDate)
                                if (daysUntil in 0..2) {
                                    showNotification(festival, nextYearDate)
                                }
                             } catch (e2: Exception) { }
                        }
                    }
                }
            }
            
            // Check for Hijri sync prompt (29th or 30th of Hijri month)
            val hijriToday = HijriEngine.getIslamicForGregorian(today)
            if (hijriToday.day >= 29) {
                showSyncNotification(hijriToday)
            }
            
            Result.success()
        } catch (e: Exception) {
            Result.failure()
        }
    }

    private fun showNotification(festival: Festival, date: LocalDate) {
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "festival_notifications"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Festival Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle("Upcoming Festival: ${festival.name}")
            .setContentText("Celebrated on ${date.format(DateTimeFormatter.ofPattern("dd MMM yyyy"))}. ${festival.description}")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(festival.id, notification)
    }

    private fun showSyncNotification(hijriDate: HijriEngine.HijriDate) {
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "sync_notifications"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Lunar Sync Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(channel)
        }

        val monthName = HijriEngine.getMonthName(hijriDate.month)
        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle("Lunar Update Check")
            .setContentText("It's the ${hijriDate.day} of $monthName. Sync now to confirm the new month's start.")
            .setSmallIcon(android.R.drawable.ic_popup_sync)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(999, notification)
    }
}
