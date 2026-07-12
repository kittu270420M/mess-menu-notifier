package com.example.receiver

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.DatabaseHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class MealAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = DatabaseHelper.getInstance(context)
                val sharedPrefs = context.getSharedPreferences("mess_menu_prefs", Context.MODE_PRIVATE)

                val bTimeStr = sharedPrefs.getString("time_breakfast", "08:00") ?: "08:00"
                val lTimeStr = sharedPrefs.getString("time_lunch", "13:00") ?: "13:00"
                val sTimeStr = sharedPrefs.getString("time_snacks", "17:00") ?: "17:00"
                val dTimeStr = sharedPrefs.getString("time_dinner", "20:00") ?: "20:00"

                val formatter = DateTimeFormatter.ofPattern("HH:mm")
                val bTime = LocalTime.parse(bTimeStr, formatter)
                val lTime = LocalTime.parse(lTimeStr, formatter)
                val sTime = LocalTime.parse(sTimeStr, formatter)
                val dTime = LocalTime.parse(dTimeStr, formatter)

                val now = LocalTime.now()
                var queryDate = LocalDate.now()
                var mealName = "Breakfast"
                var mealTimeStr = bTimeStr

                if (now.isBefore(bTime)) {
                    mealName = "Breakfast"
                    mealTimeStr = formatTo12Hour(bTimeStr)
                } else if (now.isBefore(lTime)) {
                    mealName = "Lunch"
                    mealTimeStr = formatTo12Hour(lTimeStr)
                } else if (now.isBefore(sTime)) {
                    mealName = "Snacks"
                    mealTimeStr = formatTo12Hour(sTimeStr)
                } else if (now.isBefore(dTime)) {
                    mealName = "Dinner"
                    mealTimeStr = formatTo12Hour(dTimeStr)
                } else {
                    mealName = "Breakfast"
                    queryDate = queryDate.plusDays(1)
                    mealTimeStr = formatTo12Hour(bTimeStr)
                }

                val dateStr = queryDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                val menuItem = db.getMenuByDate(dateStr)

                val menuText = when (mealName) {
                    "Breakfast" -> menuItem?.breakfast
                    "Lunch" -> menuItem?.lunch
                    "Snacks" -> menuItem?.snacks
                    "Dinner" -> menuItem?.dinner
                    else -> null
                } ?: "No menu added for $mealName"

                for (appWidgetId in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.meal_widget_layout)
                    views.setTextViewText(R.id.widget_meal_name, mealName)
                    views.setTextViewText(R.id.widget_time, mealTimeStr)
                    views.setTextViewText(R.id.widget_menu_text, menuText)

                    val isToday = queryDate.equals(LocalDate.now())
                    views.setTextViewText(R.id.widget_title, if (isToday) "TODAY'S MEAL" else "TOMORROW'S MEAL")

                    views.setOnClickPendingIntent(R.id.widget_meal_name, pendingIntent)
                    views.setOnClickPendingIntent(R.id.widget_menu_text, pendingIntent)

                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun formatTo12Hour(time24: String): String {
        return try {
            val localTime = LocalTime.parse(time24, DateTimeFormatter.ofPattern("HH:mm"))
            localTime.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.US))
        } catch (e: Exception) {
            time24
        }
    }
}
