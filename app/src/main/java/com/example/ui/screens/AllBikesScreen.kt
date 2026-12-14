package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.local.MotorcycleWithDetails
import com.example.ui.components.MotorcycleCard
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.formatSimpleNumber
import com.example.ui.theme.MaterialTheme.colorScheme.background
import com.example.ui.theme.MaterialTheme.colorScheme.outline
import com.example.ui.theme.MaterialTheme.colorScheme.surface
import com.example.ui.theme.MaterialTheme.colorScheme.primary
import com.example.ui.theme.MaterialTheme.colorScheme.onSurface
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.MaterialTheme.colorScheme.onSurfaceVariant

private val ALL_BIKE_CATEGORIES = listOf(
  "All", "Commuter", "Sports", "Naked", "Scooter", "Cruiser", "Adventure", "Cafe Racer", "EV"
)

@Composable
fun AllBikesScreen(
  bikes: List<MotorcycleWithDetails>,
  favoriteIds: Set<String>,
  compareIds: List<String>,
  language: AppLanguage,
  strings: AppStrings,
  onOpenModel: (String) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onToggleCompare: (String) -> Unit,
) {
  var selectedCategory by remember { mutableStateOf("All") }
  var query by remember { mutableStateOf("") }
  val q = query.trim().lowercase()
  val visibleBikes = bikes
    .filter { bike ->
      (selectedCategory == "All" || bike.model.category.equals(selectedCategory, true)) &&
        (q.isEmpty() ||
          bike.model.name.contains(q, true) ||
          bike.model.nameBn.contains(q, true) ||
          bike.brand?.name.orEmpty().contains(q, true) ||
          bike.model.category.contains(q, true))
    }
    .sortedWith(compareBy<MotorcycleWithDetails> { it.model.category }.thenBy { it.brand?.name.orEmpty() }.thenBy { it.model.name })

  val variantCount = bikes.sumOf { it.variants.size }
  val title = if (language == AppLanguage.BN) "সব বাইক" else "All Bikes"

  Column(
    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(top = 12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(
          if (language == AppLanguage.BN) "মোট " + formatSimpleNumber(bikes.size, language) + "টি বাইক"
          else "${bikes.size} motorcycles",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          if (language == AppLanguage.BN) formatSimpleNumber(variantCount, language) + "টি ভ্যারিয়েন্ট"
          else "${variantCount} variants",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(if (language == AppLanguage.BN) "বাইক বা ব্র্যান্ড খুঁজুন" else "Search bike or brand", color = SilverMuted) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surface,
          unfocusedContainerColor = MaterialTheme.colorScheme.surface,
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor = MaterialTheme.colorScheme.outline,
          focusedTextColor = MaterialTheme.colorScheme.onSurface,
          unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        ),
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        items(ALL_BIKE_CATEGORIES) { category ->
          val selected = selectedCategory == category
          val label = when {
            category == "All" && language == AppLanguage.BN -> "সব"
            category == "Commuter" && language == AppLanguage.BN -> "কমিউটার"
            category == "Sports" && language == AppLanguage.BN -> "স্পোর্টস"
            category == "Naked" && language == AppLanguage.BN -> "নেকেড"
            category == "Scooter" && language == AppLanguage.BN -> "স্কুটার"
            category == "Cruiser" && language == AppLanguage.BN -> "ক্রুজার"
            category == "Adventure" && language == AppLanguage.BN -> "অ্যাডভেঞ্চার"
            category == "Cafe Racer" && language == AppLanguage.BN -> "ক্যাফে রেসার"
            category == "EV" && language == AppLanguage.BN -> "ইভি"
            else -> category
          }
          FilterChip(
            selected = selected,
            onClick = { selectedCategory = category },
            label = { Text(label) },
          )
        }
      }
      Text(
        if (language == AppLanguage.BN) "দেখানো হচ্ছে " + formatSimpleNumber(visibleBikes.size, language) + "টি বাইক"
        else "Showing ${visibleBikes.size} bikes",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      items(visibleBikes, key = { it.model.id }) { bike ->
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
      if (visibleBikes.isEmpty()) {
        item {
          Text(
            if (language == AppLanguage.BN) "এই ক্যাটাগরিতে কোনো বাইক পাওয়া যায়নি।" else "No bikes found in this category.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 24.dp),
          )
        }
      }
    }
  }
}
