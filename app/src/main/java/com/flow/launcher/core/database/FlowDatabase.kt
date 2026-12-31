package com.flow.launcher.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Database(
    entities = [
        FavoriteAppEntity::class,
        AppCustomizationEntity::class,
        FolderEntity::class,
        FolderAppEntity::class,
        WidgetSlotEntity::class,
        SearchHistoryEntity::class,
        UsageGoalEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FlowDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun appCustomizationDao(): AppCustomizationDao
    abstract fun folderDao(): FolderDao
    abstract fun widgetSlotDao(): WidgetSlotDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun usageGoalDao(): UsageGoalDao
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FlowDatabase =
        Room.databaseBuilder(context, FlowDatabase::class.java, "flow_launcher.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideFavoriteDao(db: FlowDatabase): FavoriteDao = db.favoriteDao()

    @Provides
    fun provideAppCustomizationDao(db: FlowDatabase): AppCustomizationDao = db.appCustomizationDao()

    @Provides
    fun provideFolderDao(db: FlowDatabase): FolderDao = db.folderDao()

    @Provides
    fun provideWidgetSlotDao(db: FlowDatabase): WidgetSlotDao = db.widgetSlotDao()

    @Provides
    fun provideSearchHistoryDao(db: FlowDatabase): SearchHistoryDao = db.searchHistoryDao()

    @Provides
    fun provideUsageGoalDao(db: FlowDatabase): UsageGoalDao = db.usageGoalDao()
}
