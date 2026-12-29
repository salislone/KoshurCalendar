package com.sa.kcalendar.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sa.kcalendar.MainActivity
import com.sa.kcalendar.data.model.BroadcastNotification
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

private val Context.notificationDataStore by preferencesDataStore(name = "notification_prefs")

object NotificationHelper {
    private val LAST_SEEN_NOTIF_KEY = stringPreferencesKey("last_seen_broadcast_id")

    suspend fun handleBroadcastNotification(context: Context, broadcast: BroadcastNotification) {
        if (broadcast.id.isEmpty() || !broadcast.isLive) return

        val lastSeenId = context.notificationDataStore.data.map { it[LAST_SEEN_NOTIF_KEY] }.firstOrNull()
        if (lastSeenId == broadcast.id) return // Already displayed

        // Post High-Priority Notification immediately
        showNotification(
            context = context,
            notificationId = broadcast.id.hashCode(),
            title = if (broadcast.title.isNotEmpty()) broadcast.title else "Koshur Calendar Update",
            message = broadcast.body,
            channelId = "live_broadcast_channel_high",
            channelName = "Live Admin Updates"
        )

        // Save as seen
        context.notificationDataStore.edit { it[LAST_SEEN_NOTIF_KEY] = broadcast.id }
    }

    fun showNotification(
        context: Context,
        notificationId: Int,
        title: String,
        message: String,
        channelId: String = "live_broadcast_channel_high",
        channelName: String = "Live Admin Updates"
    ) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Real-time updates from Koshur Calendar Admin"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 250, 250, 250)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(notificationId, notification)
    }
}
