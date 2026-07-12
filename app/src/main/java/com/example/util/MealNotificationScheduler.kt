package com.example.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.local.DatabaseHelper
import com.example.data.model.MenuItem
import com.example.receiver.NotificationReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object MealNotificationScheduler {

    private const val TAG = "MealNotificationSched"

    /**
     * Reschedules all meal notification reminders by pulling the menu data directly
     * from our local SQLite database (via DatabaseHelper) to maintain completely offline state.
     */
    fun rescheduleAll(context: Context) {
        Log.d(TAG, "Rescheduling meal notifications by pulling directly from SQLite database...")
        val menuItems = runBlocking(Dispatchers.IO) {
            try {
                DatabaseHelper.getInstance(context).getAllMenus().first()
            } catch (e: Exception) {
                Log.e(TAG, "Error pulling menu data from SQLite Database: ${e.message}")
                emptyList()
            }
        }
        rescheduleAll(context, menuItems)
    }

    fun rescheduleAll(context: Context, menuItems: List<MenuItem>) {
        cancelAll(context)

        val sharedPrefs = context.getSharedPreferences("mess_menu_prefs", Context.MODE_PRIVATE)
        val offsetMinutes = sharedPrefs.getInt("reminder_offset", 15)

        val breakfastTime = sharedPrefs.getString("time_breakfast", "08:00") ?: "08:00"
        val lunchTime = sharedPrefs.getString("time_lunch", "13:00") ?: "13:00"
        val snacksTime = sharedPrefs.getString("time_snacks", "17:00") ?: "17:00"
        val dinnerTime = sharedPrefs.getString("time_dinner", "20:00") ?: "20:00"

        val notifyBreakfast = sharedPrefs.getBoolean("notify_breakfast", true)
        val notifyLunch = sharedPrefs.getBoolean("notify_lunch", true)
        val notifySnacks = sharedPrefs.getBoolean("notify_snacks", true)
        val notifyDinner = sharedPrefs.getBoolean("notify_dinner", true)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = sdf.format(Date())

        // Filter menu items for today and future dates
        val upcomingItems = menuItems.filter { it.date >= todayStr }.take(14) // Limit to next 14 days

        for ((dayOffset, item) in upcomingItems.withIndex()) {
            val meals = listOf(
                MealConfig("Breakfast", item.breakfast, breakfastTime, notifyBreakfast, 0),
                MealConfig("Lunch", item.lunch, lunchTime, notifyLunch, 1),
                MealConfig("Snacks", item.snacks, snacksTime, notifySnacks, 2),
                MealConfig("Dinner", item.dinner, dinnerTime, notifyDinner, 3)
            )

            for (meal in meals) {
                if (!meal.enabled || meal.menuText.isEmpty() || meal.menuText == "N/A") {
                    continue
                }

                val triggerTimeMs = computeTriggerTime(item.date, meal.timeStr, offsetMinutes)
                if (triggerTimeMs > System.currentTimeMillis()) {
                    val requestCode = (dayOffset * 4) + meal.index
                    val intent = Intent(context, NotificationReceiver::class.java).apply {
                        putExtra("meal_type", meal.name)
                        putExtra("meal_menu", meal.menuText)
                    }

                    val pendingIntent = PendingIntent.getBroadcast(
                        context,
                        requestCode,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    try {
                        if (BuildCompat.canScheduleExact(context, alarmManager)) {
                            alarmManager.setExactAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                triggerTimeMs,
                                pendingIntent
                            )
                        } else {
                            alarmManager.set(
                                AlarmManager.RTC_WAKEUP,
                                triggerTimeMs,
                                pendingIntent
                            )
                        }
                        Log.d(TAG, "Scheduled ${meal.name} for ${item.date} at ${meal.timeStr} (code $requestCode)")
                    } catch (e: SecurityException) {
                        // Fallback in case of exact alarm permission revocation
                        alarmManager.set(
                            AlarmManager.RTC_WAKEUP,
                            triggerTimeMs,
                            pendingIntent
                        )
                        Log.e(TAG, "SecurityException scheduling exact alarm, falling back to inexact: ${e.message}")
                    }
                }
            }
        }
    }

    fun cancelAll(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, NotificationReceiver::class.java)

        // Cancel up to 100 possible future codes (14 days * 4 meals is 56)
        for (code in 0..100) {
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
        Log.d(TAG, "Cancelled all previously scheduled alarms")
    }

    private fun computeTriggerTime(dateStr: String, timeStr: String, offsetMinutes: Int): Long {
        val dateParts = dateStr.split("-")
        val timeParts = timeStr.split(":")
        if (dateParts.size != 3 || timeParts.size != 2) return 0L

        val year = dateParts[0].toIntOrNull() ?: return 0L
        val month = dateParts[1].toIntOrNull()?.minus(1) ?: return 0L // 0-indexed
        val day = dateParts[2].toIntOrNull() ?: return 0L

        val hour = timeParts[0].toIntOrNull() ?: return 0L
        val minute = timeParts[1].toIntOrNull() ?: return 0L

        val calendar = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, -offsetMinutes)
        }
        return calendar.timeInMillis
    }

    private data class MealConfig(
        val name: String,
        val menuText: String,
        val timeStr: String,
        val enabled: Boolean,
        val index: Int
    )

    private object BuildCompat {
        fun canScheduleExact(context: Context, alarmManager: AlarmManager): Boolean {
            return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
        }
    }
}
