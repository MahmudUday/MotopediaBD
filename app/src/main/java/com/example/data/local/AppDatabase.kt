package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities =
    [
      BrandEntity::class,
      ModelEntity::class,
      VariantEntity::class,
      ModelImageEntity::class,
      PriceHistoryEntity::class,
      NewsEntity::class,
      ShowroomEntity::class,
      GuideEntity::class,
      EncyclopediaEntity::class,
      FavoriteEntity::class,
      AppNotificationEntity::class,
    ],
  version = 3,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun motopediaDao(): MotopediaDao

  companion object {
    private val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE news_articles ADD COLUMN articleBodyEn TEXT")
        database.execSQL("ALTER TABLE news_articles ADD COLUMN articleBodyBn TEXT")
      }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE model_images ADD COLUMN originalImageUrl TEXT")
        database.execSQL("ALTER TABLE model_images ADD COLUMN creditName TEXT")
        database.execSQL("ALTER TABLE model_images ADD COLUMN contentLicense TEXT")
        database.execSQL("ALTER TABLE model_images ADD COLUMN permissionUrl TEXT")
        database.execSQL("ALTER TABLE model_images ADD COLUMN reuseAllowed INTEGER NOT NULL DEFAULT 0")
        database.execSQL("ALTER TABLE model_images ADD COLUMN discoveredAt TEXT")
      }
    }

    @Volatile private var INSTANCE: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "motopedia_bd.db",
              )
              .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
              .fallbackToDestructiveMigration(true)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
