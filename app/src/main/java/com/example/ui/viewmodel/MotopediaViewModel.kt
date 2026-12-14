package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppLanguage
import com.example.data.local.AppThemeMode
import com.example.data.local.AppNotificationEntity
import com.example.data.local.BrandEntity
import com.example.data.local.EncyclopediaEntity
import com.example.data.local.GuideEntity
import com.example.data.local.MotorcycleWithDetails
import com.example.data.local.NewsEntity
import com.example.data.local.PriceHistoryEntity
import com.example.data.local.ShowroomEntity
import com.example.data.local.UserSettings
import com.example.data.repository.BudgetRecommendation
import com.example.data.repository.CorrectionSubmitResult
import com.example.data.repository.MotopediaRepository
import com.example.data.repository.SyncResult
import com.example.data.repository.UsageStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CcBand(val labelEn: String, val labelBn: String, val range: IntRange?) {
  ALL("All CC", "সব সিসি", null),
  EV_OR_UP_TO_125("EV / <=125cc", "ইভি / <=১২৫ সিসি", 0..125),
  CLASS_150_165("126–165cc", "১২৬–১৬৫ সিসি", 126..165),
  CLASS_180_250("166–250cc", "১৬৬–২৫০ সিসি", 166..250),
  CLASS_251_375("251–375cc", "২৫১–৩৭৫ সিসি", 251..375),
}

enum class PriceBand(val labelEn: String, val labelBn: String, val min: Int?, val max: Int?) {
  ALL("All Prices", "সব মূল্য", null, null),
  UNDER_2L("Under ৳2L", "২ লাখের নিচে", 0, 200_000),
  FROM_2L_TO_35L("৳2L – ৳3.5L", "২ – ৩.৫ লাখ", 200_001, 350_000),
  FROM_35L_TO_5L("৳3.5L – ৳5L", "৩.৫ – ৫ লাখ", 350_001, 500_000),
  ABOVE_5L("৳5L+", "৫ লাখ+", 500_001, 2_500_000),
}

enum class SortOption(val labelEn: String, val labelBn: String) {
  POPULARITY("Trending", "জনপ্রিয়তা"),
  PRICE_LOW("Price: Low–High", "কম দাম আগে"),
  PRICE_HIGH("Price: High–Low", "বেশি দাম আগে"),
  CC_HIGH("Highest CC", "সর্বোচ্চ সিসি"),
  RECENT("Recently Verified", "সাম্প্রতিক যাচাইকৃত"),
}

data class ExploreFilterState(
  val query: String = "",
  val brandId: String? = null,
  val category: String? = null,
  val availabilityStatus: String? = null,
  val ccBand: CcBand = CcBand.ALL,
  val priceBand: PriceBand = PriceBand.ALL,
  val requiredFeatures: Set<String> = emptySet(),
  val sortOption: SortOption = SortOption.POPULARITY,
  val pageLimit: Int = 12,
)

sealed class SyncUiState {
  data object Idle : SyncUiState()

  data object Syncing : SyncUiState()

  data class Done(val result: SyncResult) : SyncUiState()
}

class MotopediaViewModel(private val repository: MotopediaRepository) : ViewModel() {

  val settings: StateFlow<UserSettings> =
    repository.prefs.settingsFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      UserSettings(),
    )

  val allMotorcycles: StateFlow<List<MotorcycleWithDetails>> =
    repository.allMotorcycles.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      emptyList(),
    )

  val brands: StateFlow<List<BrandEntity>> =
    repository.allBrands.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val news: StateFlow<List<NewsEntity>> =
    repository.allNews.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val showrooms: StateFlow<List<ShowroomEntity>> =
    repository.allShowrooms.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      emptyList(),
    )

  val guides: StateFlow<List<GuideEntity>> =
    repository.allGuides.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val encyclopedia: StateFlow<List<EncyclopediaEntity>> =
    repository.allEncyclopedia.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      emptyList(),
    )

  val favoriteIds: StateFlow<Set<String>> =
    repository.favoriteIds
      .combine(MutableStateFlow(Unit)) { ids, _ -> ids.toSet() }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

  val compareIds: StateFlow<List<String>> = repository.compareIds

  val notifications: StateFlow<List<AppNotificationEntity>> =
    repository.notifications.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      emptyList(),
    )

  val unreadCount: StateFlow<Int> =
    repository.unreadNotificationsCount.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      0,
    )

  private val _filterState = MutableStateFlow(ExploreFilterState())
  val filterState: StateFlow<ExploreFilterState> = _filterState.asStateFlow()

  private val _syncUiState = MutableStateFlow<SyncUiState>(SyncUiState.Idle)
  val syncUiState: StateFlow<SyncUiState> = _syncUiState.asStateFlow()

  val filteredBikes: StateFlow<List<MotorcycleWithDetails>> =
    combine(allMotorcycles, _filterState) { bikes, filter -> applyFilters(bikes, filter) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  init {
    viewModelScope.launch {
      repository.ensureSeeded()
      val result = repository.syncFromCloud()
      _syncUiState.value = SyncUiState.Done(result)
    }
  }

  fun syncNow() {
    viewModelScope.launch {
      _syncUiState.value = SyncUiState.Syncing
      val result = repository.syncFromCloud()
      _syncUiState.value = SyncUiState.Done(result)
    }
  }

  fun observeMotorcycle(modelId: String): Flow<MotorcycleWithDetails?> =
    repository.observeMotorcycle(modelId)

  fun observePriceHistory(modelId: String): Flow<List<PriceHistoryEntity>> =
    repository.observePriceHistory(modelId)

  fun setThemeMode(mode: AppThemeMode) {
    viewModelScope.launch { repository.prefs.setThemeMode(mode) }
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch { repository.prefs.setLanguage(language) }
  }

  fun toggleLanguage() {
    val next = if (settings.value.language == AppLanguage.EN) AppLanguage.BN else AppLanguage.EN
    setLanguage(next)
  }

  fun setNotificationsEnabled(enabled: Boolean) {
    viewModelScope.launch { repository.prefs.setNotificationsEnabled(enabled) }
  }

  fun toggleFavorite(modelId: String) {
    viewModelScope.launch { repository.toggleFavorite(modelId) }
  }

  fun toggleCompare(modelId: String): Boolean = repository.toggleCompare(modelId)

  fun removeFromCompare(modelId: String) = repository.removeFromCompare(modelId)

  fun clearCompare() = repository.clearCompare()

  fun markAllNotificationsRead() {
    viewModelScope.launch { repository.markAllNotificationsRead() }
  }

  fun updateQuery(query: String) {
    _filterState.value = _filterState.value.copy(query = query, pageLimit = 12)
  }

  fun updateFilter(transform: (ExploreFilterState) -> ExploreFilterState) {
    _filterState.value = transform(_filterState.value)
  }

  fun loadMoreExploreItems() {
    _filterState.value = _filterState.value.copy(pageLimit = _filterState.value.pageLimit + 12)
  }

  fun resetFilters() {
    _filterState.value = ExploreFilterState()
  }

  fun computeBudgetRecommendations(budgetBdt: Int, usage: UsageStyle): List<BudgetRecommendation> =
    repository.recommendByBudget(allMotorcycles.value, budgetBdt, usage)

  suspend fun verifyImageUploadPin(pin: String) = repository.verifyBikeImagePin(pin)

  suspend fun uploadBikeImage(
    modelId: String,
    pin: String,
    imageBytes: ByteArray,
    mimeType: String,
  ): String = repository.uploadBikeImage(modelId, pin, imageBytes, mimeType)

  suspend fun submitCorrection(
    modelId: String,
    variantId: String?,
    fieldName: String,
    currentValue: String?,
    suggestedValue: String,
    evidenceUrl: String?,
    notes: String?,
  ): CorrectionSubmitResult =
    repository.submitCorrection(
      modelId = modelId,
      variantId = variantId,
      fieldName = fieldName,
      currentValue = currentValue,
      suggestedValue = suggestedValue,
      evidenceUrl = evidenceUrl,
      notes = notes,
    )

  companion object {
    fun applyFilters(
      bikes: List<MotorcycleWithDetails>,
      filter: ExploreFilterState,
    ): List<MotorcycleWithDetails> {
      val q = filter.query.trim().lowercase()
      val filtered =
        bikes.filter { item ->
          val m = item.model
          val brandName = item.brand?.name.orEmpty()
          val matchesQuery =
            q.isEmpty() ||
              m.name.lowercase().contains(q) ||
              m.nameBn.lowercase().contains(q) ||
              brandName.lowercase().contains(q) ||
              m.category.lowercase().contains(q) ||
              (m.cc?.toString()?.contains(q) == true)

          val matchesBrand = filter.brandId == null || m.brandId == filter.brandId
          val matchesCategory = filter.category == null || m.category == filter.category
          val matchesStatus =
            filter.availabilityStatus == null || m.availabilityStatus == filter.availabilityStatus

          val matchesCc =
            filter.ccBand.range == null ||
              (m.cc != null && m.cc in filter.ccBand.range)

          val matchesPrice =
            filter.priceBand.min == null ||
              item.variants.any { v ->
                val p = v.priceBdt
                p != null && p >= filter.priceBand.min && p <= (filter.priceBand.max ?: Int.MAX_VALUE)
              }

          val bikeFeatures = item.variants.flatMap { it.featuresList }.toSet()
          val matchesFeatures =
            filter.requiredFeatures.isEmpty() ||
              filter.requiredFeatures.all { req ->
                bikeFeatures.any { it.contains(req, ignoreCase = true) }
              }

          matchesQuery &&
            matchesBrand &&
            matchesCategory &&
            matchesStatus &&
            matchesCc &&
            matchesPrice &&
            matchesFeatures
        }

      return when (filter.sortOption) {
        SortOption.POPULARITY -> filtered.sortedByDescending { it.model.popularityScore }
        SortOption.PRICE_LOW ->
          filtered.sortedWith(
            compareBy<MotorcycleWithDetails> { it.startingPriceBdt ?: Int.MAX_VALUE }
              .thenByDescending { it.model.popularityScore }
          )
        SortOption.PRICE_HIGH ->
          filtered.sortedByDescending { it.startingPriceBdt ?: -1 }
        SortOption.CC_HIGH -> filtered.sortedByDescending { it.model.cc ?: -1 }
        SortOption.RECENT -> filtered.sortedByDescending { it.model.verifiedAt }
      }
    }

    fun factory(repository: MotopediaRepository): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return MotopediaViewModel(repository) as T
        }
      }
  }
}
