package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.local.BrandEntity
import com.example.data.local.MotorcycleWithDetails
import com.example.ui.components.MotorcycleCard
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.formatSimpleNumber
import com.example.ui.theme.MaterialTheme.colorScheme.background
import com.example.ui.theme.MaterialTheme.colorScheme.outline
import com.example.ui.theme.MaterialTheme.colorScheme.surfaceVariant
import com.example.ui.theme.MaterialTheme.colorScheme.surfaceVariant
import com.example.ui.theme.MaterialTheme.colorScheme.primary
import com.example.ui.theme.MaterialTheme.colorScheme.onSurface
import com.example.ui.theme.MaterialTheme.colorScheme.onSurfaceVariant
import com.example.ui.theme.MaterialTheme.colorScheme.onSurfaceVariant
import com.example.ui.viewmodel.CcBand
import com.example.ui.viewmodel.ExploreFilterState
import com.example.ui.viewmodel.PriceBand
import com.example.ui.viewmodel.SortOption

private val CATEGORIES =
  listOf("Commuter", "Sports", "Naked", "Scooter", "Cruiser", "Adventure", "Cafe Racer", "EV")
private val STATUSES = listOf("current", "upcoming", "discontinued", "grey_market")
private val FEATURE_TAGS =
  listOf("Dual-Channel ABS", "Single-Channel ABS", "FI", "Liquid-Cooled", "USD Forks", "Slipper Clutch", "Bluetooth", "TFT")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
  filteredBikes: List<MotorcycleWithDetails>,
  brands: List<BrandEntity>,
  filterState: ExploreFilterState,
  favoriteIds: Set<String>,
  compareIds: List<String>,
  language: AppLanguage,
  strings: AppStrings,
  onQueryChange: (String) -> Unit,
  onUpdateFilter: ((ExploreFilterState) -> ExploreFilterState) -> Unit,
  onResetFilters: () -> Unit,
  onLoadMore: () -> Unit,
  onOpenModel: (String) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onToggleCompare: (String) -> Unit,
) {
  var showFilterSheet by remember { mutableStateOf(false) }
  val pagedItems = filteredBikes.take(filterState.pageLimit)

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.navExplore,
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text =
            if (language == AppLanguage.BN)
              "${formatSimpleNumber(filteredBikes.size, language)}টি বাইক"
            else "${filteredBikes.size} motorcycles",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      OutlinedTextField(
        value = filterState.query,
        onValueChange = onQueryChange,
        modifier =
          Modifier
            .fillMaxWidth()
            .testTag("explore_search_input"),
        placeholder = { Text(strings.searchHint, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        leadingIcon = {
          Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = strings.searchHint,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        },
        trailingIcon = {
          if (filterState.query.isNotEmpty()) {
            IconButton(onClick = { onQueryChange("") }) {
              Icon(
                imageVector = Icons.Filled.Clear,
                contentDescription = strings.resetFilters,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
          ),
      )

      // Quick Filter Strip
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = showFilterSheet || hasActiveFilters(filterState),
            onClick = { showFilterSheet = true },
            label = { Text(strings.filters) },
            leadingIcon = {
              Icon(
                imageVector = Icons.Filled.FilterList,
                contentDescription = strings.filters,
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.testTag("explore_filter_button"),
            colors =
              FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                labelColor = MaterialTheme.colorScheme.onSurface,
                selectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                selectedLabelColor = MaterialTheme.colorScheme.primary,
              ),
          )
        }

        items(STATUSES) { status ->
          val selected = filterState.availabilityStatus == status
          val label =
            when (status) {
              "current" -> strings.statusCurrent
              "upcoming" -> strings.statusUpcoming
              "discontinued" -> strings.statusDiscontinued
              else -> strings.statusGreyMarket
            }
          FilterChip(
            selected = selected,
            onClick = {
              onUpdateFilter {
                it.copy(availabilityStatus = if (selected) null else status, pageLimit = 12)
              }
            },
            label = { Text(label) },
            colors =
              FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                selectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                selectedLabelColor = MaterialTheme.colorScheme.primary,
              ),
          )
        }

        items(CATEGORIES) { cat ->
          val selected = filterState.category == cat
          FilterChip(
            selected = selected,
            onClick = {
              onUpdateFilter {
                it.copy(category = if (selected) null else cat, pageLimit = 12)
              }
            },
            label = { Text(cat) },
            colors =
              FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                selectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                selectedLabelColor = MaterialTheme.colorScheme.primary,
              ),
          )
        }
      }
    }

    if (pagedItems.isEmpty()) {
      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.SearchOff,
            contentDescription = strings.noResultsTitle,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp),
          )
          Text(
            text = strings.noResultsTitle,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = strings.noResultsHint,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedButton(onClick = onResetFilters) { Text(strings.resetFilters) }
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(pagedItems, key = { it.model.id }) { bike ->
          MotorcycleCard(
            bike = bike,
            language = language,
            strings = strings,
            isFavorite = favoriteIds.contains(bike.model.id),
            isInCompare = compareIds.contains(bike.model.id),
            onClick = { onOpenModel(bike.model.id) },
            onToggleFavorite = { onToggleFavorite(bike.model.id) },
            onToggleCompare = { onToggleCompare(bike.model.id) },
          )
        }

        if (pagedItems.size < filteredBikes.size) {
          item {
            OutlinedButton(
              onClick = onLoadMore,
              modifier =
                Modifier
                  .fillMaxWidth()
                  .padding(vertical = 8.dp)
                  .testTag("explore_load_more"),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Text(
                text =
                  if (language == AppLanguage.BN)
                    "আরও দেখুন (${filteredBikes.size - pagedItems.size})"
                  else "Load More (${filteredBikes.size - pagedItems.size} remaining)",
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    }
  }

  if (showFilterSheet) {
    ModalBottomSheet(
      onDismissRequest = { showFilterSheet = false },
      containerColor = MaterialTheme.colorScheme.surfaceVariant,
      contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.filters, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
          TextButton(onClick = onResetFilters) { Text(strings.resetFilters, color = MaterialTheme.colorScheme.primary) }
        }

        // Brand filter
        FilterSectionLabel(strings.brand)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          brands.forEach { brand ->
            val selected = filterState.brandId == brand.id
            FilterChip(
              selected = selected,
              onClick = {
                onUpdateFilter {
                  it.copy(brandId = if (selected) null else brand.id, pageLimit = 12)
                }
              },
              label = { Text(if (language == AppLanguage.BN) brand.nameBn else brand.name) },
            )
          }
        }

        // CC Band
        FilterSectionLabel(strings.ccRange)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CcBand.entries.forEach { band ->
            FilterChip(
              selected = filterState.ccBand == band,
              onClick = { onUpdateFilter { it.copy(ccBand = band, pageLimit = 12) } },
              label = { Text(if (language == AppLanguage.BN) band.labelBn else band.labelEn) },
            )
          }
        }

        // Price Band
        FilterSectionLabel(strings.priceRangeBdt)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PriceBand.entries.forEach { band ->
            FilterChip(
              selected = filterState.priceBand == band,
              onClick = { onUpdateFilter { it.copy(priceBand = band, pageLimit = 12) } },
              label = { Text(if (language == AppLanguage.BN) band.labelBn else band.labelEn) },
            )
          }
        }

        // Features
        FilterSectionLabel(strings.features)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FEATURE_TAGS.forEach { feat ->
            val selected = filterState.requiredFeatures.contains(feat)
            FilterChip(
              selected = selected,
              onClick = {
                onUpdateFilter {
                  val next =
                    if (selected) it.requiredFeatures - feat else it.requiredFeatures + feat
                  it.copy(requiredFeatures = next, pageLimit = 12)
                }
              },
              label = { Text(feat) },
            )
          }
        }

        // Sort Option
        FilterSectionLabel(if (language == AppLanguage.BN) "সাজানো" else "Sort By")
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SortOption.entries.forEach { sort ->
            FilterChip(
              selected = filterState.sortOption == sort,
              onClick = { onUpdateFilter { it.copy(sortOption = sort) } },
              label = { Text(if (language == AppLanguage.BN) sort.labelBn else sort.labelEn) },
            )
          }
        }

        Button(
          onClick = { showFilterSheet = false },
          modifier = Modifier.fillMaxWidth().height(48.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface, contentColor = MaterialTheme.colorScheme.background),
        ) {
          Text(if (language == AppLanguage.BN) "প্রয়োগ করুন" else "Apply Filters")
        }

        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }
}

@Composable
private fun FilterSectionLabel(text: String) {
  Text(text = text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun hasActiveFilters(f: ExploreFilterState): Boolean =
  f.brandId != null ||
    f.category != null ||
    f.availabilityStatus != null ||
    f.ccBand != CcBand.ALL ||
    f.priceBand != PriceBand.ALL ||
    f.requiredFeatures.isNotEmpty()
