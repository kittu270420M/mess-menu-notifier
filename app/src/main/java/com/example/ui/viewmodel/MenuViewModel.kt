package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.DatabaseHelper
import com.example.data.model.MenuItem
import com.example.data.model.MealAttendance
import com.example.data.model.FavoriteDish
import com.example.data.parser.XlsxParser
import com.example.data.repository.MenuRepository
import com.example.util.MealNotificationScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed class UploadState {
    object Idle : UploadState()
    object Loading : UploadState()
    data class Success(val count: Int) : UploadState()
    data class Error(val message: String) : UploadState()
}

class MenuViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: MenuRepository
    private val dbHelper = DatabaseHelper.getInstance(application)

    val allMenuItems: StateFlow<List<MenuItem>>
    val allAttendances: StateFlow<List<MealAttendance>>
    val allFavorites: StateFlow<List<FavoriteDish>>

    private val _uploadState = MutableStateFlow<UploadState>(UploadState.Idle)
    val uploadState: StateFlow<UploadState> = _uploadState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<MenuItem>>

    private val _selectedDate = MutableStateFlow("")
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    // Map of favorite dishes for instant lookup
    private val _favoriteStatusMap = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val favoriteStatusMap: StateFlow<Map<String, Boolean>> = _favoriteStatusMap.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = MenuRepository(database.menuItemDao())

        allMenuItems = repository.allMenuItems.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allAttendances = dbHelper.getAllAttendances().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allFavorites = dbHelper.getAllFavorites().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        viewModelScope.launch {
            allFavorites.collect { favorites ->
                _favoriteStatusMap.value = favorites.associate { it.dishName.lowercase().trim() to true }
            }
        }

        // Reset selected date to today by default
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        _selectedDate.value = sdf.format(Date())

        @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
        searchResults = _searchQuery.flatMapLatest { query ->
            if (query.isBlank()) {
                repository.allMenuItems
            } else {
                repository.searchMenuItems(query)
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        prePopulateDefaultMenuIfNeeded()
    }

    val selectedDateMenu: StateFlow<MenuItem?> = combine(allMenuItems, _selectedDate) { items, date ->
        items.find { it.date == date }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    fun selectDate(dateStr: String) {
        _selectedDate.value = dateStr
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun uploadExcel(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _uploadState.value = UploadState.Loading
            try {
                // Parse Excel file completely offline using our custom parser
                val parsedItems = XlsxParser.parse(context, uri)

                // Save to Room Database
                repository.clearAll()
                repository.insertAll(parsedItems)

                // Reschedule notifications automatically from local SQLite database
                MealNotificationScheduler.rescheduleAll(context)

                _uploadState.value = UploadState.Success(parsedItems.size)
            } catch (e: Exception) {
                _uploadState.value = UploadState.Error(e.message ?: "Failed to parse Excel file.")
            }
        }
    }

    fun clearUploadState() {
        _uploadState.value = UploadState.Idle
    }

    // ==========================================
    // MEAL ATTENDANCE METHODS
    // ==========================================

    fun toggleAttendance(date: String, mealType: String, status: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = dbHelper.getAttendance(date, mealType)
            if (existing != null) {
                if (existing.status == status) {
                    // Tapping the same status deselects it (removes the choice)
                    dbHelper.deleteAttendance(date, mealType)
                } else {
                    // Update to new status
                    dbHelper.insertAttendance(existing.copy(status = status, timestamp = System.currentTimeMillis()))
                }
            } else {
                // Insert brand new attendance record
                dbHelper.insertAttendance(
                    MealAttendance(
                        date = date,
                        mealType = mealType,
                        status = status
                    )
                )
            }
        }
    }

    // ==========================================
    // FAVORITES METHODS
    // ==========================================

    fun toggleFavorite(dishName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val cleanName = dishName.trim()
            if (cleanName.isEmpty()) return@launch
            val key = cleanName.lowercase().trim()
            if (_favoriteStatusMap.value[key] == true) {
                dbHelper.deleteFavoriteByName(cleanName)
            } else {
                dbHelper.insertFavorite(FavoriteDish(dishName = cleanName))
            }
        }
    }

    fun isDishFavorite(dishName: String): Boolean {
        val key = dishName.trim().lowercase()
        return _favoriteStatusMap.value[key] == true
    }

    // ==========================================
    // DATABASE BACKUP & RESTORE METHODS
    // ==========================================

    fun exportDatabase(context: Context, uri: Uri, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Ensure any pending WAL commits are written
                val database = AppDatabase.getDatabase(context)
                database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").close()

                val dbFile = context.getDatabasePath("mess_menu_database")
                if (!dbFile.exists()) {
                    throw Exception("Database does not exist yet. Please upload a menu first.")
                }

                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    dbFile.inputStream().use { inputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
                viewModelScope.launch(Dispatchers.Main) {
                    onSuccess()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                viewModelScope.launch(Dispatchers.Main) {
                    onError(e.message ?: "Failed to export database.")
                }
            }
        }
    }

    fun importDatabase(context: Context, uri: Uri, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Close current database connections safely
                val database = AppDatabase.getDatabase(context)
                database.close()

                val dbFile = context.getDatabasePath("mess_menu_database")
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    dbFile.outputStream().use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }

                // Re-open and verify database state, triggers re-creation
                val newDb = AppDatabase.getDatabase(context)
                newDb.menuItemDao().getCount() // Simple query to trigger verification

                // Reschedule notifications based on the imported database
                MealNotificationScheduler.rescheduleAll(context)

                viewModelScope.launch(Dispatchers.Main) {
                    onSuccess()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                viewModelScope.launch(Dispatchers.Main) {
                    onError(e.message ?: "Failed to import database. Ensure it is a valid backup file.")
                }
            }
        }
    }

    fun resetApp(context: Context, onCompleted: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Clear SQLite tables
                dbHelper.deleteAllMenus()
                dbHelper.deleteAllUserEdits()
                dbHelper.deleteAllAttendances()
                dbHelper.deleteAllFavorites()

                // Cancel all active alarms
                MealNotificationScheduler.cancelAll(context)

                // Clear Shared Preferences values
                val sharedPrefs = context.getSharedPreferences("mess_menu_prefs", Context.MODE_PRIVATE)
                sharedPrefs.edit().clear().apply()

                viewModelScope.launch(Dispatchers.Main) {
                    onCompleted()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun clearMenu(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAll()
            MealNotificationScheduler.cancelAll(context)
        }
    }

    fun rescheduleNotifications(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            MealNotificationScheduler.rescheduleAll(context)
        }
    }

    fun updateMenuItem(context: Context, updatedItem: MenuItem) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertAll(listOf(updatedItem))
            // Reschedule notifications for the updated menu item automatically from SQLite database
            MealNotificationScheduler.rescheduleAll(context)
        }
    }

    private fun prePopulateDefaultMenuIfNeeded() {
        viewModelScope.launch(Dispatchers.IO) {
            val count = repository.getCount()
            if (count == 0) {
                val defaultItems = generateDefaultMenuItems()
                repository.insertAll(defaultItems)
            }
        }
    }

    private fun generateDefaultMenuItems(): List<MenuItem> {
        val items = mutableListOf<MenuItem>()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFormat = SimpleDateFormat("EEEE", Locale.US)

        // Generate 7 days centered around today: from -3 to +3 days
        for (i in -3..3) {
            val dayCal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, i)
            }
            val dateStr = sdf.format(dayCal.time)
            val dayName = dayFormat.format(dayCal.time)

            // Select delicious, modern mess meals based on the day of week
            val (breakfast, lunch, snacks, dinner) = when (dayName) {
                "Monday" -> Quadruple(
                    "Idli, Sambar, Coconut Chutney, Hot Tea & Coffee",
                    "Veg Biryani, Paneer Butter Masala, Butter Naan, Steamed Rice, Dal Fry & Sweet Lassi",
                    "Samosa with Mint Chutney & Filter Coffee",
                    "Phulka Roti, Mix Veg Curry, Jeera Rice, Tomato Rasam, Curd & Fruit Salad"
                )
                "Tuesday" -> Quadruple(
                    "Puri with Spicy Potato Kurma, Fresh Cut Fruits, Tea & Coffee",
                    "Jeera Rice, Chole Masala, Veg Pulao, Cucumber Raita, Papad & Boondi",
                    "Aloo Tikki with Sweet Tamarind Chutney & Tea",
                    "Phulka Roti, Kadhai Paneer, Steamed Rice, Dal Tadka & Mango Pudding"
                )
                "Wednesday" -> Quadruple(
                    "Crispy Masala Dosa, Sambar, Ginger Chutney & Milk",
                    "Tomato Rice, Veg Kolhapuri, Roti, Plain Rice, Rasam & Gulab Jamun",
                    "Veg Cutlet with Tomato Ketchup & Hot Tea",
                    "Methi Roti, Aloo Gobhi Mutti, Ghee Rice, Dal Maharani & Fruit Custard"
                )
                "Thursday" -> Quadruple(
                    "Aloo Paratha with Curd, Butter, Mixed Pickle & Tea",
                    "Steamed Rice, Andhra Pappu (Dal), Potato Fry, Appalam & Sweet Butter Milk",
                    "Spiced Onion Pakoda & Filter Coffee",
                    "Phulka Roti, Mushroom Masala, Peas Pulao, Tomato Rasam & Ice Cream"
                )
                "Friday" -> Quadruple(
                    "Indori Poha with Sev & Jalebi, Fresh Banana, Tea",
                    "Flavoured Ghee Rice, Rajma Masala, Palak Paneer, Roti, Salad & Curd",
                    "Paneer Puff & Masala Tea",
                    "Phulka Roti, Egg Curry (or Veg Kurma), Plain Rice, Dal Fry & Fruit Custard"
                )
                "Saturday" -> Quadruple(
                    "Bread Toast with Butter & Jam, Veg Upma, Sprouts, Milk & Tea",
                    "Lemon Rice, Potato Chips, Curd Rice with Pomegranate, Dal Makhani",
                    "Crispy Kachori with Sweet & Sour Chutney & Tea",
                    "Tandoori Roti, Shahi Paneer, Veg Pulao, Onion Salad & Rabri"
                )
                "Sunday" -> Quadruple(
                    "Uttapam, Coconut Chutney, Tomato Chutney, Hot Coffee",
                    "Special Chicken Biryani with Mirchi Ka Salan, Raita & Double Ka Meetha (Veg Option: Paneer Biryani)",
                    "Hot Veg Samosa & Filter Coffee",
                    "Butter Naan, Kadhai Paneer, Jeera Rice, Dal Tadka & Chocolate Brownie"
                )
                else -> Quadruple(
                    "Idli, Sambar, Tea & Coffee",
                    "Rice, Dal, Veg Curry, Curd & Sweet",
                    "Samosa & Tea",
                    "Roti, Dal, Rice, Salad & Sweet"
                )
            }

            items.add(
                MenuItem(
                    date = dateStr,
                    breakfast = breakfast,
                    lunch = lunch,
                    snacks = snacks,
                    dinner = dinner,
                    dayOfWeek = dayName
                )
            )
        }
        return items
    }

    private data class Quadruple<out A, out B, out C, out D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )
}
