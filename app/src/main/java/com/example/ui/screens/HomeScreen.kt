package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.local.MotorcycleWithDetails
import com.example.ui.components.BikeImageBox
import com.example.ui.components.MotorcycleCard
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.formatBdt
import com.example.ui.i18n.formatSimpleNumber

@Composable
fun HomeScreen(
  bikes: List<MotorcycleWithDetails>,
  favoriteIds: Set<String>,
  compareIds: List<String>,
  unreadNotifications: Int,
  language: AppLanguage,
  strings: AppStrings,
  onToggleLanguage: () -> Unit,
  onOpenNotifications: () -> Unit,
  onOpenSearch: () -> Unit,
  onOpenModel: (String) -> Unit,
  onAppTitleTap: () -> Unit,
  onToggleFavorite: (String) -> Unit,
  onToggleCompare: (String) -> Unit,
  onOpenBudgetFinder: () -> Unit,
  onOpenShowrooms: () -> Unit,
  onOpenGuides: () -> Unit,
  onOpenEncyclopedia: () -> Unit,
) {
  var titlePressed by remember { mutableStateOf(false) }
  val titleScale by animateFloatAsState(if (titlePressed) 0.965f else 1f, label = "titleTapScale")
  // A visibly animated hero layer: lightweight Compose transforms, no video or heavy 3D renderer.
  val heroMotion = rememberInfiniteTransition(label = "motopedia_hero_motion")
  val heroFloat by heroMotion.animateFloat(
    initialValue = -5f,
    targetValue = 5f,
    animationSpec = infiniteRepeatable(
      animation = tween(3600, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "hero_float",
  )
  val heroTilt by heroMotion.animateFloat(
    initialValue = -0.7f,
    targetValue = 0.7f,
    animationSpec = infiniteRepeatable(
      animation = tween(5200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "hero_tilt",
  )
  val featured = bikes.filter { it.model.isFeatured }
  val heroBike = featured.firstOrNull() ?: bikes.firstOrNull()
  val trending = bikes.filter { it.model.isTrending }
  val recentlyUpdated = bikes.sortedByDescending { it.model.verifiedAt }.take(6)

  LazyColumn(
    modifier =
      Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(bottom = 30.dp),
    verticalArrangement = Arrangement.spacedBy(22.dp),
  ) {
    // Top Header + AMOLED Hero Banner
    item {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(264.dp)
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_hero_motopedia),
          contentDescription = strings.tagline,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
              translationY = heroFloat
              rotationZ = heroTilt
              scaleX = 1.045f
              scaleY = 1.045f
            },
        )
        Box(
          modifier =
            Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors =
                    listOf(
                      MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                      MaterialTheme.colorScheme.background.copy(alpha = 0.35f),
                      MaterialTheme.colorScheme.background,
                    )
                )
              )
        )

        // Floating motorcycle showcase with real perspective depth.
        heroBike?.let { bike ->
          Box(
            modifier = Modifier
              .align(Alignment.CenterEnd)
              .padding(end = 8.dp, top = 34.dp)
              .size(width = 214.dp, height = 150.dp)
              .graphicsLayer {
                rotationY = -13f + heroTilt * 2f
                rotationX = 3f
                rotationZ = -2.5f
                translationY = heroFloat
                cameraDistance = 20f * density
                shadowElevation = 22f
              },
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(
                  Brush.radialGradient(
                    listOf(
                      MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                      MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                      Color.Transparent,
                    )
                  ),
                  CircleShape,
                )
            )
            BikeImageBox(
              imageUrl = bike.primaryImage?.imageUrl,
              contentDescription = if (language == AppLanguage.BN) bike.model.nameBn else bike.model.name,
              modifier = Modifier.fillMaxSize().padding(5.dp),
            )
          }
        }

        Column(
          modifier =
            Modifier
              .fillMaxSize()
              .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = strings.appTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                  .graphicsLayer { scaleX = titleScale; scaleY = titleScale }
                  .clickable {
                    titlePressed = !titlePressed
                    onAppTitleTap()
                  },
              )
              Text(
                text = strings.tagline,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              Surface(
                modifier =
                  Modifier
                    .testTag("home_language_toggle")
                    .clickable(onClick = onToggleLanguage),
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Translate,
                    contentDescription = strings.languageLabel,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = if (language == AppLanguage.BN) "বাংলা" else "EN",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }

              Spacer(modifier = Modifier.width(6.dp))

              IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier.testTag("home_notifications_button"),
              ) {
                BadgedBox(
                  badge = {
                    if (unreadNotifications > 0) {
                      Badge(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.background) {
                        Text(unreadNotifications.toString())
                      }
                    }
                  }
                ) {
                  Icon(
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = strings.notifications,
                    tint = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              StatPill(
                label = if (language == AppLanguage.BN) "মোট " + formatSimpleNumber(bikes.size, language) + "টি বাইক" else "TOTAL " + bikes.size + " BIKES",
                modifier = Modifier.weight(1f),
              )
              StatPill(
                label = if (language == AppLanguage.BN) "মোট " + formatSimpleNumber(bikes.sumOf { it.variants.size }, language) + "টি ভ্যারিয়েন্ট" else "TOTAL " + bikes.sumOf { it.variants.size } + " VARIANTS",
                modifier = Modifier.weight(1f),
              )
            }

            // Search Shortcut Bar
            Surface(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(54.dp)
                  .testTag("home_search_bar")
                  .clickable(onClick = onOpenSearch),
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.96f),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.Search,
                  contentDescription = strings.searchHint,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = strings.searchHint,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }

    // Rider Quick Tools Grid
    item {
      Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
          text = strings.quickTools,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          QuickToolCard(
            title = strings.budgetFinder,
            icon = Icons.Filled.Calculate,
            onClick = onOpenBudgetFinder,
            modifier = Modifier.weight(1f).testTag("tool_budget_finder"),
          )
          QuickToolCard(
            title = strings.showroomDirectory,
            icon = Icons.Filled.Storefront,
            onClick = onOpenShowrooms,
            modifier = Modifier.weight(1f).testTag("tool_showrooms"),
          )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          QuickToolCard(
            title = strings.maintenanceGuides,
            icon = Icons.Outlined.Build,
            onClick = onOpenGuides,
            modifier = Modifier.weight(1f).testTag("tool_guides"),
          )
          QuickToolCard(
            title = strings.techEncyclopedia,
            icon = Icons.AutoMirrored.Filled.MenuBook,
            onClick = onOpenEncyclopedia,
            modifier = Modifier.weight(1f).testTag("tool_encyclopedia"),
          )
        }
      }
    }

    // Featured in Bangladesh
    if (featured.isNotEmpty()) {
      item {
        SectionHeader(title = strings.featuredBikes)
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(featured, key = { it.model.id }) { bike ->
            MotorcycleCard(
              bike = bike,
              language = language,
              strings = strings,
              isFavorite = favoriteIds.contains(bike.model.id),
              isInCompare = compareIds.contains(bike.model.id),
              onClick = { onOpenModel(bike.model.id) },
              onToggleFavorite = { onToggleFavorite(bike.model.id) },
              onToggleCompare = { onToggleCompare(bike.model.id) },
              modifier = Modifier.width(268.dp),
            )
          }
        }
      }
    }

    // Trending Now
    if (trending.isNotEmpty()) {
      item {
        SectionHeader(title = strings.trendingInBd)
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(trending, key = { "trend_${it.model.id}" }) { bike ->
            CompactTrendingTile(
              bike = bike,
              language = language,
              strings = strings,
              onClick = { onOpenModel(bike.model.id) },
            )
          }
        }
      }
    }

    // Recently Verified
    item {
      SectionHeader(title = strings.recentlyVerified)
      Spacer(modifier = Modifier.height(10.dp))
      Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        recentlyUpdated.forEach { bike ->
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
      }
    }
  }
}

@Composable
private fun StatPill(label: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier.height(42.dp),
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun QuickToolCard(
  title: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val pressScale by animateFloatAsState(
    targetValue = if (pressed) 0.94f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "quick_tool_press",
  )
  val pressTilt by animateFloatAsState(
    targetValue = if (pressed) -4f else 0f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "quick_tool_3d_tilt",
  )
  Card(
    modifier = modifier.animateContentSize().graphicsLayer {
      scaleX = pressScale
      scaleY = pressScale
      rotationX = pressTilt
      cameraDistance = 20f * density
      translationY = if (pressed) 3f else 0f
    }
      .clickable(interactionSource = interactionSource, indication = LocalIndication.current, onClick = onClick),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    border = BorderStroke(
      1.dp,
      Brush.linearGradient(
        listOf(
          MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
          MaterialTheme.colorScheme.outline.copy(alpha = 0.30f),
          MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
        )
      )
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp, pressedElevation = 12.dp),) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(
              Brush.linearGradient(
                listOf(
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.34f),
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                  MaterialTheme.colorScheme.surfaceVariant,
                )
              )
            ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun SectionHeader(title: String) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier = Modifier.width(4.dp).height(24.dp).clip(RoundedCornerShape(50)).background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)))),
    )
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun CompactTrendingTile(
  bike: MotorcycleWithDetails,
  language: AppLanguage,
  strings: AppStrings,
  onClick: () -> Unit,
) {
  val name = if (language == AppLanguage.BN) bike.model.nameBn else bike.model.name
  Card(
    modifier =
      Modifier
        .width(210.dp)
        .clickable(onClick = onClick),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  
    elevation = CardDefaults.cardElevation(defaultElevation = 5.dp, pressedElevation = 9.dp),) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      StatusBadge(status = bike.model.availabilityStatus, strings = strings)
      Text(
        text = name,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = formatBdt(bike.startingPriceBdt, language),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
      )
      Text(
        text =
          if (bike.model.cc == 0) "EV • ${bike.model.category}"
          else "${bike.model.cc ?: "—"} cc • ${bike.model.category}",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
