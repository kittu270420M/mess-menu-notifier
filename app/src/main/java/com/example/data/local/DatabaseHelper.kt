package com.example.data.local

import android.content.Context
import com.example.data.model.MenuItem
import com.example.data.model.UserEdit
import com.example.data.model.MealAttendance
import com.example.data.model.FavoriteDish
import kotlinx.coroutines.flow.Flow

/**
 * A DatabaseHelper utility class providing a single interface for executing all SQLite CRUD
 * operations on the 'menus' (menu_items) and 'user_edits' tables.
 *
 * This provides the local storage abstraction layer requested for meal data offline state persistence,
 * powered by Android's modern Room API under the hood to ensure thread-safety and reactive flows.
 */
class DatabaseHelper private constructor(context: Context) {

    private val database = AppDatabase.getDatabase(context)
    private val menuItemDao = database.menuItemDao()
    private val userEditDao = database.userEditDao()
    private val mealAttendanceDao = database.mealAttendanceDao()
    private val favoriteDishDao = database.favoriteDishDao()

    companion object {
        @Volatile
        private var INSTANCE: DatabaseHelper? = null

        fun getInstance(context: Context): DatabaseHelper {
            return INSTANCE ?: synchronized(this) {
                val instance = DatabaseHelper(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }

    // ==========================================
    // MENUS (MENU_ITEMS) TABLE CRUD OPERATIONS
    // ==========================================

    /**
     * Create/Insert a list of menu items. Replaces existing items on conflict.
     */
    suspend fun insertAllMenus(items: List<MenuItem>) {
        menuItemDao.insertAll(items)
    }

    /**
     * Create/Insert a single menu item. Replaces existing item on conflict.
     */
    suspend fun insertMenu(item: MenuItem) {
        menuItemDao.insertAll(listOf(item))
    }

    /**
     * Read: Retrieve all menu items ordered by date.
     */
    fun getAllMenus(): Flow<List<MenuItem>> {
        return menuItemDao.getAllMenuItems()
    }

    /**
     * Read: Retrieve a single menu item by its date.
     */
    suspend fun getMenuByDate(date: String): MenuItem? {
        return menuItemDao.getMenuItemByDate(date)
    }

    /**
     * Read: Get the total count of menus.
     */
    suspend fun getMenuCount(): Int {
        return menuItemDao.getCount()
    }

    /**
     * Read: Search menus matching the search query.
     */
    fun searchMenus(query: String): Flow<List<MenuItem>> {
        return menuItemDao.searchMenuItems("%$query%")
    }

    /**
     * Update: Update an existing menu item.
     */
    suspend fun updateMenu(item: MenuItem) {
        menuItemDao.insertAll(listOf(item)) // REPLACE strategy handles updates
    }

    /**
     * Delete: Clear/delete all menus.
     */
    suspend fun deleteAllMenus() {
        menuItemDao.deleteAll()
    }


    // ==========================================
    // USER_EDITS TABLE CRUD OPERATIONS
    // ==========================================

    /**
     * Create: Insert a new user edit record into local storage.
     */
    suspend fun insertUserEdit(userEdit: UserEdit): Long {
        return userEditDao.insertUserEdit(userEdit)
    }

    /**
     * Read: Retrieve all user edits ordered by their timestamp.
     */
    fun getAllUserEdits(): Flow<List<UserEdit>> {
        return userEditDao.getAllUserEdits()
    }

    /**
     * Read: Retrieve user edits on a specific date.
     */
    suspend fun getUserEditsByDate(date: String): List<UserEdit> {
        return userEditDao.getUserEditsByDate(date)
    }

    /**
     * Read: Retrieve a specific user edit for a date and meal type.
     */
    suspend fun getUserEdit(date: String, mealType: String): UserEdit? {
        return userEditDao.getUserEdit(date, mealType)
    }

    /**
     * Update: Update a specific user edit record.
     */
    suspend fun updateUserEdit(userEdit: UserEdit) {
        userEditDao.updateUserEdit(userEdit)
    }

    /**
     * Delete: Delete a user edit record.
     */
    suspend fun deleteUserEdit(userEdit: UserEdit) {
        userEditDao.deleteUserEdit(userEdit)
    }

    /**
     * Delete: Delete a user edit record by its primary key.
     */
    suspend fun deleteUserEditById(id: Int) {
        userEditDao.deleteUserEditById(id)
    }

    /**
     * Delete: Clear all user edits.
     */
    suspend fun deleteAllUserEdits() {
        userEditDao.deleteAllUserEdits()
    }

    // ==========================================
    // MEAL_ATTENDANCES TABLE CRUD OPERATIONS
    // ==========================================

    fun getAllAttendances(): Flow<List<MealAttendance>> {
        return mealAttendanceDao.getAllAttendances()
    }

    suspend fun getAttendancesByDate(date: String): List<MealAttendance> {
        return mealAttendanceDao.getAttendancesByDate(date)
    }

    suspend fun getAttendance(date: String, mealType: String): MealAttendance? {
        return mealAttendanceDao.getAttendance(date, mealType)
    }

    suspend fun insertAttendance(attendance: MealAttendance) {
        mealAttendanceDao.insertAttendance(attendance)
    }

    suspend fun deleteAttendance(date: String, mealType: String) {
        mealAttendanceDao.deleteAttendance(date, mealType)
    }

    suspend fun deleteAllAttendances() {
        mealAttendanceDao.deleteAll()
    }

    // ==========================================
    // FAVORITE_DISHES TABLE CRUD OPERATIONS
    // ==========================================

    fun getAllFavorites(): Flow<List<FavoriteDish>> {
        return favoriteDishDao.getAllFavorites()
    }

    suspend fun isFavorite(dishName: String): Boolean {
        return favoriteDishDao.isFavorite(dishName)
    }

    suspend fun insertFavorite(favorite: FavoriteDish) {
        favoriteDishDao.insertFavorite(favorite)
    }

    suspend fun deleteFavorite(favorite: FavoriteDish) {
        favoriteDishDao.deleteFavorite(favorite)
    }

    suspend fun deleteFavoriteByName(dishName: String) {
        favoriteDishDao.deleteFavoriteByName(dishName)
    }

    suspend fun deleteAllFavorites() {
        favoriteDishDao.deleteAll()
    }
}
