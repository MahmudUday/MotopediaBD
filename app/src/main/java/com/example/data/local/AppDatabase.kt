package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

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
  version = 1,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun motopediaDao(): MotopediaDao

  companion object {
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
              .fallbackToDestructiveMigration(true)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
