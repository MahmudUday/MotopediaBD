package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "brands")
data class BrandEntity(
  @PrimaryKey val id: String,
  val name: String,
  val nameBn: String,
  val country: String,
  val officialDistributorBd: String?,
  val officialWebsite: String?,
  val isActive: Boolean = true,
)

@Entity(
  tableName = "models",
  indices = [Index("brandId"), Index("availabilityStatus"), Index("category"), Index("cc")],
)
data class ModelEntity(
  @PrimaryKey val id: String,
  val brandId: String,
  val slug: String,
  val name: String,
  val nameBn: String,
  val category: String,
  val availabilityStatus: String,
  val cc: Int?,
  val isFeatured: Boolean,
  val isTrending: Boolean,
  val popularityScore: Int,
  val summaryEn: String,
  val summaryBn: String,
  val launchWindowBd: String?,
  val officialSourceUrl: String?,
  val verificationStatus: String,
  val confidenceScore: Double,
  val verifiedAt: String,
)

@Entity(
  tableName = "model_variants",
  foreignKeys =
    [
      ForeignKey(
        entity = ModelEntity::class,
        parentColumns = ["id"],
        childColumns = ["modelId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("modelId"), Index("priceBdt")],
)
data class VariantEntity(
  @PrimaryKey val id: String,
  val modelId: String,
  val variantName: String,
  val variantNameBn: String,
  val isDefault: Boolean,
  val priceBdt: Int?,
  val availabilityStatus: String,
  val engineType: String?,
  val displacementCc: Int?,
  val maxPower: String?,
  val maxTorque: String?,
  val coolingSystem: String?,
  val fuelSystem: String?,
  val transmission: String?,
  val clutchType: String?,
  val absType: String?,
  val brakingFront: String?,
  val brakingRear: String?,
  val frontSuspension: String?,
  val rearSuspension: String?,
  val frontTire: String?,
  val rearTire: String?,
  val kerbWeightKg: Double?,
  val fuelCapacityL: Double?,
  val seatHeightMm: Int?,
  val groundClearanceMm: Int?,
  val claimedMileageKmpl: String?,
  val topSpeedKmph: String?,
  val lighting: String?,
  val instrumentCluster: String?,
  val featuresPipeSeparated: String,
  val sourceUrl: String?,
  val verificationStatus: String,
  val verifiedAt: String,
) {
  val featuresList: List<String>
    get() =
      featuresPipeSeparated
        .split("|")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
}

@Entity(
  tableName = "model_images",
  foreignKeys =
    [
      ForeignKey(
        entity = ModelEntity::class,
        parentColumns = ["id"],
        childColumns = ["modelId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("modelId")],
)
data class ModelImageEntity(
  @PrimaryKey val id: String,
  val modelId: String,
  val variantId: String?,
  val storagePath: String?,
  val imageUrl: String?,
  val sourceName: String,
  val sourceUrl: String?,
  val permissionStatus: String,
  val verificationStatus: String,
  val verifiedAt: String,
  val sortOrder: Int,
  val originalImageUrl: String? = null,
  val creditName: String? = null,
  val contentLicense: String? = null,
  val permissionUrl: String? = null,
  @ColumnInfo(defaultValue = "0") val reuseAllowed: Boolean = false,
  val discoveredAt: String? = null,
) {
  // Render only verified images whose reuse permission has been explicitly confirmed.
  val isDisplayable: Boolean
    get() = !imageUrl.isNullOrBlank() && reuseAllowed && verificationStatus == "verified" &&
      permissionStatus in setOf("manufacturer_authorized", "distributor_authorized", "editorial_permitted")
}

@Entity(tableName = "price_history", indices = [Index("modelId"), Index("variantId")])
data class PriceHistoryEntity(
  @PrimaryKey val id: String,
  val variantId: String,
  val modelId: String,
  val priceBdt: Int,
  val previousPriceBdt: Int?,
  val changeReason: String?,
  val sourceUrl: String?,
  val recordedAt: String,
  val verifiedAt: String,
)

@Entity(tableName = "news_articles", indices = [Index("publishedAt")])
data class NewsEntity(
  @PrimaryKey val id: String,
  val externalHash: String,
  val titleEn: String,
  val titleBn: String,
  val summaryEn: String,
  val summaryBn: String,
  val category: String,
  val brandName: String?,
  val sourceName: String,
  val sourceUrl: String,
  val imageUrl: String?,
  val publishedAt: String,
  val verificationStatus: String,
  val articleBodyEn: String? = null,
  val articleBodyBn: String? = null,
)

@Entity(tableName = "showrooms", indices = [Index("division"), Index("brandName")])
data class ShowroomEntity(
  @PrimaryKey val id: String,
  val brandId: String?,
  val brandName: String,
  val name: String,
  val division: String,
  val district: String,
  val address: String,
  val phone: String?,
  val latitude: Double?,
  val longitude: Double?,
  val isAuthorized: Boolean,
  val sourceUrl: String?,
  val verifiedAt: String,
)

@Entity(tableName = "guides")
data class GuideEntity(
  @PrimaryKey val id: String,
  val slug: String,
  val titleEn: String,
  val titleBn: String,
  val category: String,
  val difficulty: String,
  val summaryEn: String,
  val summaryBn: String,
  val stepsEnJson: String,
  val stepsBnJson: String,
)

@Entity(tableName = "encyclopedia_entries")
data class EncyclopediaEntity(
  @PrimaryKey val id: String,
  val slug: String,
  val termEn: String,
  val termBn: String,
  val category: String,
  val shortDefEn: String,
  val shortDefBn: String,
  val detailEn: String,
  val detailBn: String,
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
  @PrimaryKey val modelId: String,
  val savedAtEpochMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "app_notifications")
data class AppNotificationEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val titleEn: String,
  val titleBn: String,
  val bodyEn: String,
  val bodyBn: String,
  val type: String, // new_model, price_change, news
  val targetId: String?,
  val isRead: Boolean = false,
  val createdAtEpochMs: Long = System.currentTimeMillis(),
)

data class MotorcycleWithDetails(
  @Embedded val model: ModelEntity,
  @Relation(parentColumn = "brandId", entityColumn = "id") val brand: BrandEntity?,
  @Relation(parentColumn = "id", entityColumn = "modelId") val variants: List<VariantEntity>,
  @Relation(parentColumn = "id", entityColumn = "modelId") val images: List<ModelImageEntity>,
) {
  val defaultVariant: VariantEntity?
    get() = variants.firstOrNull { it.isDefault } ?: variants.firstOrNull()

  val startingPriceBdt: Int?
    get() = variants.mapNotNull { it.priceBdt }.minOrNull()

  // Only app-delivery images may be rendered. originalImageUrl is provenance/reference data,
  // not a public display URL; it may point to an image whose reuse is not authorized.
  val primaryImage: ModelImageEntity?
    get() = images.sortedBy { it.sortOrder }
      .firstOrNull { it.isDisplayable }
}
