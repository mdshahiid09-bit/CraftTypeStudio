package com.crafttype.studio.di

import android.content.Context
import androidx.room.Room
import com.crafttype.studio.data.local.CraftTypeDatabase
import com.crafttype.studio.data.local.ProjectDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CraftTypeDatabase =
        Room.databaseBuilder(
            context,
            CraftTypeDatabase::class.java,
            "crafttype_studio.db"
        ).build()

    @Provides
    fun provideProjectDao(db: CraftTypeDatabase): ProjectDao = db.projectDao()
}
