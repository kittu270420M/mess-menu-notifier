package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "favorite_dishes")
data class FavoriteDish(
    @PrimaryKey
    val dishName: String,
    val timestamp: Long = System.currentTimeMillis()
) : Serializable
