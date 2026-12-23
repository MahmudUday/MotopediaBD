package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.local.MotorcycleWithDetails
import com.example.data.local.VariantEntity
import com.example.ui.components.BikeImageBox
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.formatBdt
import com.example.ui.i18n.formatSimpleNumber
import com.example.ui.i18n.localizedStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompareScreen(
  allBikes: List<MotorcycleWithDetails>,
  compareIds: List<String>,
  language: AppLanguage,
  strings: AppStrings,
  onAddCompare: (String) -> Unit,
  onRemoveCompare: (String) -> Unit,
  onClearCompare: () -> Unit,
  onOpenModel: (String) -> Unit,
) {
  var showPicker by remember { mutableStateOf(false) }
  var pickerQuery by remember { mutableStateOf("") }
  val selectedVariantIds = remember { mutableStateMapOf<String, String>() }

  val selectedBikes = compareIds.mapNotNull { id -> allBikes.firstOrNull { it.model.id == id } }
  val selectedVariants: List<Pair<MotorcycleWithDetails, VariantEntity?>> =
    selectedBikes.map { bike ->
      val vId = selectedVariantIds[bike.model.id]
      val variant = bike.variants.firstOrNull { it.id == vId } ?: bike.defaultVariant
      bike to variant
    }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(strings.compareTitle, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(strings.compareSubtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      if (selectedBikes.isNotEmpty()) {
        TextButton(onClick = onClearCompare) {
          Text(strings.resetFilters, color = MaterialTheme.colorScheme.primary)
        }
      }
    }

    // 3 Slot Cards
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      for (slot in 0 until 3) {
        val pair = selectedVariants.getOrNull(slot)
        if (pair == null) {
          Card(
            modifier =
              Modifier
                .weight(1f)
                .height(176.dp)
                .testTag("compare_add_slot_$slot")
                .clickable { showPicker = true },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp, pressedElevation = 14.dp),) {
            Column(
              modifier = Modifier.fillMaxSize().padding(10.dp),
              verticalArrangement = Arrangement.Center,
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(Icons.Filled.Add, contentDescription = strings.selectBikeToCompare, tint = MaterialTheme.colorScheme.primary)
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = strings.selectBikeToCompare,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          val (bike, variant) = pair
          var variantMenuExpanded by remember(bike.model.id) { mutableStateOf(false) }
          val bikeName = if (language == AppLanguage.BN) bike.model.nameBn else bike.model.name
          Card(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
          
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp, pressedElevation = 14.dp),) {
            Column(modifier = Modifier.padding(8.dp)) {
              Box(modifier = Modifier.fillMaxWidth()) {
                BikeImageBox(
                  imageUrl = bike.primaryImage?.imageUrl,
                  contentDescription = bikeName,
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .height(78.dp)
                      .clickable { onOpenModel(bike.model.id) },
                )
                IconButton(
                  onClick = { onRemoveCompare(bike.model.id) },
                  modifier = Modifier.align(Alignment.TopEnd).size(28.dp),
                ) {
                  Icon(
                    Icons.Filled.Close,
                    contentDescription = "Remove",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = bikeName,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = formatBdt(variant?.priceBdt, language),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
              )
              if (bike.variants.size > 1) {
                Box {
                  Text(
                    text =
                      (if (language == AppLanguage.BN) variant?.variantNameBn
                      else variant?.variantName) ?: "",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                      Modifier
                        .padding(top = 4.dp)
                        .clickable { variantMenuExpanded = true },
                  )
                  DropdownMenu(
                    expanded = variantMenuExpanded,
                    onDismissRequest = { variantMenuExpanded = false },
                  ) {
                    bike.variants.forEach { v ->
                      DropdownMenuItem(
                        text = {
                          Text(if (language == AppLanguage.BN) v.variantNameBn else v.variantName)
                        },
                        onClick = {
                          selectedVariantIds[bike.model.id] = v.id
                          variantMenuExpanded = false
                        },
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    if (selectedVariants.size < 2) {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp, pressedElevation = 14.dp),) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.CompareArrows,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(40.dp),
          )
          Text(
            text =
              if (language == AppLanguage.BN)
                "তুলনা দেখতে কমপক্ষে ২টি মোটরসাইকেল নির্বাচন করুন"
              else "Select at least 2 motorcycles above to inspect specs side-by-side",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedButton(onClick = { showPicker = true }) { Text(strings.selectBikeToCompare) }
        }
      }
    } else {
      val rows =
        listOf(
          "Price (BDT)" to selectedVariants.map { formatBdt(it.second?.priceBdt, language) },
          "Status" to selectedVariants.map { localizedStatus(it.first.model.availabilityStatus, strings) },
          "Category" to selectedVariants.map { it.first.model.category },
          "Engine / Motor Type" to selectedVariants.map { it.second?.engineType ?: strings.unavailable },
          "Engine CC / Motor" to
            selectedVariants.map { (_, v) ->
              v?.displacementCc?.let {
                if (it == 0) "Electric" else "${formatSimpleNumber(it, language)} cc"
              } ?: strings.unavailable
            },
          "Max / Motor Power" to selectedVariants.map { it.second?.maxPower ?: strings.unavailable },
          "Max Torque" to selectedVariants.map { (_, v) ->
            if (v?.displacementCc == 0) strings.unavailable else v?.maxTorque ?: strings.unavailable
          },
          "Cooling" to selectedVariants.map { (_, v) ->
            if (v?.displacementCc == 0) strings.unavailable else v?.coolingSystem ?: strings.unavailable
          },
          "Battery / Fuel" to selectedVariants.map { it.second?.fuelSystem ?: strings.unavailable },
          "Transmission" to selectedVariants.map { it.second?.transmission ?: strings.unavailable },
          "ABS" to selectedVariants.map { it.second?.absType ?: strings.unavailable },
          "Front Brake" to selectedVariants.map { it.second?.brakingFront ?: strings.unavailable },
          "Rear Brake" to selectedVariants.map { it.second?.brakingRear ?: strings.unavailable },
          "Front Susp." to selectedVariants.map { it.second?.frontSuspension ?: strings.unavailable },
          "Rear Susp." to selectedVariants.map { it.second?.rearSuspension ?: strings.unavailable },
          "Front Tire" to selectedVariants.map { it.second?.frontTire ?: strings.unavailable },
          "Rear Tire" to selectedVariants.map { it.second?.rearTire ?: strings.unavailable },
          "Top Speed" to selectedVariants.map { it.second?.topSpeedKmph ?: strings.unavailable },
          "Kerb Weight" to
            selectedVariants.map { (_, v) ->
              v?.kerbWeightKg?.let { "${formatSimpleNumber(it, language)} kg" }
                ?: strings.unavailable
            },
          "Fuel Tank" to
            selectedVariants.map { (_, v) ->
              if (v?.displacementCc == 0) strings.unavailable
              else v?.fuelCapacityL?.let { "${formatSimpleNumber(it, language)} L" } ?: strings.unavailable
            },
          "Range / Mileage" to selectedVariants.map { it.second?.claimedMileageKmpl ?: strings.unavailable },
          "Verified" to selectedVariants.map { it.first.model.verifiedAt.take(10) },
        )

      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp, pressedElevation = 14.dp),) {
        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(14.dp)
        ) {
          rows.forEach { (label, values) ->
            Row(
              modifier = Modifier.padding(vertical = 10.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(105.dp),
              )
              values.forEach { value ->
                Text(
                  text = value,
                  style = MaterialTheme.typography.bodyMedium,
                  color = if (value == strings.unavailable) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.width(138.dp).padding(horizontal = 6.dp),
                )
              }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
          }
        }
      }
    }
  }

  if (showPicker) {
    val candidates =
      allBikes.filter { bike ->
        !compareIds.contains(bike.model.id) &&
          (pickerQuery.isBlank() ||
            bike.model.name.contains(pickerQuery, ignoreCase = true) ||
            bike.model.nameBn.contains(pickerQuery, ignoreCase = true))
      }

    ModalBottomSheet(
      onDismissRequest = { showPicker = false },
      containerColor = MaterialTheme.colorScheme.surfaceVariant,
      contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(strings.selectBikeToCompare, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        OutlinedTextField(
          value = pickerQuery,
          onValueChange = { pickerQuery = it },
          placeholder = { Text(strings.searchHint) },
          modifier = Modifier.fillMaxWidth(),
          singleLine = true,
        )
        LazyColumn(
          modifier = Modifier.height(360.dp),
          contentPadding = PaddingValues(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(candidates, key = { it.model.id }) { bike ->
            Surface(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clickable {
                    onAddCompare(bike.model.id)
                    showPicker = false
                  },
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (language == AppLanguage.BN) bike.model.nameBn else bike.model.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = "${bike.brand?.name ?: ""} • ${bike.model.category}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = formatBdt(bike.startingPriceBdt, language),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }
    }
  }
}
