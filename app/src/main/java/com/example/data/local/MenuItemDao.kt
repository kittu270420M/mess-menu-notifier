package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.MenuItem
import kotlinx.coroutines.flow.Flow

@Dao
interface MenuItemDao {

    @Query("SELECT * FROM menu_items ORDER BY date ASC")
    fun getAllMenuItems(): Flow<List<MenuItem>>

    @Query("SELECT * FROM menu_items WHERE date = :date LIMIT 1")
    suspend fun getMenuItemByDate(date: String): MenuItem?

    @Query("SELECT COUNT(*) FROM menu_items")
    suspend fun getCount(): Int

    @Query("""
        SELECT * FROM menu_items 
        WHERE date LIKE :query 
           OR breakfast LIKE :query 
           OR lunch LIKE :query 
           OR snacks LIKE :query 
           OR dinner LIKE :query
        ORDER BY date ASC
    """)
    fun searchMenuItems(query: String): Flow<List<MenuItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<MenuItem>)

    @Query("DELETE FROM menu_items")
    suspend fun deleteAll()
}
