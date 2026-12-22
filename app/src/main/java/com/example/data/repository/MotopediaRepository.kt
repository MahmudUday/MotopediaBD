package com.example.data.repository

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.AppNotificationEntity
import com.example.data.local.BrandEntity
import com.example.data.local.EncyclopediaEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.GuideEntity
import com.example.data.local.MotorcycleWithDetails
import com.example.data.local.NewsEntity
import com.example.data.local.PriceHistoryEntity
import com.example.data.local.ShowroomEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.VariantEntity
import com.example.data.remote.CorrectionRequestDto
import com.example.data.remote.SeedPayloadDto
import com.example.data.remote.SupabaseApiService
import com.example.data.remote.SupabaseClientFactory
import java.io.IOException
import okhttp3.MultipartBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

sealed class SyncResult {
  data class Success(
    val newModelsCount: Int,
    val priceChangesCount: Int,
    val newNewsCount: Int,
    val imageUrlsFetchedCount: Int,
  ) : SyncResult()

  data object OfflineSeedMode : SyncResult()

  data class Error(val message: String) : SyncResult()
}

sealed class CorrectionSubmitResult {
  data object Submitted : CorrectionSubmitResult()

  data class RateLimited(val message: String) : CorrectionSubmitResult()

  data class OfflineOrUnconfigured(val message: String) : CorrectionSubmitResult()

  data class Failed(val message: String) : CorrectionSubmitResult()
}

enum class UsageStyle {
  CITY_COMMUTE,
  HIGHWAY_TOURING,
  SPORT_PERFORMANCE,
  FUEL_ECONOMY,
  CRUISER_COMFORT,
}

data class BudgetRecommendation(
  val bike: MotorcycleWithDetails,
  val matchedVariant: VariantEntity,
  val isStretchOption: Boolean,
  val matchScore: Int,
)

private data class RemoteSyncRows(
  val brands: List<com.example.data.remote.BrandDto>,
  val models: List<com.example.data.remote.ModelDto>,
  val variants: List<com.example.data.remote.VariantDto>,
  val images: List<com.example.data.remote.ModelImageDto>,
  val history: List<com.example.data.remote.PriceHistoryDto>,
  val news: List<com.example.data.remote.NewsDto>,
  val showrooms: List<com.example.data.remote.ShowroomDto>,
  val guides: List<com.example.data.remote.GuideDto>,
  val encyclopedia: List<com.example.data.remote.EncyclopediaDto>,
)

class MotopediaRepository(
  private val context: Context,
  private val database: AppDatabase,
  val prefs: UserPreferencesRepository,
  private val apiServiceProvider: () -> SupabaseApiService? = {
    SupabaseClientFactory.createApiService()
  },
) {
  private val dao = database.motopediaDao()
  private val moshi = SupabaseClientFactory.moshi

  private val _compareIds = MutableStateFlow<List<String>>(emptyList())
  val compareIds: StateFlow<List<String>> = _compareIds.asStateFlow()

  val allMotorcycles: Flow<List<MotorcycleWithDetails>> = dao.observeAllMotorcycles()
  val allBrands: Flow<List<BrandEntity>> = dao.observeBrands()
  val allNews: Flow<List<NewsEntity>> = dao.observeNews()
  val allShowrooms: Flow<List<ShowroomEntity>> = dao.observeShowrooms()
  val allGuides: Flow<List<GuideEntity>> = dao.observeGuides()
  val allEncyclopedia: Flow<List<EncyclopediaEntity>> = dao.observeEncyclopedia()
  val favoriteIds: Flow<List<String>> = dao.observeFavoriteIds()
  val notifications: Flow<List<AppNotificationEntity>> = dao.observeNotifications()
  val unreadNotificationsCount: Flow<Int> = dao.observeUnreadNotificationCount()

  fun observeMotorcycle(modelId: String): Flow<MotorcycleWithDetails?> =
    dao.observeMotorcycleById(modelId)

  fun observePriceHistory(modelId: String): Flow<List<PriceHistoryEntity>> =
    dao.observePriceHistoryForModel(modelId)

  suspend fun ensureSeeded() =
    withContext(Dispatchers.IO) {
      if (dao.countModels() > 0) return@withContext
      val jsonText =
        context.assets.open("seed/bd_motorcycles_seed.json").bufferedReader().use { it.readText() }
      val payload =
        moshi.adapter(SeedPayloadDto::class.java).fromJson(jsonText) ?: return@withContext

      dao.upsertBrands(payload.brands.map { it.toEntity() })
      dao.upsertModels(payload.models.map { it.toEntity() })
      dao.upsertVariants(payload.variants.map { it.toEntity() })
      dao.upsertImages(payload.images.map { it.toEntity() })
      dao.upsertPriceHistory(payload.priceHistory.map { it.toEntity() })
      dao.upsertNews(payload.news.map { it.toEntity() })
      dao.upsertShowrooms(payload.showrooms.map { it.toEntity() })
      dao.upsertGuides(payload.guides.map { it.toEntity(moshi) })
      dao.upsertEncyclopedia(payload.encyclopedia.map { it.toEntity() })

      dao.insertNotification(
        AppNotificationEntity(
          titleEn = "Royal Enfield 350cc Lineup Verified",
          titleBn = "রয়্যাল এনফিল্ড ৩৫০ সিসি লাইনআপ যাচাইকৃত",
          bodyEn = "Classic 350 & Hunter 350 BD variant prices and specs are now available.",
          bodyBn = "ক্লাসিক ৩৫০ ও হান্টার ৩৫০-এর বাংলাদেশ মূল্য ও স্পেসিফিকেশন যুক্ত হয়েছে।",
          type = "new_model",
          targetId = "royal-enfield-classic-350",
        )
      )
      dao.insertNotification(
        AppNotificationEntity(
          titleEn = "Bajaj Pulsar N160 Price History Updated",
          titleBn = "বাজাজ পালসার এন১৬০-এর মূল্য ইতিহাস হালনাগাদ",
          bodyEn = "Dual-Channel ABS variant verified at ৳2,75,500 BDT.",
          bodyBn = "ডুয়াল-চ্যানেল এবিএস ভ্যারিয়েন্টের যাচাইকৃত মূল্য ২,৭৫,৫০০ টাকা।",
          type = "price_change",
          targetId = "bajaj-pulsar-n160",
        )
      )
    }

  suspend fun syncFromCloud(): SyncResult =
    withContext(Dispatchers.IO) {
      val api = apiServiceProvider()
      if (api == null) {
        prefs.updateSyncMeta(System.currentTimeMillis(), "seed_local")
        return@withContext SyncResult.OfflineSeedMode
      }

      return@withContext try {
        val prevModels = dao.getAllMotorcyclesSnapshot()
        val prevModelIds = prevModels.map { it.model.id }.toSet()
        val prevVariantPrices =
          prevModels.flatMap { it.variants }.associate { it.id to it.priceBdt }
        val prevNewsIds = dao.getNewsSnapshot().map { it.id }.toSet()

        val remoteRows = coroutineScope {
          val brandsJob = async { api.getBrands() }
          val modelsJob = async { api.getModels() }
          val variantsJob = async { api.getVariants() }
          val imagesJob = async { api.getImages(limit = 1000, offset = 0) }
          val historyJob = async { api.getPriceHistory() }
          val newsJob = async { api.getNews() }
          val showroomsJob = async { api.getShowrooms() }
          val guidesJob = async { api.getGuides() }
          val encyclopediaJob = async { api.getEncyclopedia() }
          RemoteSyncRows(
            brands = brandsJob.await(), models = modelsJob.await(), variants = variantsJob.await(),
            images = imagesJob.await(), history = historyJob.await(), news = newsJob.await(),
            showrooms = showroomsJob.await(), guides = guidesJob.await(), encyclopedia = encyclopediaJob.await(),
          )
        }
        val remoteBrands = remoteRows.brands
        val remoteModels = remoteRows.models
        val remoteVariants = remoteRows.variants
        val remoteImages = remoteRows.images
        val remoteHistory = remoteRows.history
        val remoteNews = remoteRows.news
        val remoteShowrooms = remoteRows.showrooms
        val remoteGuides = remoteRows.guides
        val remoteEncyclopedia = remoteRows.encyclopedia

        // Sync parent rows before children. Some cloud child rows can refer to
        // provisional/hidden models that are not present in the public models feed.
        // Never insert a Room child unless its required local parent exists.
        if (remoteBrands.isNotEmpty()) dao.upsertBrands(remoteBrands.map { it.toEntity() })
        if (remoteModels.isNotEmpty()) dao.upsertModels(remoteModels.map { it.toEntity() })

        val availableModelIds = dao.getAllMotorcyclesSnapshot().map { it.model.id }.toSet()
        val safeVariants = remoteVariants.filter { it.modelId in availableModelIds }
        if (safeVariants.isNotEmpty()) dao.upsertVariants(safeVariants.map { it.toEntity() })

        val availableVariantIds =
          dao.getAllMotorcyclesSnapshot().flatMap { it.variants }.map { it.id }.toSet()
        val safeImages = remoteImages.filter { it.modelId in availableModelIds }
        val safeHistory =
          remoteHistory.filter {
            it.modelId in availableModelIds && it.variantId in availableVariantIds
          }
        if (safeImages.isNotEmpty()) dao.upsertImages(safeImages.map { it.toEntity() })
        if (safeHistory.isNotEmpty()) dao.upsertPriceHistory(safeHistory.map { it.toEntity() })
        if (remoteNews.isNotEmpty()) dao.upsertNews(remoteNews.map { it.toEntity() })
        if (remoteShowrooms.isNotEmpty()) dao.upsertShowrooms(remoteShowrooms.map { it.toEntity() })
        if (remoteGuides.isNotEmpty()) dao.upsertGuides(remoteGuides.map { it.toEntity(moshi) })
        if (remoteEncyclopedia.isNotEmpty()) {
          dao.upsertEncyclopedia(remoteEncyclopedia.map { it.toEntity() })
        }

        // Detect changes to notify user
        var newModelsCount = 0
        var priceChangesCount = 0
        var newNewsCount = 0

        if (prevModelIds.isNotEmpty()) {
          for (m in remoteModels) {
            if (m.id !in prevModelIds) {
              newModelsCount++
              dao.insertNotification(
                AppNotificationEntity(
                  titleEn = "New Motorcycle Added: ${m.name}",
                  titleBn = "নতুন মোটরসাইকেল যুক্ত হয়েছে: ${m.nameBn}",
                  bodyEn = m.summaryEn,
                  bodyBn = m.summaryBn,
                  type = "new_model",
                  targetId = m.id,
                )
              )
            }
          }
          for (v in remoteVariants) {
            val oldPrice = prevVariantPrices[v.id]
            val newPrice = v.priceBdt
            if (oldPrice != null && newPrice != null && oldPrice != newPrice) {
              priceChangesCount++
              dao.insertNotification(
                AppNotificationEntity(
                  titleEn = "Price Updated: ${v.variantName}",
                  titleBn = "মূল্য পরিবর্তন: ${v.variantNameBn}",
                  bodyEn = "Updated from ৳$oldPrice to ৳$newPrice BDT.",
                  bodyBn = "৳$oldPrice থেকে ৳$newPrice টাকায় পরিবর্তিত হয়েছে।",
                  type = "price_change",
                  targetId = v.modelId,
                )
              )
            }
          }
          for (n in remoteNews) {
            if (n.id !in prevNewsIds) {
              newNewsCount++
              dao.insertNotification(
                AppNotificationEntity(
                  titleEn = n.titleEn,
                  titleBn = n.titleBn,
                  bodyEn = n.summaryEn,
                  bodyBn = n.summaryBn,
                  type = "news",
                  targetId = n.id,
                )
              )
            }
          }
        }

        prefs.updateSyncMeta(System.currentTimeMillis(), "cloud_synced")
        SyncResult.Success(
          newModelsCount = newModelsCount,
          priceChangesCount = priceChangesCount,
          newNewsCount = newNewsCount,
          imageUrlsFetchedCount =
            safeImages.count { !it.imageUrl.isNullOrBlank() || !it.originalImageUrl.isNullOrBlank() },
        )
      } catch (e: IOException) {
        SyncResult.Error("Network unavailable: ${e.message ?: "Check internet connection"}")
      } catch (e: Exception) {
        SyncResult.Error("Sync error: ${e.message ?: "Unexpected server response"}")
      }
    }

  suspend fun toggleFavorite(modelId: String) =
    withContext(Dispatchers.IO) {
      if (dao.isFavorite(modelId)) {
        dao.removeFavorite(modelId)
      } else {
        dao.addFavorite(FavoriteEntity(modelId = modelId))
      }
    }

  fun toggleCompare(modelId: String): Boolean {
    val current = _compareIds.value.toMutableList()
    return if (current.contains(modelId)) {
      current.remove(modelId)
      _compareIds.value = current
      true
    } else if (current.size < 3) {
      current.add(modelId)
      _compareIds.value = current
      true
    } else {
      false
    }
  }

  fun removeFromCompare(modelId: String) {
    _compareIds.value = _compareIds.value.filterNot { it == modelId }
  }

  fun clearCompare() {
    _compareIds.value = emptyList()
  }

  suspend fun markAllNotificationsRead() = withContext(Dispatchers.IO) { dao.markAllNotificationsRead() }

  suspend fun verifyBikeImagePin(pin: String) = withContext(Dispatchers.IO) {
    val api = apiServiceProvider() ?: throw IOException("Cloud backend is not configured.")
    val response = api.verifyBikeImagePin(pin, body = ByteArray(0).toRequestBody("application/json".toMediaType()))
    if (!response.isSuccessful) {
      val detail = response.errorBody()?.string()?.take(300)
      throw IOException(detail ?: "Invalid PIN (HTTP ${response.code()}).")
    }
  }

  suspend fun uploadBikeImage(
    modelId: String,
    pin: String,
    imageBytes: ByteArray,
    mimeType: String,
  ): String = withContext(Dispatchers.IO) {
    val api = apiServiceProvider()
      ?: throw IOException("Cloud backend is not configured.")
    val modelPart = modelId.toRequestBody("text/plain".toMediaType())
    val imagePart = MultipartBody.Part.createFormData(
      "image",
      "bike-image.jpg",
      imageBytes.toRequestBody(mimeType.toMediaType()),
    )
    val response = api.uploadBikeImage(pin, modelPart, imagePart)
    if (response.isSuccessful) {
      "Bike image uploaded and saved to cloud. Sync is starting."
    } else {
      val detail = response.errorBody()?.string()?.take(500)
      throw IOException(detail ?: "Image upload failed (HTTP ${response.code()}).")
    }
  }

  suspend fun submitCorrection(
    modelId: String,
    variantId: String?,
    fieldName: String,
    currentValue: String?,
    suggestedValue: String,
    evidenceUrl: String?,
    notes: String?,
  ): CorrectionSubmitResult =
    withContext(Dispatchers.IO) {
      val api = apiServiceProvider()
        ?: return@withContext CorrectionSubmitResult.OfflineOrUnconfigured(
          "Cloud backend not configured yet. Set SUPABASE_URL and SUPABASE_ANON_KEY in Secrets to enable live correction submissions."
        )

      return@withContext try {
        val deviceId = prefs.getOrCreateDeviceId()
        val response =
          api.submitCorrection(
            CorrectionRequestDto(
              modelId = modelId,
              variantId = variantId,
              fieldName = fieldName,
              currentValue = currentValue,
              suggestedValue = suggestedValue,
              evidenceUrl = evidenceUrl?.takeIf { it.isNotBlank() },
              notes = notes?.takeIf { it.isNotBlank() },
              deviceId = deviceId,
            )
          )
        when {
          response.isSuccessful -> CorrectionSubmitResult.Submitted
          response.code() == 429 ->
            CorrectionSubmitResult.RateLimited(
              "Rate limit reached (max 5 submissions per hour). Please try again later."
            )
          else -> CorrectionSubmitResult.Failed("Submission rejected (HTTP ${response.code()})")
        }
      } catch (e: IOException) {
        CorrectionSubmitResult.OfflineOrUnconfigured("Offline: please connect to submit corrections.")
      } catch (e: Exception) {
        CorrectionSubmitResult.Failed(e.message ?: "Submission failed")
      }
    }

  fun recommendByBudget(
    bikes: List<MotorcycleWithDetails>,
    maxBudgetBdt: Int,
    usage: UsageStyle,
  ): List<BudgetRecommendation> {
    val stretchLimit = (maxBudgetBdt * 1.08).toInt()
    val results = mutableListOf<BudgetRecommendation>()

    for (bike in bikes) {
      if (bike.model.availabilityStatus == "discontinued") continue
      val pricedVariants =
        bike.variants.filter { it.priceBdt != null && it.priceBdt <= stretchLimit }
      val bestVariant =
        pricedVariants.maxByOrNull { v ->
          var score = 50
          val price = v.priceBdt ?: maxBudgetBdt
          val isStretch = price > maxBudgetBdt
          val priceDistance = kotlin.math.abs(maxBudgetBdt - price)
          val priceFit = (20 - (priceDistance.toDouble() * 20.0 / maxBudgetBdt.coerceAtLeast(1)).toInt()).coerceIn(0, 20)
          score += priceFit
          if (!isStretch) score += 12 else score -= 14
          if (v.featuresList.any { it.contains("ABS", ignoreCase = true) }) score += 10
          if (v.featuresList.any { it.contains("FI", ignoreCase = true) || it.contains("Fuel Injection", ignoreCase = true) }) score += 5
          if (v.fuelCapacityL != null && v.fuelCapacityL >= 12.0) score += 3

          score +=
            when (usage) {
              UsageStyle.CITY_COMMUTE ->
                if (bike.model.category in listOf("Commuter", "Naked", "Scooter", "EV")) 18 else 0
              UsageStyle.HIGHWAY_TOURING ->
                if ((bike.model.cc ?: 0) >= 150 && (v.fuelCapacityL ?: 0.0) >= 12.0) 18 else 4
              UsageStyle.SPORT_PERFORMANCE ->
                if (bike.model.category in listOf("Sports", "Naked") && (bike.model.cc ?: 0) >= 145)
                  20
                else 0
              UsageStyle.FUEL_ECONOMY ->
                if ((bike.model.cc ?: 0) in 0..150 || bike.model.category == "EV") 20 else 0
              UsageStyle.CRUISER_COMFORT ->
                if (bike.model.category in listOf("Cruiser", "Naked")) 20 else 0
            }
          score
        }

      if (bestVariant != null && bestVariant.priceBdt != null) {
        val isStretch = bestVariant.priceBdt > maxBudgetBdt
        val price = bestVariant.priceBdt ?: maxBudgetBdt
        val priceDistance = kotlin.math.abs(maxBudgetBdt - price)
        val budgetFit = (30 - (priceDistance.toDouble() * 30.0 / maxBudgetBdt.coerceAtLeast(1)).toInt()).coerceIn(0, 30)
        var score = (55 + budgetFit - if (isStretch) 12 else 0)
        if (bestVariant.featuresList.any { it.contains("ABS", ignoreCase = true) }) score += 7
        if (bestVariant.featuresList.any { it.contains("FI", ignoreCase = true) || it.contains("Fuel Injection", ignoreCase = true) }) score += 4
        score += when (usage) {
          UsageStyle.CITY_COMMUTE -> if (bike.model.category in listOf("Commuter", "Naked", "Scooter", "EV")) 8 else 0
          UsageStyle.HIGHWAY_TOURING -> if ((bike.model.cc ?: 0) >= 150 && (bestVariant.fuelCapacityL ?: 0.0) >= 12.0) 12 else 0
          UsageStyle.SPORT_PERFORMANCE -> if (bike.model.category == "Sports" && (bike.model.cc ?: 0) >= 145) 12 else 0
          UsageStyle.FUEL_ECONOMY -> if ((bike.model.cc ?: 0) <= 130 || bike.model.category == "EV") 12 else 0
          UsageStyle.CRUISER_COMFORT -> if (bike.model.category == "Cruiser") 12 else 0
        }
        results.add(
          BudgetRecommendation(
            bike = bike,
            matchedVariant = bestVariant,
            isStretchOption = isStretch,
            matchScore = score.coerceAtMost(99),
          )
        )
      }
    }

    return results.sortedWith(
      compareBy<BudgetRecommendation> { it.isStretchOption }
        .thenByDescending { it.matchScore }
        .thenByDescending { it.matchedVariant.priceBdt ?: 0 }
    )
  }
}
