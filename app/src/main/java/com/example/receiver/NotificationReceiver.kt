package com.example.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity

class NotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val mealType = intent.getStringExtra("meal_type") ?: "Meal"
        val mealMenu = intent.getStringExtra("meal_menu") ?: ""
        if (mealMenu.isEmpty() || mealMenu == "N/A") return // Don't show notifications for empty/missing meals

        val channelId = "mess_menu_notifications"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create the Notification Channel on API 26+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Meal Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifies you about your upcoming mess meals"
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Action when tapping notification
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            mealType.hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val emoji = when (mealType.lowercase()) {
            "breakfast" -> "🥞"
            "lunch" -> "🍛"
            "snacks" -> "☕"
            "dinner" -> "🍽️"
            else -> "🍽️"
        }

        val notificationText = if (mealMenu.length > 80) {
            "${mealMenu.substring(0, 77)}..."
        } else {
            mealMenu
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info) // System fallback icon
            .setContentTitle("$emoji Upcoming $mealType")
            .setContentText("Today's $mealType has $notificationText.")
            .setStyle(NotificationCompat.BigTextStyle().bigText("Today's $mealType has $mealMenu. Tap to view today's complete menu."))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val notificationId = mealType.hashCode() + System.currentTimeMillis().toInt() % 10000
        notificationManager.notify(notificationId, notification)
    }
}
