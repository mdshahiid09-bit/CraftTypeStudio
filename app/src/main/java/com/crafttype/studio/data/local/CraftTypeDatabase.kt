package com.crafttype.studio.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ProjectEntity::class],
    version = 1,
    exportSchema = false
)
abstract class CraftTypeDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
}
