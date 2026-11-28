package com.crafttype.studio.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val documentJson: String,
    val updatedAtMillis: Long
)
