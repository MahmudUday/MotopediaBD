package com.example.ui.screens

import android.net.Uri

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.local.MotorcycleWithDetails
import com.example.data.local.PriceHistoryEntity
import com.example.data.local.VariantEntity
import com.example.data.repository.CorrectionSubmitResult
import com.example.ui.components.BikeImageBox
import com.example.ui.components.PriceHistoryChart
import com.example.ui.components.SpecRow
import com.example.ui.components.StatusBadge
import com.example.ui.components.openSafeHttpsUrl
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.formatBdt
import com.example.ui.i18n.formatSimpleNumber
import com.example.ui.i18n.localizedStatus
import com.example.ui.theme.UpcomingAmber
import com.example.ui.theme.VerifiedEmerald
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ModelDetailScreen(
  bike: MotorcycleWithDetails?,
  priceHistory: List<PriceHistoryEntity>,
  isFavorite: Boolean,
  isInCompare: Boolean,
  language: AppLanguage,
  strings: AppStrings,
  onBack: () -> Unit,
  onToggleFavorite: () -> Unit,
  onToggleCompare: () -> Unit,
  onSubmitCorrection:
    suspend (
      variantId: String?,
      fieldName: String,
      currentValue: String?,
      suggestedValue: String,
      evidenceUrl: String?,
      notes: String?,
    ) -> CorrectionSubmitResult,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var showCorrectionSheet by remember { mutableStateOf(false) }

  if (bike == null) {
    Box(
      modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
      contentAlignment = Alignment.Center,
    ) {
      CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
    return
  }

  val variants = bike.variants
  var selectedVariantId by remember(bike.model.id) {
    mutableStateOf(bike.defaultVariant?.id ?: variants.firstOrNull()?.id)
  }
  val selectedVariant: VariantEntity? =
    variants.firstOrNull { it.id == selectedVariantId } ?: bike.defaultVariant

  val modelName = if (language == AppLanguage.BN) bike.model.nameBn else bike.model.name
  val brandName =
    if (language == AppLanguage.BN) bike.brand?.nameBn ?: "" else bike.brand?.name ?: ""
  val summary = if (language == AppLanguage.BN) bike.model.summaryBn else bike.model.summaryEn

  val variantPriceHistory =
    priceHistory.filter { selectedVariant == null || it.variantId == selectedVariant.id }
      .ifEmpty { priceHistory }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = modelName,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        },
        actions = {
          IconButton(onClick = onToggleCompare, modifier = Modifier.testTag("detail_compare_button")) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.CompareArrows,
              contentDescription = strings.addToCompare,
              tint = if (isInCompare) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("detail_favorite_button")) {
            Icon(
              imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
              contentDescription = strings.favorites,
              tint = if (isFavorite) androidx.compose.ui.graphics.Color(0xFFF87171) else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Gallery (1–3 verified official images, or neutral placeholder)
      item {
        val images = bike.images.sortedBy { it.sortOrder }.take(3)
        if (images.isEmpty()) {
          BikeImageBox(
            imageUrl = null,
            contentDescription = modelName,
            modifier = Modifier.fillMaxWidth().height(210.dp),
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = strings.neutralPlaceholderNote,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(images, key = { it.id }) { img ->
              Column(modifier = Modifier.width(316.dp)) {
                BikeImageBox(
                  imageUrl = img.imageUrl.takeIf { img.isDisplayable },
                  contentDescription = "$modelName — ${img.sourceName}",
                  modifier = Modifier.fillMaxWidth().height(206.dp),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = if (!img.isDisplayable) strings.neutralPlaceholderNote
                    else "${strings.imageSourceLabel}: ${img.creditName ?: img.sourceName}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!img.contentLicense.isNullOrBlank()) {
                  Text(
                    text = "License: ${img.contentLicense}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (!img.sourceUrl.isNullOrBlank() && img.sourceUrl.startsWith("https://")) {
                  Text(
                    text = "Original source",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { openSafeHttpsUrl(context, img.sourceUrl) }.padding(vertical = 2.dp),
                  )
                }
                if (!img.permissionUrl.isNullOrBlank() && img.permissionUrl.startsWith("https://")) {
                  Text(
                    text = "Image reuse permission",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { openSafeHttpsUrl(context, img.permissionUrl) }.padding(vertical = 2.dp),
                  )
                }
              }
            }
          }
        }
      }

      // Title, Price, Status & Grey Market Advisory
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "$brandName • ${bike.model.category}",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            StatusBadge(status = selectedVariant?.availabilityStatus ?: bike.model.availabilityStatus, strings = strings)
          }

          Text(
            text = modelName,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Text(
            text = formatBdt(selectedVariant?.priceBdt, language),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = if (selectedVariant?.priceBdt != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("detail_variant_price"),
          )

          Text(
            text = summary,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )

          if (bike.model.availabilityStatus == "grey_market") {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(1.dp, UpcomingAmber.copy(alpha = 0.4f)),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.Info,
                  contentDescription = null,
                  tint = UpcomingAmber,
                )
                Text(
                  text = strings.greyMarketWarning,
                  style = MaterialTheme.typography.bodyMedium,
                  color = UpcomingAmber,
                )
              }
            }
          }
        }
      }

      // Variant Selector
      if (variants.isNotEmpty()) {
        item {
          Card(
            modifier = Modifier.animateContentSize(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp, pressedElevation = 14.dp),) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = strings.variantsTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                variants.forEach { variant ->
                  val vName =
                    if (language == AppLanguage.BN) variant.variantNameBn else variant.variantName
                  val isSelected = variant.id == selectedVariant?.id
                  FilterChip(
                    selected = isSelected,
                    onClick = { selectedVariantId = variant.id },
                    label = {
                      Text("$vName • ${formatBdt(variant.priceBdt, language)}")
                    },
                    modifier = Modifier.testTag("variant_chip_${variant.id}"),
                    colors =
                      FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        selectedContainerColor = MaterialTheme.colorScheme.onSurface,
                        selectedLabelColor = MaterialTheme.colorScheme.background,
                      ),
                  )
                }
              }
            }
          }
        }
      }

      // Variant Specifications: electric bikes use battery/range terminology instead of petrol fields.
      if (selectedVariant != null) {
        item {
          val isElectric = selectedVariant.displacementCc == 0
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp, pressedElevation = 14.dp),
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(
                text = strings.specifications,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(8.dp))

              SpecRow(if (isElectric) "Motor Type" else "Engine Type", selectedVariant.engineType, strings.unavailable)
              if (!isElectric) {
                SpecRow("Displacement", selectedVariant.displacementCc?.let { "${formatSimpleNumber(it, language)} cc" }, strings.unavailable)
                SpecRow("Max Power", selectedVariant.maxPower, strings.unavailable)
                SpecRow("Max Torque", selectedVariant.maxTorque, strings.unavailable)
                SpecRow("Cooling", selectedVariant.coolingSystem, strings.unavailable)
                SpecRow("Fuel System", selectedVariant.fuelSystem, strings.unavailable)
                SpecRow("Transmission", selectedVariant.transmission, strings.unavailable)
                SpecRow("Clutch", selectedVariant.clutchType, strings.unavailable)
                SpecRow("ABS / Braking Assist", selectedVariant.absType, strings.unavailable)
                SpecRow("Front Brake", selectedVariant.brakingFront, strings.unavailable)
                SpecRow("Rear Brake", selectedVariant.brakingRear, strings.unavailable)
                SpecRow("Front Suspension", selectedVariant.frontSuspension, strings.unavailable)
                SpecRow("Rear Suspension", selectedVariant.rearSuspension, strings.unavailable)
                SpecRow("Front Tire", selectedVariant.frontTire, strings.unavailable)
                SpecRow("Rear Tire", selectedVariant.rearTire, strings.unavailable)
                SpecRow("Kerb Weight", selectedVariant.kerbWeightKg?.let { "${formatSimpleNumber(it, language)} kg" }, strings.unavailable)
                SpecRow("Fuel Tank", selectedVariant.fuelCapacityL?.let { "${formatSimpleNumber(it, language)} L" }, strings.unavailable)
                SpecRow("Seat Height", selectedVariant.seatHeightMm?.let { "${formatSimpleNumber(it, language)} mm" }, strings.unavailable)
                SpecRow("Ground Clearance", selectedVariant.groundClearanceMm?.let { "${formatSimpleNumber(it, language)} mm" }, strings.unavailable)
                SpecRow("Claimed Mileage", selectedVariant.claimedMileageKmpl, strings.unavailable)
                SpecRow("Top Speed (Claimed)", selectedVariant.topSpeedKmph, strings.unavailable)
                SpecRow("Lighting", selectedVariant.lighting, strings.unavailable)
                SpecRow("Instrument Cluster", selectedVariant.instrumentCluster, strings.unavailable)
              } else {
                SpecRow("Displacement", "Electric Motor", strings.unavailable)
                SpecRow("Motor Power", selectedVariant.maxPower, strings.unavailable)
                SpecRow("Battery", selectedVariant.fuelSystem, strings.unavailable)
                val chargingTime = selectedVariant.featuresList.firstOrNull {
                  it.contains("charging", ignoreCase = true) && it.any(Char::isDigit)
                }?.replace(Regex("(?i)\\s*charging\\s*$"), "")?.removePrefix("Charging time: ")
                SpecRowIfAvailable("Charging Time", chargingTime, strings.unavailable)
                SpecRowIfAvailable("Transmission", selectedVariant.transmission, strings.unavailable)
                SpecRowIfAvailable("Braking Assist", selectedVariant.absType, strings.unavailable)
                SpecRowIfAvailable("Front Brake", selectedVariant.brakingFront, strings.unavailable)
                SpecRowIfAvailable("Rear Brake", selectedVariant.brakingRear, strings.unavailable)
                SpecRowIfAvailable("Front Suspension", selectedVariant.frontSuspension, strings.unavailable)
                SpecRowIfAvailable("Rear Suspension", selectedVariant.rearSuspension, strings.unavailable)
                SpecRowIfAvailable("Front Tire", selectedVariant.frontTire, strings.unavailable)
                SpecRowIfAvailable("Rear Tire", selectedVariant.rearTire, strings.unavailable)
                SpecRowIfAvailable("Kerb Weight", selectedVariant.kerbWeightKg?.let { "${formatSimpleNumber(it, language)} kg" }, strings.unavailable)
                SpecRowIfAvailable("Seat Height", selectedVariant.seatHeightMm?.let { "${formatSimpleNumber(it, language)} mm" }, strings.unavailable)
                SpecRowIfAvailable("Ground Clearance", selectedVariant.groundClearanceMm?.let { "${formatSimpleNumber(it, language)} mm" }, strings.unavailable)
                SpecRow("Range per Charge", selectedVariant.claimedMileageKmpl, strings.unavailable)
                SpecRow("Top Speed (Claimed)", selectedVariant.topSpeedKmph, strings.unavailable)
                SpecRowIfAvailable("Lighting", selectedVariant.lighting, strings.unavailable)
                SpecRowIfAvailable("Instrument Cluster", selectedVariant.instrumentCluster, strings.unavailable)
              }
              SpecRow(
                "Market Status",
                localizedStatus(selectedVariant.availabilityStatus, strings),
                strings.unavailable,
              )
              if (selectedVariant.featuresList.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = if (language == AppLanguage.BN) "প্রধান ফিচার" else "Highlights",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                selectedVariant.featuresList.forEach { feature ->
                  Text(
                    text = "• $feature",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }

      // Source transparency: missing values are not guessed or silently filled.
      if (selectedVariant != null) {
        item {
          val specValues = if (selectedVariant.displacementCc == 0) {
            // Count only core EV data that manufacturers routinely publish.
            // Optional chassis/electronics details stay hidden unless a source lists them.
            listOf(
              selectedVariant.engineType,
              selectedVariant.maxPower,
              selectedVariant.fuelSystem,
              selectedVariant.brakingFront,
              selectedVariant.brakingRear,
              selectedVariant.claimedMileageKmpl,
              selectedVariant.topSpeedKmph,
            )
          } else listOf(
            selectedVariant.engineType,
            selectedVariant.displacementCc?.toString(),
            selectedVariant.maxPower,
            selectedVariant.maxTorque,
            selectedVariant.coolingSystem,
            selectedVariant.fuelSystem,
            selectedVariant.transmission,
            selectedVariant.clutchType,
            selectedVariant.absType,
            selectedVariant.brakingFront,
            selectedVariant.brakingRear,
            selectedVariant.frontSuspension,
            selectedVariant.rearSuspension,
            selectedVariant.frontTire,
            selectedVariant.rearTire,
            selectedVariant.kerbWeightKg?.toString(),
            selectedVariant.fuelCapacityL?.toString(),
            selectedVariant.seatHeightMm?.toString(),
            selectedVariant.groundClearanceMm?.toString(),
            selectedVariant.claimedMileageKmpl,
            selectedVariant.topSpeedKmph,
            selectedVariant.lighting,
            selectedVariant.instrumentCluster,
          )
          val missingCount = specValues.count { it.isNullOrBlank() }
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp, pressedElevation = 14.dp),) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                text = if (language == AppLanguage.BN) "তথ্যের উৎস ও যাচাই" else "DATA SOURCES & COVERAGE",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = if (language == AppLanguage.BN)
                  "এই ভ্যারিয়েন্টে " + missingCount.toString() + "টি গুরুত্বপূর্ণ EV তথ্য নির্ভরযোগ্য উৎসে পাওয়া যায়নি। নির্মাতার অপ্রকাশিত ঐচ্ছিক তথ্য অনুমান করে দেখানো হচ্ছে না।"
                else if (selectedVariant.displacementCc == 0) "$missingCount core EV specification fields are not available from a reliable source. Optional unpublished details are not guessed." else "$missingCount specification fields are not currently available from a reliable source. Missing values are not guessed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (selectedVariant.verificationStatus != "verified") {
                Text(
                  text = if (language == AppLanguage.BN)
                    "যাচাই অবস্থা: প্রাথমিক তথ্য — নির্মাতা/ডিলারের কাছ থেকে আরও নিশ্চিতকরণ প্রয়োজন।"
                  else "Verification status: provisional — further confirmation from the manufacturer or distributor is needed.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.error,
                )
              }
              if (!selectedVariant.sourceUrl.isNullOrBlank()) {
                OutlinedButton(
                  onClick = { openSafeHttpsUrl(context, selectedVariant.sourceUrl) },
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(if (language == AppLanguage.BN) "ভ্যারিয়েন্টের মূল উৎস দেখো" else "Open variant source")
                }
              }
              if (!bike.model.officialSourceUrl.isNullOrBlank() &&
                bike.model.officialSourceUrl != selectedVariant.sourceUrl
              ) {
                OutlinedButton(
                  onClick = { openSafeHttpsUrl(context, bike.model.officialSourceUrl) },
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(if (language == AppLanguage.BN) "ব্র্যান্ডের অফিসিয়াল উৎস" else "Open brand source")
                }
              }
              OutlinedButton(
                onClick = {
                  val query = Uri.encode("$brandName $modelName official specifications Bangladesh")
                  openSafeHttpsUrl(context, "https://www.google.com/search?q=$query")
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(if (language == AppLanguage.BN) "আরও স্পেসিফিকেশন খুঁজুন" else "Find more specifications")
              }
            }
          }
        }
      }

      // Price History
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        
          elevation = CardDefaults.cardElevation(defaultElevation = 8.dp, pressedElevation = 14.dp),) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = strings.priceHistory,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (variantPriceHistory.isEmpty()) {
              Text(
                text =
                  if (language == AppLanguage.BN)
                    "এখনো একাধিক ঐতিহাসিক মূল্য পরিবর্তন রেকর্ড হয়নি।"
                  else "No prior historical price shifts recorded yet for this variant.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              PriceHistoryChart(entries = variantPriceHistory, language = language)
            }
          }
        }
      }

      // Verification, Source & Community Correction Submission
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        
          elevation = CardDefaults.cardElevation(defaultElevation = 8.dp, pressedElevation = 14.dp),) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Filled.Verified, contentDescription = null, tint = VerifiedEmerald)
              Text(
                text = strings.verificationSource,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }

            Text(
              text = "${strings.verifiedDate}: ${(selectedVariant?.verifiedAt ?: bike.model.verifiedAt).take(10)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val sourceUrl = selectedVariant?.sourceUrl ?: bike.model.officialSourceUrl
            if (!sourceUrl.isNullOrBlank() && sourceUrl.startsWith("https://")) {
              Row(
                modifier =
                  Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { openSafeHttpsUrl(context, sourceUrl) }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                  contentDescription = "Open official source",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = sourceUrl,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            } else {
              Text(
                text = strings.unavailable,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            OutlinedButton(
              onClick = { showCorrectionSheet = true },
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("report_correction_button"),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Icon(Icons.Filled.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(strings.reportCorrection, color = MaterialTheme.colorScheme.onSurface)
            }
          }
        }
      }
    }
  }

  if (showCorrectionSheet) {
    var selectedField by remember { mutableStateOf("price_bdt") }
    var suggestedValue by remember { mutableStateOf("") }
    var evidenceUrl by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    val fields =
      listOf(
        "price_bdt" to "Price (BDT)",
        "availability_status" to "Availability",
        "max_power" to "Max Power",
        "abs_type" to "ABS Type",
        "claimed_mileage_kmpl" to "Mileage",
        "other" to "Other",
      )

    ModalBottomSheet(
      onDismissRequest = { showCorrectionSheet = false },
      containerColor = MaterialTheme.colorScheme.surfaceVariant,
      contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(strings.reportCorrection, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(
          text =
            if (language == AppLanguage.BN)
              "সংশোধিত তথ্য অনুমোদিত উৎসের সাথে স্বয়ংক্রিয় যাচাইয়ের পর প্রকাশিত হয়।"
            else "Corrections are rate-limited and cross-checked against official sources before publishing.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          fields.forEach { (key, label) ->
            FilterChip(
              selected = selectedField == key,
              onClick = { selectedField = key },
              label = { Text(label) },
            )
          }
        }

        OutlinedTextField(
          value = suggestedValue,
          onValueChange = { suggestedValue = it },
          label = { Text("Suggested Value") },
          modifier = Modifier.fillMaxWidth().testTag("correction_value_input"),
          singleLine = true,
        )

        OutlinedTextField(
          value = evidenceUrl,
          onValueChange = { evidenceUrl = it },
          label = { Text("Official Source URL (https://..., optional)") },
          modifier = Modifier.fillMaxWidth(),
          singleLine = true,
        )

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Notes (optional)") },
          modifier = Modifier.fillMaxWidth(),
          maxLines = 3,
        )

        if (feedbackMessage != null) {
          Text(
            text = feedbackMessage!!,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        Button(
          onClick = {
            if (suggestedValue.isBlank()) {
              feedbackMessage = "Please enter a suggested value."
              return@Button
            }
            submitting = true
            scope.launch {
              val res =
                onSubmitCorrection(
                  selectedVariant?.id,
                  selectedField,
                  selectedVariant?.priceBdt?.toString(),
                  suggestedValue,
                  evidenceUrl.takeIf { it.isNotBlank() },
                  notes.takeIf { it.isNotBlank() },
                )
              submitting = false
              feedbackMessage =
                when (res) {
                  is CorrectionSubmitResult.Submitted ->
                    "Submitted for automated verification. Thank you!"
                  is CorrectionSubmitResult.RateLimited -> res.message
                  is CorrectionSubmitResult.OfflineOrUnconfigured -> res.message
                  is CorrectionSubmitResult.Failed -> res.message
                }
            }
          },
          enabled = !submitting,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("correction_submit_button"),
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface, contentColor = MaterialTheme.colorScheme.background),
        ) {
          Text(if (submitting) "Submitting..." else strings.submit)
        }

        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }
}


@Composable
private fun SpecRowIfAvailable(label: String, value: String?, unavailableLabel: String) {
  if (!value.isNullOrBlank()) {
    SpecRow(label, value, unavailableLabel)
  }
}
