package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "creations")
data class CreationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val toolId: String,
    val title: String,
    val promptSummary: String,
    val originalPath: String,
    val editedPath: String,
    val createdAt: Long = System.currentTimeMillis(),
)
