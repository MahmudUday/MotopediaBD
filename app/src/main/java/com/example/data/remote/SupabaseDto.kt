package com.example.data.remote

import com.example.data.local.BrandEntity
import com.example.data.local.EncyclopediaEntity
import com.example.data.local.GuideEntity
import com.example.data.local.ModelEntity
import com.example.data.local.ModelImageEntity
import com.example.data.local.NewsEntity
import com.example.data.local.PriceHistoryEntity
import com.example.data.local.ShowroomEntity
import com.example.data.local.VariantEntity
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

@JsonClass(generateAdapter = true)
data class BrandDto(
  val id: String,
  val name: String,
  @Json(name = "name_bn") val nameBn: String,
  val country: String,
  @Json(name = "official_distributor_bd") val officialDistributorBd: String? = null,
  @Json(name = "official_website") val officialWebsite: String? = null,
  @Json(name = "is_active") val isActive: Boolean = true,
) {
  fun toEntity() =
    BrandEntity(
      id = id,
      name = name,
      nameBn = nameBn,
      country = country,
      officialDistributorBd = officialDistributorBd,
      officialWebsite = officialWebsite,
      isActive = isActive,
    )
}

@JsonClass(generateAdapter = true)
data class ModelDto(
  val id: String,
  @Json(name = "brand_id") val brandId: String,
  val slug: String,
  val name: String,
  @Json(name = "name_bn") val nameBn: String,
  val category: String,
  @Json(name = "availability_status") val availabilityStatus: String,
  val cc: Int? = null,
  @Json(name = "is_featured") val isFeatured: Boolean = false,
  @Json(name = "is_trending") val isTrending: Boolean = false,
  @Json(name = "popularity_score") val popularityScore: Int = 0,
  @Json(name = "summary_en") val summaryEn: String,
  @Json(name = "summary_bn") val summaryBn: String,
  @Json(name = "launch_window_bd") val launchWindowBd: String? = null,
  @Json(name = "official_source_url") val officialSourceUrl: String? = null,
  @Json(name = "verification_status") val verificationStatus: String = "verified",
  @Json(name = "confidence_score") val confidenceScore: Double = 1.0,
  @Json(name = "verified_at") val verifiedAt: String,
) {
  fun toEntity() =
    ModelEntity(
      id = id,
      brandId = brandId,
      slug = slug,
      name = name,
      nameBn = nameBn,
      category = category,
      availabilityStatus = availabilityStatus,
      cc = cc,
      isFeatured = isFeatured,
      isTrending = isTrending,
      popularityScore = popularityScore,
      summaryEn = summaryEn,
      summaryBn = summaryBn,
      launchWindowBd = launchWindowBd,
      officialSourceUrl = officialSourceUrl,
      verificationStatus = verificationStatus,
      confidenceScore = confidenceScore,
      verifiedAt = verifiedAt,
    )
}

@JsonClass(generateAdapter = true)
data class VariantDto(
  val id: String,
  @Json(name = "model_id") val modelId: String,
  @Json(name = "variant_name") val variantName: String,
  @Json(name = "variant_name_bn") val variantNameBn: String,
  @Json(name = "is_default") val isDefault: Boolean = false,
  @Json(name = "price_bdt") val priceBdt: Int? = null,
  @Json(name = "availability_status") val availabilityStatus: String,
  @Json(name = "engine_type") val engineType: String? = null,
  @Json(name = "displacement_cc") val displacementCc: Int? = null,
  @Json(name = "max_power") val maxPower: String? = null,
  @Json(name = "max_torque") val maxTorque: String? = null,
  @Json(name = "cooling_system") val coolingSystem: String? = null,
  @Json(name = "fuel_system") val fuelSystem: String? = null,
  val transmission: String? = null,
  @Json(name = "clutch_type") val clutchType: String? = null,
  @Json(name = "abs_type") val absType: String? = null,
  @Json(name = "braking_front") val brakingFront: String? = null,
  @Json(name = "braking_rear") val brakingRear: String? = null,
  @Json(name = "front_suspension") val frontSuspension: String? = null,
  @Json(name = "rear_suspension") val rearSuspension: String? = null,
  @Json(name = "front_tire") val frontTire: String? = null,
  @Json(name = "rear_tire") val rearTire: String? = null,
  @Json(name = "kerb_weight_kg") val kerbWeightKg: Double? = null,
  @Json(name = "fuel_capacity_l") val fuelCapacityL: Double? = null,
  @Json(name = "seat_height_mm") val seatHeightMm: Int? = null,
  @Json(name = "ground_clearance_mm") val groundClearanceMm: Int? = null,
  @Json(name = "claimed_mileage_kmpl") val claimedMileageKmpl: String? = null,
  @Json(name = "top_speed_kmph") val topSpeedKmph: String? = null,
  val lighting: String? = null,
  @Json(name = "instrument_cluster") val instrumentCluster: String? = null,
  val features: List<String> = emptyList(),
  @Json(name = "source_url") val sourceUrl: String? = null,
  @Json(name = "verification_status") val verificationStatus: String = "verified",
  @Json(name = "verified_at") val verifiedAt: String,
) {
  fun toEntity() =
    VariantEntity(
      id = id,
      modelId = modelId,
      variantName = variantName,
      variantNameBn = variantNameBn,
      isDefault = isDefault,
      priceBdt = priceBdt,
      availabilityStatus = availabilityStatus,
      engineType = engineType,
      displacementCc = displacementCc,
      maxPower = maxPower,
      maxTorque = maxTorque,
      coolingSystem = coolingSystem,
      fuelSystem = fuelSystem,
      transmission = transmission,
      clutchType = clutchType,
      absType = absType,
      brakingFront = brakingFront,
      brakingRear = brakingRear,
      frontSuspension = frontSuspension,
      rearSuspension = rearSuspension,
      frontTire = frontTire,
      rearTire = rearTire,
      kerbWeightKg = kerbWeightKg,
      fuelCapacityL = fuelCapacityL,
      seatHeightMm = seatHeightMm,
      groundClearanceMm = groundClearanceMm,
      claimedMileageKmpl = claimedMileageKmpl,
      topSpeedKmph = topSpeedKmph,
      lighting = lighting,
      instrumentCluster = instrumentCluster,
      featuresPipeSeparated = features.joinToString("|"),
      sourceUrl = sourceUrl,
      verificationStatus = verificationStatus,
      verifiedAt = verifiedAt,
    )
}

@JsonClass(generateAdapter = true)
data class ModelImageDto(
  val id: String,
  @Json(name = "model_id") val modelId: String,
  @Json(name = "variant_id") val variantId: String? = null,
  @Json(name = "storage_path") val storagePath: String? = null,
  @Json(name = "image_url") val imageUrl: String? = null,
  @Json(name = "source_name") val sourceName: String,
  @Json(name = "source_url") val sourceUrl: String? = null,
  @Json(name = "permission_status") val permissionStatus: String,
  @Json(name = "verification_status") val verificationStatus: String = "verified",
  @Json(name = "verified_at") val verifiedAt: String,
  @Json(name = "sort_order") val sortOrder: Int = 0,
  @Json(name = "original_image_url") val originalImageUrl: String? = null,
  @Json(name = "credit_name") val creditName: String? = null,
  @Json(name = "content_license") val contentLicense: String? = null,
  @Json(name = "permission_url") val permissionUrl: String? = null,
  @Json(name = "reuse_allowed") val reuseAllowed: Boolean = false,
  @Json(name = "discovered_at") val discoveredAt: String? = null,
) {
  fun toEntity() =
    ModelImageEntity(
      id = id,
      modelId = modelId,
      variantId = variantId,
      storagePath = storagePath,
      imageUrl = imageUrl,
      sourceName = sourceName,
      sourceUrl = sourceUrl,
      permissionStatus = permissionStatus,
      verificationStatus = verificationStatus,
      verifiedAt = verifiedAt,
      sortOrder = sortOrder,
      originalImageUrl = originalImageUrl,
      creditName = creditName,
      contentLicense = contentLicense,
      permissionUrl = permissionUrl,
      reuseAllowed = reuseAllowed,
      discoveredAt = discoveredAt,
    )
}

@JsonClass(generateAdapter = true)
data class PriceHistoryDto(
  val id: String,
  @Json(name = "variant_id") val variantId: String,
  @Json(name = "model_id") val modelId: String,
  @Json(name = "price_bdt") val priceBdt: Int,
  @Json(name = "previous_price_bdt") val previousPriceBdt: Int? = null,
  @Json(name = "change_reason") val changeReason: String? = null,
  @Json(name = "source_url") val sourceUrl: String? = null,
  @Json(name = "recorded_at") val recordedAt: String,
  @Json(name = "verified_at") val verifiedAt: String,
) {
  fun toEntity() =
    PriceHistoryEntity(
      id = id,
      variantId = variantId,
      modelId = modelId,
      priceBdt = priceBdt,
      previousPriceBdt = previousPriceBdt,
      changeReason = changeReason,
      sourceUrl = sourceUrl,
      recordedAt = recordedAt,
      verifiedAt = verifiedAt,
    )
}

@JsonClass(generateAdapter = true)
data class NewsDto(
  val id: String,
  @Json(name = "external_hash") val externalHash: String,
  @Json(name = "title_en") val titleEn: String,
  @Json(name = "title_bn") val titleBn: String,
  @Json(name = "summary_en") val summaryEn: String,
  @Json(name = "summary_bn") val summaryBn: String,
  val category: String,
  @Json(name = "brand_name") val brandName: String? = null,
  @Json(name = "source_name") val sourceName: String,
  @Json(name = "source_url") val sourceUrl: String,
  @Json(name = "image_url") val imageUrl: String? = null,
  @Json(name = "published_at") val publishedAt: String,
  @Json(name = "verification_status") val verificationStatus: String = "verified",
  @Json(name = "article_body_en") val articleBodyEn: String? = null,
  @Json(name = "article_body_bn") val articleBodyBn: String? = null,
) {
  fun toEntity() =
    NewsEntity(
      id = id,
      externalHash = externalHash,
      titleEn = titleEn,
      titleBn = titleBn,
      summaryEn = summaryEn,
      summaryBn = summaryBn,
      category = category,
      brandName = brandName,
      sourceName = sourceName,
      sourceUrl = sourceUrl,
      imageUrl = imageUrl,
      publishedAt = publishedAt,
      verificationStatus = verificationStatus,
      articleBodyEn = articleBodyEn,
      articleBodyBn = articleBodyBn,
    )
}

@JsonClass(generateAdapter = true)
data class ShowroomDto(
  val id: String,
  @Json(name = "brand_id") val brandId: String? = null,
  @Json(name = "brand_name") val brandName: String,
  val name: String,
  val division: String,
  val district: String,
  val address: String,
  val phone: String? = null,
  val latitude: Double? = null,
  val longitude: Double? = null,
  @Json(name = "is_authorized") val isAuthorized: Boolean = true,
  @Json(name = "source_url") val sourceUrl: String? = null,
  @Json(name = "verified_at") val verifiedAt: String,
) {
  fun toEntity() =
    ShowroomEntity(
      id = id,
      brandId = brandId,
      brandName = brandName,
      name = name,
      division = division,
      district = district,
      address = address,
      phone = phone,
      latitude = latitude,
      longitude = longitude,
      isAuthorized = isAuthorized,
      sourceUrl = sourceUrl,
      verifiedAt = verifiedAt,
    )
}

@JsonClass(generateAdapter = true)
data class GuideDto(
  val id: String,
  val slug: String,
  @Json(name = "title_en") val titleEn: String,
  @Json(name = "title_bn") val titleBn: String,
  val category: String,
  val difficulty: String,
  @Json(name = "summary_en") val summaryEn: String,
  @Json(name = "summary_bn") val summaryBn: String,
  @Json(name = "steps_en") val stepsEn: List<String> = emptyList(),
  @Json(name = "steps_bn") val stepsBn: List<String> = emptyList(),
) {
  fun toEntity(moshi: Moshi): GuideEntity {
    val listType = Types.newParameterizedType(List::class.java, String::class.java)
    val adapter = moshi.adapter<List<String>>(listType)
    return GuideEntity(
      id = id,
      slug = slug,
      titleEn = titleEn,
      titleBn = titleBn,
      category = category,
      difficulty = difficulty,
      summaryEn = summaryEn,
      summaryBn = summaryBn,
      stepsEnJson = adapter.toJson(stepsEn),
      stepsBnJson = adapter.toJson(stepsBn),
    )
  }
}

@JsonClass(generateAdapter = true)
data class EncyclopediaDto(
  val id: String,
  val slug: String,
  @Json(name = "term_en") val termEn: String,
  @Json(name = "term_bn") val termBn: String,
  val category: String,
  @Json(name = "short_def_en") val shortDefEn: String,
  @Json(name = "short_def_bn") val shortDefBn: String,
  @Json(name = "detail_en") val detailEn: String,
  @Json(name = "detail_bn") val detailBn: String,
) {
  fun toEntity() =
    EncyclopediaEntity(
      id = id,
      slug = slug,
      termEn = termEn,
      termBn = termBn,
      category = category,
      shortDefEn = shortDefEn,
      shortDefBn = shortDefBn,
      detailEn = detailEn,
      detailBn = detailBn,
    )
}

@JsonClass(generateAdapter = true)
data class SeedPayloadDto(
  val brands: List<BrandDto> = emptyList(),
  val models: List<ModelDto> = emptyList(),
  val variants: List<VariantDto> = emptyList(),
  val images: List<ModelImageDto> = emptyList(),
  val priceHistory: List<PriceHistoryDto> = emptyList(),
  val news: List<NewsDto> = emptyList(),
  val showrooms: List<ShowroomDto> = emptyList(),
  val guides: List<GuideDto> = emptyList(),
  val encyclopedia: List<EncyclopediaDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class CorrectionRequestDto(
  @Json(name = "model_id") val modelId: String,
  @Json(name = "variant_id") val variantId: String?,
  @Json(name = "field_name") val fieldName: String,
  @Json(name = "current_value") val currentValue: String?,
  @Json(name = "suggested_value") val suggestedValue: String,
  @Json(name = "evidence_url") val evidenceUrl: String?,
  val notes: String?,
  @Json(name = "device_id") val deviceId: String,
)

@JsonClass(generateAdapter = true)
data class CorrectionResponseDto(
  val accepted: Boolean = false,
  val status: String? = null,
  val error: String? = null,
)
