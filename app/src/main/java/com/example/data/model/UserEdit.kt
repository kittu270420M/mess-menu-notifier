package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "user_edits")
data class UserEdit(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val date: String, // YYYY-MM-DD
    val mealType: String, // Breakfast, Lunch, Snacks, Dinner
    val originalContent: String,
    val editedContent: String,
    val timestamp: Long = System.currentTimeMillis()
) : Serializable
