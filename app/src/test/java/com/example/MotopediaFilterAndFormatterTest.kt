package com.example

import com.example.data.local.AppLanguage
import com.example.data.local.BrandEntity
import com.example.data.local.ModelEntity
import com.example.data.local.ModelImageEntity
import com.example.data.local.MotorcycleWithDetails
import com.example.data.local.VariantEntity
import com.example.ui.i18n.formatBdt
import com.example.ui.viewmodel.CcBand
import com.example.ui.viewmodel.ExploreFilterState
import com.example.ui.viewmodel.MotopediaViewModel
import com.example.ui.viewmodel.PriceBand
import com.example.ui.viewmodel.SortOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MotopediaFilterAndFormatterTest {

  private fun sampleBike(
    id: String,
    name: String,
    brandId: String,
    category: String,
    status: String,
    cc: Int?,
    price: Int?,
    features: String,
  ): MotorcycleWithDetails =
    MotorcycleWithDetails(
      model =
        ModelEntity(
          id = id,
          brandId = brandId,
          slug = id,
          name = name,
          nameBn = name,
          category = category,
          availabilityStatus = status,
          cc = cc,
          isFeatured = true,
          isTrending = true,
          popularityScore = 90,
          summaryEn = "Summary",
          summaryBn = "সারসংক্ষেপ",
          launchWindowBd = null,
          officialSourceUrl = null,
          verificationStatus = "verified",
          confidenceScore = 0.95,
          verifiedAt = "2026-12-01T00:00:00Z",
        ),
      brand = BrandEntity(brandId, brandId.uppercase(), brandId, "Japan", null, null, true),
      variants =
        listOf(
          VariantEntity(
            id = "v_$id",
            modelId = id,
            variantName = "Std",
            variantNameBn = "স্ট্যান্ডার্ড",
            isDefault = true,
            priceBdt = price,
            availabilityStatus = status,
            engineType = null,
            displacementCc = cc,
            maxPower = null,
            maxTorque = null,
            coolingSystem = null,
            fuelSystem = null,
            transmission = null,
            clutchType = null,
            absType = null,
            brakingFront = null,
            brakingRear = null,
            frontSuspension = null,
            rearSuspension = null,
            frontTire = null,
            rearTire = null,
            kerbWeightKg = null,
            fuelCapacityL = null,
            seatHeightMm = null,
            groundClearanceMm = null,
            claimedMileageKmpl = null,
            topSpeedKmph = null,
            lighting = null,
            instrumentCluster = null,
            featuresPipeSeparated = features,
            sourceUrl = null,
            verificationStatus = "verified",
            verifiedAt = "2026-12-01T00:00:00Z",
          )
        ),
      images = emptyList(),
    )

  @Test
  fun `unapproved original image url is never selected for display`() {
    val bike = sampleBike("image-check", "Test Bike", "test", "Sports", "current", 150, null, "")
      .copy(images = listOf(
        ModelImageEntity(
          id = "unapproved", modelId = "image-check", variantId = null,
          storagePath = "image-check/unapproved.jpg", imageUrl = "https://cdn.example.com/unapproved.jpg", sourceName = "External source",
          sourceUrl = "https://example.com/source", permissionStatus = "pending_verification",
          verificationStatus = "verified", verifiedAt = "2026-12-01T00:00:00Z", sortOrder = 0,
          originalImageUrl = "https://example.com/image.jpg", reuseAllowed = false,
        )
      ))
    assertNull(bike.primaryImage)
  }

  @Test
  fun `approved app image is selected for display`() {
    val bike = sampleBike("image-ok", "Test Bike", "test", "Sports", "current", 150, null, "")
      .copy(images = listOf(
        ModelImageEntity(
          id = "approved", modelId = "image-ok", variantId = null,
          storagePath = "image-ok/approved.jpg", imageUrl = "https://cdn.example.com/approved.jpg",
          sourceName = "Licensed source", sourceUrl = "https://example.com/source",
          permissionStatus = "editorial_permitted", verificationStatus = "verified",
          verifiedAt = "2026-12-01T00:00:00Z", sortOrder = 0,
          originalImageUrl = "https://example.com/original.jpg", reuseAllowed = true,
        )
      ))
    assertEquals("approved", bike.primaryImage?.id)
  }

  @Test
  fun `bdt formatting uses south asian grouping and bangla numerals`() {
    assertEquals("৳2,75,500", formatBdt(275500, AppLanguage.EN))
    assertEquals("৳২,৭৫,৫০০", formatBdt(275500, AppLanguage.BN))
    assertEquals("Price Not Disclosed", formatBdt(null, AppLanguage.EN))
  }

  @Test
  fun `filters by cc band, price band, status, and features`() {
    val bikes =
      listOf(
        sampleBike("r15", "Yamaha R15 V4", "yamaha", "Sports", "current", 155, 595000, "Dual-Channel ABS|FI|Slipper Clutch"),
        sampleBike("n160", "Bajaj Pulsar N160", "bajaj", "Naked", "current", 164, 275500, "Dual-Channel ABS|FI"),
        sampleBike("classic", "Royal Enfield Classic 350", "re", "Cruiser", "current", 349, 405000, "Single-Channel ABS|FI"),
        sampleBike("exmotion", "Honda CB150R ExMotion", "honda", "Cafe Racer", "grey_market", 149, null, "Dual-Channel ABS"),
      )

    val dualAbsMidBudget =
      MotopediaViewModel.applyFilters(
        bikes,
        ExploreFilterState(
          availabilityStatus = "current",
          priceBand = PriceBand.FROM_2L_TO_35L,
          requiredFeatures = setOf("Dual-Channel ABS"),
        ),
      )
    assertEquals(1, dualAbsMidBudget.size)
    assertEquals("n160", dualAbsMidBudget.first().model.id)

    val highCc =
      MotopediaViewModel.applyFilters(
        bikes,
        ExploreFilterState(ccBand = CcBand.CLASS_251_375, sortOption = SortOption.CC_HIGH),
      )
    assertEquals(1, highCc.size)
    assertEquals("classic", highCc.first().model.id)

    val grey =
      MotopediaViewModel.applyFilters(
        bikes,
        ExploreFilterState(availabilityStatus = "grey_market"),
      )
    assertTrue(grey.single().model.id == "exmotion")
  }
}
