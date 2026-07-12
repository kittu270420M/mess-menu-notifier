package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "meal_attendances")
data class MealAttendance(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val date: String, // YYYY-MM-DD
    val mealType: String, // Breakfast, Lunch, Snacks, Dinner
    val status: String, // "ATE" or "SKIPPED"
    val timestamp: Long = System.currentTimeMillis()
) : Serializable
