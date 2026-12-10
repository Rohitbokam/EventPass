package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val date: String,
    val time: String,
    val venue: String,
    val description: String = "",
    val photoUri: String? = null,
    val themePresetId: String = "modern_tech",
    val isLive: Boolean = true,
    val isDraft: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
