package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "menu_items")
data class MenuItem(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val date: String, // format: YYYY-MM-DD
    val breakfast: String,
    val lunch: String,
    val snacks: String = "",
    val dinner: String,
    val dayOfWeek: String = "" // e.g. "Monday", "Tuesday"
) : Serializable
