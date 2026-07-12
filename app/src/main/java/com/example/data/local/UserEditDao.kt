package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.UserEdit
import kotlinx.coroutines.flow.Flow

@Dao
interface UserEditDao {

    @Query("SELECT * FROM user_edits ORDER BY timestamp DESC")
    fun getAllUserEdits(): Flow<List<UserEdit>>

    @Query("SELECT * FROM user_edits WHERE date = :date")
    suspend fun getUserEditsByDate(date: String): List<UserEdit>

    @Query("SELECT * FROM user_edits WHERE date = :date AND mealType = :mealType LIMIT 1")
    suspend fun getUserEdit(date: String, mealType: String): UserEdit?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserEdit(userEdit: UserEdit): Long

    @Update
    suspend fun updateUserEdit(userEdit: UserEdit)

    @Delete
    suspend fun deleteUserEdit(userEdit: UserEdit)

    @Query("DELETE FROM user_edits WHERE id = :id")
    suspend fun deleteUserEditById(id: Int)

    @Query("DELETE FROM user_edits")
    suspend fun deleteAllUserEdits()
}
