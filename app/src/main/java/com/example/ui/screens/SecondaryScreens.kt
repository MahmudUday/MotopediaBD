package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.local.AppNotificationEntity
import com.example.data.local.EncyclopediaEntity
import com.example.data.local.GuideEntity
import com.example.data.local.MotorcycleWithDetails
import com.example.data.local.ShowroomEntity
import com.example.data.remote.SupabaseClientFactory
import com.example.data.repository.BudgetRecommendation
import com.example.data.repository.UsageStyle
import com.example.ui.components.MotorcycleCard
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.formatBdt
import com.example.ui.theme.MaterialTheme.colorScheme.background
import com.example.ui.theme.MaterialTheme.colorScheme.outline
import com.example.ui.theme.MaterialTheme.colorScheme.surface
import com.example.ui.theme.MaterialTheme.colorScheme.surfaceVariant
import com.example.ui.theme.MaterialTheme.colorScheme.primary
import com.example.ui.theme.MaterialTheme.colorScheme.onSurface
import com.example.ui.theme.SilverMuted
import com.example.ui.theme.SilverPrimary
import com.example.ui.theme.MaterialTheme.colorScheme.onSurfaceVariant
import com.example.ui.theme.UpcomingAmber
import com.example.ui.theme.VerifiedEmerald
import com.squareup.moshi.Types

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SecondaryScaffold(
  title: String,
  onBack: () -> Unit,
  content: @Composable (PaddingValues) -> Unit,
) {
  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("secondary_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
      )
    },
    content = content,
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetFinderScreen(
  language: AppLanguage,
  strings: AppStrings,
  computeRecommendations: (Int, UsageStyle) -> List<BudgetRecommendation>,
  onOpenModel: (String) -> Unit,
  onBack: () -> Unit,
) {
  var budgetSlider by remember { mutableFloatStateOf(275_000f) }
  var budgetInput by remember { mutableStateOf("275000") }
  var selectedUsage by remember { mutableStateOf(UsageStyle.CITY_COMMUTE) }
  val budgetInt = (budgetSlider.toInt() / 5000) * 5000
  val recommendations =
    remember(budgetInt, selectedUsage) { computeRecommendations(budgetInt, selectedUsage) }

  val usageLabels =
    listOf(
      UsageStyle.CITY_COMMUTE to (if (language == AppLanguage.BN) "শহরের যাতায়াত" else "City Commute"),
      UsageStyle.HIGHWAY_TOURING to (if (language == AppLanguage.BN) "হাইওয়ে ট্যুরিং" else "Highway Touring"),
      UsageStyle.SPORT_PERFORMANCE to (if (language == AppLanguage.BN) "স্পোর্ট / পারফরম্যান্স" else "Sport Performance"),
      UsageStyle.FUEL_ECONOMY to (if (language == AppLanguage.BN) "সর্বোচ্চ মাইলেজ" else "Fuel Economy"),
      UsageStyle.CRUISER_COMFORT to (if (language == AppLanguage.BN) "ক্রুজার ও আরাম" else "Cruiser Comfort"),
    )

  SecondaryScaffold(title = strings.budgetFinder, onBack = onBack) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        
          elevation = CardDefaults.cardElevation(defaultElevation = 5.dp, pressedElevation = 9.dp),) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = formatBdt(budgetInt, language),
              style = MaterialTheme.typography.displaySmall,
              color = MaterialTheme.colorScheme.primary,
            )
            OutlinedTextField(
              value = budgetInput,
              onValueChange = { raw ->
                val digits = raw.filter(Char::isDigit).take(8)
                budgetInput = digits
                digits.toIntOrNull()?.let { budgetSlider = it.coerceIn(50_000, 2_500_000).toFloat() }
              },
              modifier = Modifier.fillMaxWidth().testTag("budget_amount_input"),
              label = { Text(if (language == AppLanguage.BN) "বাজেট (টাকা)" else "Budget (BDT)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            Slider(
              value = budgetSlider,
              onValueChange = {
                budgetSlider = it
                budgetInput = ((it.toInt() / 5000) * 5000).toString()
              },
              valueRange = 50_000f..2_500_000f,
              modifier = Modifier.testTag("budget_slider"),
              colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.onSurface, activeTrackColor = MaterialTheme.colorScheme.primary),
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              usageLabels.forEach { (style, label) ->
                FilterChip(
                  selected = selectedUsage == style,
                  onClick = { selectedUsage = style },
                  label = { Text(label) },
                )
              }
            }
          }
        }
      }

      if (recommendations.isEmpty()) {
        item {
          Text(
            text = if (language == AppLanguage.BN)
              "এই বাজেটে নির্ভরযোগ্য মূল্যসহ কোনো বাইক পাওয়া যায়নি। বাজেট বাড়িয়ে দেখো বা মূল্য আপডেট করো।"
            else "No bikes with a published price fit this budget. Try a higher budget or check the latest price source.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
          )
        }
      }
      item {
        Text(
          text = if (language == AppLanguage.BN)
            "দামগুলো তালিকাভুক্ত ভ্যারিয়েন্টের প্রকাশিত মূল্য; রেজিস্ট্রেশন, বীমা ও অন-রোড চার্জ আলাদা হতে পারে।"
          else "Recommendations use listed variant prices. Registration, insurance and on-road charges may be extra.",
          style = MaterialTheme.typography.labelSmall,
          color = SilverMuted,
        )
      }
      items(recommendations, key = { it.matchedVariant.id }) { rec ->
        val name = if (language == AppLanguage.BN) rec.bike.model.nameBn else rec.bike.model.name
        val vName =
          if (language == AppLanguage.BN) rec.matchedVariant.variantNameBn
          else rec.matchedVariant.variantName
        Card(
          modifier = Modifier.fillMaxWidth().clickable { onOpenModel(rec.bike.model.id) },
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        
          elevation = CardDefaults.cardElevation(defaultElevation = 5.dp, pressedElevation = 9.dp),) {
          Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
              Text(vName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              if (rec.isStretchOption) {
                Text(
                  text = if (language == AppLanguage.BN) "সামান্য বাড়তি বাজেট (+৮%)" else "Stretch pick (+8% budget)",
                  style = MaterialTheme.typography.labelMedium,
                  color = UpcomingAmber,
                )
              }
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = formatBdt(rec.matchedVariant.priceBdt, language),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "${rec.matchScore}% match",
                style = MaterialTheme.typography.labelSmall,
                color = VerifiedEmerald,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun ShowroomsScreen(
  showrooms: List<ShowroomEntity>,
  language: AppLanguage,
  strings: AppStrings,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  var query by remember { mutableStateOf("") }
  var selectedDivision by remember { mutableStateOf<String?>(null) }
  var selectedDistrict by remember { mutableStateOf<String?>(null) }
  var selectedBrand by remember { mutableStateOf<String?>(null) }
  val brands = remember(showrooms) { (showrooms.map { it.brandName } + listOf("Bajaj", "CFMoto", "Hero", "Honda", "Kawasaki", "Lifan", "Royal Enfield", "Runner", "Suzuki", "TVS", "Walton", "Yamaha")).distinct().sorted() }
  val divisions = remember(showrooms) { showrooms.map { it.division }.distinct().sorted() }
  val districts = remember {
    listOf(
      "Bagerhat", "Bandarban", "Barguna", "Barishal", "Bhola", "Bogura", "Brahmanbaria",
      "Chandpur", "Chattogram", "Chuadanga", "Cox's Bazar", "Cumilla", "Dhaka", "Dinajpur",
      "Faridpur", "Feni", "Gaibandha", "Gazipur", "Gopalganj", "Habiganj", "Jamalpur",
      "Jashore", "Jhalokati", "Jhenaidah", "Joypurhat", "Khagrachhari", "Khulna",
      "Kishoreganj", "Kurigram", "Kushtia", "Lakshmipur", "Lalmonirhat", "Madaripur",
      "Magura", "Manikganj", "Meherpur", "Moulvibazar", "Munshiganj", "Mymensingh",
      "Naogaon", "Narail", "Narayanganj", "Narsingdi", "Natore", "Netrokona", "Nilphamari",
      "Noakhali", "Pabna", "Panchagarh", "Patuakhali", "Pirojpur", "Rajbari", "Rajshahi",
      "Rangamati", "Rangpur", "Satkhira", "Shariatpur", "Sherpur", "Sirajganj", "Sunamganj",
      "Sylhet", "Tangail", "Thakurgaon"
    )
  }

  val filtered =
    showrooms.filter { s ->
      (selectedDivision == null || s.division == selectedDivision) &&
        (selectedDistrict == null || s.district.equals(selectedDistrict, ignoreCase = true)) &&
        (selectedBrand == null || s.brandName.equals(selectedBrand, ignoreCase = true)) &&
        (query.isBlank() ||
          s.name.contains(query, ignoreCase = true) ||
          s.brandName.contains(query, ignoreCase = true) ||
          s.district.contains(query, ignoreCase = true) ||
          s.address.contains(query, ignoreCase = true))
    }

  SecondaryScaffold(title = strings.showroomDirectory, onBack = onBack) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text("Search city, brand, showroom...") },
          modifier = Modifier.fillMaxWidth().testTag("showrooms_search_input"),
          singleLine = true,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = if (language == AppLanguage.BN) "ব্র্যান্ড অনুযায়ী" else "Filter by brand",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = selectedBrand == null,
              onClick = { selectedBrand = null },
              label = { Text(if (language == AppLanguage.BN) "সব ব্র্যান্ড" else "All brands") },
            )
          }
          items(brands) { brand ->
            FilterChip(
              selected = selectedBrand == brand,
              onClick = { selectedBrand = if (selectedBrand == brand) null else brand },
              label = { Text(brand) },
            )
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = selectedDivision == null,
              onClick = { selectedDivision = null },
              label = { Text(strings.all) },
            )
          }
          items(divisions) { div ->
            FilterChip(
              selected = selectedDivision == div,
              onClick = { selectedDivision = if (selectedDivision == div) null else div },
              label = { Text(div) },
            )
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = if (language == AppLanguage.BN) "জেলা নির্বাচন" else "Choose district",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = selectedDistrict == null,
              onClick = { selectedDistrict = null },
              label = { Text(if (language == AppLanguage.BN) "সব জেলা" else "All districts") },
            )
          }
          items(districts) { district ->
            FilterChip(
              selected = selectedDistrict == district,
              onClick = { selectedDistrict = if (selectedDistrict == district) null else district },
              label = { Text(district) },
            )
          }
        }
      }

      if (filtered.isEmpty()) {
        item {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp, pressedElevation = 9.dp),) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                text = if (language == AppLanguage.BN) "এই জেলায় তালিকাভুক্ত শোরুম পাওয়া যায়নি" else "No showroom is currently listed for this district",
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = if (language == AppLanguage.BN) "তালিকা হালনাগাদ হতে পারে। ব্র্যান্ডের অফিসিয়াল লোকেটরে যাচাই করো।" else "Dealer lists can change. Verify directly with the brand's official locator.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
              )
              val officialLocators = listOf(
                "Bajaj" to "https://www.bajajauto.com/en-bd/store-locator",
                "Honda" to "https://www.bdhonda.com/dealer-locator",
                "Hero" to "https://dealers-bd.heromotocorp.com/",
                "Suzuki" to "https://suzuki.com.bd/dealer",
                "TVS" to "https://bangladesh.tvsmotor.com/bn/dealers-location",
                "Yamaha" to "https://acimotors-bd.com/find-us",
                "Royal Enfield" to "https://www.royalenfield.com/bd/en/locate-us/",
                "Runner" to "https://motorcycles.runnerautomobiles.com/site/contact-us",
                "CFMoto" to "https://cfmotobd.com/contact-us",
                "Kawasaki" to "https://motoroadbd.com/showrooms?brand=kawasaki",
                "Lifan" to "https://motoroadbd.com/showrooms?brand=lifan",
                "Walton" to "https://motoroadbd.com/showrooms?brand=walton",
              )
              officialLocators.forEach { (brand, url) ->
                Text(
                  text = "$brand • Dealer locator / directory",
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.clickable {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                  }.padding(vertical = 3.dp),
                  style = MaterialTheme.typography.labelMedium,
                )
              }
            }
          }
        }
      }
      item {
        Text(
          text = if (language == AppLanguage.BN) "মোট ${filtered.size}টি তালিকাভুক্ত শোরুম • যাওয়ার আগে ফোন/অফিসিয়াল সোর্সে যাচাই করুন" else "${filtered.size} listed outlets • Confirm availability before visiting",
          style = MaterialTheme.typography.labelSmall,
          color = SilverMuted,
        )
      }
      items(filtered, key = { it.id }) { sr ->
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        
          elevation = CardDefaults.cardElevation(defaultElevation = 5.dp, pressedElevation = 9.dp),) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceVariant) {
                Text(
                  text = "${sr.brandName} • ${sr.division}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
              if (sr.isAuthorized) {
                Icon(Icons.Filled.Verified, contentDescription = "Authorized", tint = VerifiedEmerald, modifier = Modifier.size(16.dp))
              }
            }
            Text(sr.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(sr.address, style = MaterialTheme.typography.bodyMedium, color = SilverPrimary)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              if (!sr.phone.isNullOrBlank()) {
                OutlinedButton(
                  onClick = {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${sr.phone}"))
                    runCatching { context.startActivity(intent) }
                  }
                ) {
                  Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(if (language == AppLanguage.BN) "কল করুন" else "Call")
                }
              }
              OutlinedButton(
                onClick = {
                  val query = if (sr.latitude != null && sr.longitude != null)
                    sr.latitude.toString() + "," + sr.longitude.toString() + "(" + sr.name + ")"
                  else sr.name + ", " + sr.address
                  val uri = Uri.parse("geo:0,0?q=" + Uri.encode(query))
                  runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                }
              ) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (language == AppLanguage.BN) "ম্যাপ" else "Map")
              }
              if (!sr.sourceUrl.isNullOrBlank()) {
                Text(
                  text = if (sr.isAuthorized) { if (language == AppLanguage.BN) "অফিসিয়াল তালিকা" else "Official source" } else { if (language == AppLanguage.BN) "তথ্যসূত্র যাচাই করুন" else "Source • verify" },
                  color = MaterialTheme.colorScheme.primary,
                  style = MaterialTheme.typography.labelSmall,
                  modifier = Modifier.clickable {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(sr.sourceUrl))) }
                  }.padding(top = 2.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun GuidesScreen(
  guides: List<GuideEntity>,
  language: AppLanguage,
  strings: AppStrings,
  onBack: () -> Unit,
) {
  val listAdapter = remember {
    val type = Types.newParameterizedType(List::class.java, String::class.java)
    SupabaseClientFactory.moshi.adapter<List<String>>(type)
  }

  SecondaryScaffold(title = strings.maintenanceGuides, onBack = onBack) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      items(guides, key = { it.id }) { guide ->
        var expanded by remember { mutableStateOf(false) }
        val title = if (language == AppLanguage.BN) guide.titleBn else guide.titleEn
        val summary = if (language == AppLanguage.BN) guide.summaryBn else guide.summaryEn
        val stepsJson = if (language == AppLanguage.BN) guide.stepsBnJson else guide.stepsEnJson
        val steps = remember(stepsJson) { listAdapter.fromJson(stepsJson).orEmpty() }

        Card(
          modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        
          elevation = CardDefaults.cardElevation(defaultElevation = 5.dp, pressedElevation = 9.dp),) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${guide.category} • ${guide.difficulty}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
              Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AnimatedVisibility(visible = expanded) {
              Column(
                modifier = Modifier.padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                steps.forEachIndexed { idx, step ->
                  Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(
                      text = "${idx + 1}. $step",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.fillMaxWidth().padding(10.dp),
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
}

@Composable
fun EncyclopediaScreen(
  entries: List<EncyclopediaEntity>,
  language: AppLanguage,
  strings: AppStrings,
  onBack: () -> Unit,
) {
  var query by remember { mutableStateOf("") }
  val filtered =
    entries.filter {
      query.isBlank() ||
        it.termEn.contains(query, ignoreCase = true) ||
        it.termBn.contains(query, ignoreCase = true) ||
        it.category.contains(query, ignoreCase = true)
    }

  SecondaryScaffold(title = strings.techEncyclopedia, onBack = onBack) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text("Search ABS, DOHC, Slipper Clutch...") },
          modifier = Modifier.fillMaxWidth(),
          singleLine = true,
        )
      }
      items(filtered, key = { it.id }) { item ->
        var expanded by remember { mutableStateOf(false) }
        Card(
          modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        
          elevation = CardDefaults.cardElevation(defaultElevation = 5.dp, pressedElevation = 9.dp),) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(item.category, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
              Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(
              text = if (language == AppLanguage.BN) item.termBn else item.termEn,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = if (language == AppLanguage.BN) item.shortDefBn else item.shortDefEn,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AnimatedVisibility(visible = expanded) {
              Text(
                text = if (language == AppLanguage.BN) item.detailBn else item.detailEn,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 6.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun FavoritesScreen(
  favoriteBikes: List<MotorcycleWithDetails>,
  compareIds: List<String>,
  language: AppLanguage,
  strings: AppStrings,
  onOpenModel: (String) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onToggleCompare: (String) -> Unit,
  onBack: () -> Unit,
) {
  SecondaryScaffold(title = strings.favorites, onBack = onBack) { padding ->
    if (favoriteBikes.isEmpty()) {
      Box(
        modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(Icons.Filled.FavoriteBorder, contentDescription = null, tint = SilverMuted, modifier = Modifier.size(48.dp))
          Text(strings.noFavoritesTitle, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
          Text(strings.noFavoritesHint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(favoriteBikes, key = { it.model.id }) { bike ->
          MotorcycleCard(
            bike = bike,
            language = language,
            strings = strings,
            isFavorite = true,
            isInCompare = compareIds.contains(bike.model.id),
            onClick = { onOpenModel(bike.model.id) },
            onToggleFavorite = { onToggleFavorite(bike.model.id) },
            onToggleCompare = { onToggleCompare(bike.model.id) },
          )
        }
      }
    }
  }
}

@Composable
fun NotificationsScreen(
  notifications: List<AppNotificationEntity>,
  language: AppLanguage,
  strings: AppStrings,
  onMarkAllRead: () -> Unit,
  onOpenTargetModel: (String) -> Unit,
  onBack: () -> Unit,
) {
  LaunchedEffect(Unit) { onMarkAllRead() }

  SecondaryScaffold(title = strings.notifications, onBack = onBack) { padding ->
    if (notifications.isEmpty()) {
      Box(
        modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Filled.NotificationsNone, contentDescription = null, tint = SilverMuted, modifier = Modifier.size(44.dp))
          Text(
            text = if (language == AppLanguage.BN) "কোনো নোটিফিকেশন নেই" else "No Alerts Yet",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(notifications, key = { it.id }) { alert ->
          Card(
            modifier =
              Modifier
                .fillMaxWidth()
                .clickable(enabled = alert.type != "news" && !alert.targetId.isNullOrBlank()) {
                  alert.targetId?.let(onOpenTargetModel)
                },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp, pressedElevation = 9.dp),) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = alert.type.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = if (language == AppLanguage.BN) alert.titleBn else alert.titleEn,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = if (language == AppLanguage.BN) alert.bodyBn else alert.bodyEn,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}
