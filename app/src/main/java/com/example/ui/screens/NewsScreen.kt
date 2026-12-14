package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Upcoming
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.local.MotorcycleWithDetails
import com.example.data.local.NewsEntity
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.formatBdt
import com.example.ui.theme.MaterialTheme.colorScheme.background
import com.example.ui.theme.MaterialTheme.colorScheme.outline
import com.example.ui.theme.MaterialTheme.colorScheme.surface
import com.example.ui.theme.MaterialTheme.colorScheme.surfaceVariant
import com.example.ui.theme.MaterialTheme.colorScheme.primary
import com.example.ui.theme.MaterialTheme.colorScheme.onSurface
import com.example.ui.theme.SilverPrimary
import com.example.ui.theme.MaterialTheme.colorScheme.onSurfaceVariant
import com.example.ui.theme.UpcomingAmber

@Composable
fun NewsScreen(
  newsList: List<NewsEntity>,
  upcomingBikes: List<MotorcycleWithDetails>,
  language: AppLanguage,
  strings: AppStrings,
  onOpenModel: (String) -> Unit,
  onOpenArticle: (String) -> Unit,
) {
  var selectedCategory by remember { mutableStateOf<String?>(null) }

  val categories =
    listOf(
      null to strings.all,
      "launch" to (if (language == AppLanguage.BN) "নতুন লঞ্চ" else "Launches"),
      "price_update" to (if (language == AppLanguage.BN) "মূল্য আপডেট" else "Price Updates"),
      "regulation" to (if (language == AppLanguage.BN) "বিআরটিএ / নীতি" else "Regulations"),
      "review" to (if (language == AppLanguage.BN) "রিভিউ" else "Reviews"),
    )

  val visibleNews =
    if (selectedCategory == null) newsList else newsList.filter { it.category == selectedCategory }

  LazyColumn(
    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(strings.newsTitle, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
    }

    // Upcoming Launches Tracker
    if (upcomingBikes.isNotEmpty()) {
      item {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Filled.Upcoming, contentDescription = null, tint = UpcomingAmber, modifier = Modifier.size(18.dp))
          Text(strings.upcomingLaunches, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(upcomingBikes, key = { it.model.id }) { bike ->
            Card(
              modifier =
                Modifier
                  .fillParentMaxWidth(0.75f)
                  .clickable { onOpenModel(bike.model.id) },
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, UpcomingAmber.copy(alpha = 0.4f)),
            
              elevation = CardDefaults.cardElevation(defaultElevation = 5.dp, pressedElevation = 9.dp),) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusBadge(status = bike.model.availabilityStatus, strings = strings)
                Text(
                  text = if (language == AppLanguage.BN) bike.model.nameBn else bike.model.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "${bike.model.cc ?: "—"} cc • ${bike.model.launchWindowBd ?: "TBA"}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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

    // Category Chips
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(categories) { (key, label) ->
          FilterChip(
            selected = selectedCategory == key,
            onClick = { selectedCategory = key },
            label = { Text(label) },
            colors =
              FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surface,
                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                selectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                selectedLabelColor = MaterialTheme.colorScheme.primary,
              ),
          )
        }
      }
    }

    items(visibleNews, key = { it.id }) { article ->
      Card(
        modifier =
          Modifier
            .fillMaxWidth()
            .testTag("news_card_${article.id}")
            .clickable { onOpenArticle(article.id) },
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
            Surface(
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
              Text(
                text = article.sourceName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
            Text(
              text = article.publishedAt.take(10),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Text(
            text = if (language == AppLanguage.BN) article.titleBn else article.titleEn,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (language == AppLanguage.BN) article.summaryBn else article.summaryEn,
            style = MaterialTheme.typography.bodyMedium,
            color = SilverPrimary,
          )

        }
      }
    }
  }
}


@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun NewsArticleScreen(
  article: NewsEntity?,
  language: AppLanguage,
  onBack: () -> Unit,
) {
  val isBangla = language == AppLanguage.BN
  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = {
          Text(
            if (isBangla) "সংবাদ" else "News",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (isBangla) "ফিরে যান" else "Back", tint = MaterialTheme.colorScheme.onSurface)
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
      )
    },
  ) { padding ->
    if (article == null) {
      Box(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentAlignment = Alignment.Center,
      ) {
        Text(if (isBangla) "সংবাদটি পাওয়া যায়নি" else "Article not found", color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    } else {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(padding)
          .verticalScroll(rememberScrollState())
          .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        if (!article.imageUrl.isNullOrBlank()) {
          AsyncImage(
            model = article.imageUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(210.dp),
            contentScale = ContentScale.Crop,
          )
        }
        Text(
          text = article.sourceName,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = article.publishedAt.take(10),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = if (isBangla) article.titleBn else article.titleEn,
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        val licensedBody = if (isBangla) {
          article.articleBodyBn?.takeIf { it.isNotBlank() }
            ?: article.articleBodyEn?.takeIf { it.isNotBlank() }
        } else {
          article.articleBodyEn?.takeIf { it.isNotBlank() }
            ?: article.articleBodyBn?.takeIf { it.isNotBlank() }
        }
        val hasFullArticle = !licensedBody.isNullOrBlank()
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = when {
                hasFullArticle && isBangla -> "সম্পূর্ণ সংবাদ"
                hasFullArticle -> "Full article"
                isBangla -> "সংবাদ সারাংশ"
                else -> "News summary"
              },
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = licensedBody ?: if (isBangla) article.summaryBn else article.summaryEn,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
        if (!hasFullArticle) {
          Text(
            text = if (isBangla)
              "প্রকাশকের অনুমোদিত সম্পূর্ণ লেখা পাওয়া যায়নি। তাই এখানে শুধু সংবাদ-সারাংশ দেখানো হচ্ছে।"
            else
              "A publisher-authorized full article is not available, so only the news summary is shown here.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}
