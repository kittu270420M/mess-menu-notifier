package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.MealAttendance
import com.example.data.model.FavoriteDish
import kotlinx.coroutines.flow.Flow

@Dao
interface MealAttendanceDao {

    @Query("SELECT * FROM meal_attendances ORDER BY date DESC, timestamp DESC")
    fun getAllAttendances(): Flow<List<MealAttendance>>

    @Query("SELECT * FROM meal_attendances WHERE date = :date")
    suspend fun getAttendancesByDate(date: String): List<MealAttendance>

    @Query("SELECT * FROM meal_attendances WHERE date = :date AND mealType = :mealType LIMIT 1")
    suspend fun getAttendance(date: String, mealType: String): MealAttendance?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendance(attendance: MealAttendance)

    @Query("DELETE FROM meal_attendances WHERE date = :date AND mealType = :mealType")
    suspend fun deleteAttendance(date: String, mealType: String)

    @Query("DELETE FROM meal_attendances")
    suspend fun deleteAll()
}

@Dao
interface FavoriteDishDao {

    @Query("SELECT * FROM favorite_dishes ORDER BY timestamp DESC")
    fun getAllFavorites(): Flow<List<FavoriteDish>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_dishes WHERE dishName = :dishName LIMIT 1)")
    suspend fun isFavorite(dishName: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteDish)

    @Delete
    suspend fun deleteFavorite(favorite: FavoriteDish)

    @Query("DELETE FROM favorite_dishes WHERE dishName = :dishName")
    suspend fun deleteFavoriteByName(dishName: String)

    @Query("DELETE FROM favorite_dishes")
    suspend fun deleteAll()
}
