package com.flow.launcher.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
        UsageGoalEntity::class,
        AppTimeHabitEntity::class,
        PinnedRecentEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class FlowDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun appCustomizationDao(): AppCustomizationDao
    abstract fun folderDao(): FolderDao
    abstract fun widgetSlotDao(): WidgetSlotDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun usageGoalDao(): UsageGoalDao
    abstract fun appTimeHabitDao(): AppTimeHabitDao
    abstract fun pinnedRecentDao(): PinnedRecentDao

    companion object {
        /**
         * Non-destructive migration from v1.0.0 (schema v1) to v1.1.0 (schema v2).
         * Preserves all favorites, customizations, folders, widget slots, search history, and usage goals.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_time_habits` (
                        `appKey` TEXT NOT NULL,
                        `timeBucket` INTEGER NOT NULL,
                        `launchCount` INTEGER NOT NULL,
                        PRIMARY KEY(`appKey`, `timeBucket`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pinned_recents` (
                        `appKey` TEXT NOT NULL,
                        `pinnedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`appKey`)
                    )
                    """.trimIndent()
                )
            }
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FlowDatabase =
        Room.databaseBuilder(context, FlowDatabase::class.java, "flow_launcher.db")
            .addMigrations(FlowDatabase.MIGRATION_1_2)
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

    @Provides
    fun provideAppTimeHabitDao(db: FlowDatabase): AppTimeHabitDao = db.appTimeHabitDao()

    @Provides
    fun providePinnedRecentDao(db: FlowDatabase): PinnedRecentDao = db.pinnedRecentDao()
}
