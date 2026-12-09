package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MotopediaDao {

  @Transaction
  @Query("SELECT * FROM models ORDER BY popularityScore DESC, name ASC")
  fun observeAllMotorcycles(): Flow<List<MotorcycleWithDetails>>

  @Transaction
  @Query("SELECT * FROM models WHERE id = :modelId LIMIT 1")
  fun observeMotorcycleById(modelId: String): Flow<MotorcycleWithDetails?>

  @Transaction
  @Query("SELECT * FROM models")
  suspend fun getAllMotorcyclesSnapshot(): List<MotorcycleWithDetails>

  @Query("SELECT * FROM brands WHERE isActive = 1 ORDER BY name ASC")
  fun observeBrands(): Flow<List<BrandEntity>>

  @Query("SELECT * FROM price_history WHERE modelId = :modelId ORDER BY recordedAt DESC")
  fun observePriceHistoryForModel(modelId: String): Flow<List<PriceHistoryEntity>>

  @Query("SELECT * FROM news_articles ORDER BY publishedAt DESC")
  fun observeNews(): Flow<List<NewsEntity>>

  @Query("SELECT * FROM showrooms ORDER BY division ASC, brandName ASC")
  fun observeShowrooms(): Flow<List<ShowroomEntity>>

  @Query("SELECT * FROM guides ORDER BY category ASC")
  fun observeGuides(): Flow<List<GuideEntity>>

  @Query("SELECT * FROM encyclopedia_entries ORDER BY category ASC, termEn ASC")
  fun observeEncyclopedia(): Flow<List<EncyclopediaEntity>>

  @Query("SELECT modelId FROM favorites ORDER BY savedAtEpochMs DESC")
  fun observeFavoriteIds(): Flow<List<String>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun addFavorite(favorite: FavoriteEntity)

  @Query("DELETE FROM favorites WHERE modelId = :modelId")
  suspend fun removeFavorite(modelId: String)

  @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE modelId = :modelId)")
  suspend fun isFavorite(modelId: String): Boolean

  @Query("SELECT * FROM app_notifications ORDER BY createdAtEpochMs DESC LIMIT 50")
  fun observeNotifications(): Flow<List<AppNotificationEntity>>

  @Query("SELECT COUNT(*) FROM app_notifications WHERE isRead = 0")
  fun observeUnreadNotificationCount(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNotification(notification: AppNotificationEntity)

  @Query("UPDATE app_notifications SET isRead = 1 WHERE isRead = 0")
  suspend fun markAllNotificationsRead()

  @Query("SELECT COUNT(*) FROM models")
  suspend fun countModels(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertBrands(items: List<BrandEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertModels(items: List<ModelEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertVariants(items: List<VariantEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertImages(items: List<ModelImageEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPriceHistory(items: List<PriceHistoryEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertNews(items: List<NewsEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertShowrooms(items: List<ShowroomEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertGuides(items: List<GuideEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertEncyclopedia(items: List<EncyclopediaEntity>)

  @Query("SELECT * FROM news_articles")
  suspend fun getNewsSnapshot(): List<NewsEntity>
}
