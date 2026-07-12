package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.MenuItem
import com.example.data.model.UserEdit
import com.example.data.model.MealAttendance
import com.example.data.model.FavoriteDish

@Database(
    entities = [MenuItem::class, UserEdit::class, MealAttendance::class, FavoriteDish::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun menuItemDao(): MenuItemDao
    abstract fun userEditDao(): UserEditDao
    abstract fun mealAttendanceDao(): MealAttendanceDao
    abstract fun favoriteDishDao(): FavoriteDishDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mess_menu_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
