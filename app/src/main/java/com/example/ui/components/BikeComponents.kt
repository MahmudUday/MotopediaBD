package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.util.Log
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.local.MotorcycleWithDetails
import com.example.data.local.PriceHistoryEntity
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.formatBdt
import com.example.ui.i18n.formatSimpleNumber
import com.example.ui.i18n.localizedStatus
import com.example.ui.theme.AlertRose
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.UpcomingAmber
import com.example.ui.theme.VerifiedEmerald

@Composable
fun BikeImageBox(
  imageUrl: String?,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val safeHttpsUrl = imageUrl?.takeIf { it.startsWith("https://") }

  Box(
    modifier =
      modifier
        .background(MaterialTheme.colorScheme.surfaceVariant)
        .clip(RoundedCornerShape(14.dp)),
    contentAlignment = Alignment.Center,
  ) {
    if (safeHttpsUrl != null) {
      AsyncImage(
        model =
          ImageRequest.Builder(context)
            .data(safeHttpsUrl)
            .crossfade(true)
            .listener(
              onError = { _, result ->
                Log.w("MotopediaImage", "Image request failed for $safeHttpsUrl", result.throwable)
              }
            )
            .build(),
        contentDescription = contentDescription,
        placeholder = painterResource(id = R.drawable.img_bike_placeholder),
        error = painterResource(id = R.drawable.img_bike_placeholder),
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Image(
        painter = painterResource(id = R.drawable.img_bike_placeholder),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

@Composable
fun StatusBadge(
  status: String,
  strings: AppStrings,
  modifier: Modifier = Modifier,
) {
  val (dotColor, bgColor) =
    when (status) {
      "current" -> VerifiedEmerald to Color(0xFF0E241C)
      "upcoming" -> UpcomingAmber to Color(0xFF261E0A)
      "grey_market" -> MaterialTheme.colorScheme.primary to Color(0xFF0D202B)
      "discontinued" -> AlertRose to Color(0xFF281214)
      else -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceVariant
    }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = bgColor,
    border = BorderStroke(0.5.dp, dotColor.copy(alpha = 0.4f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(dotColor)
      )
      Text(
        text = localizedStatus(status, strings),
        style = MaterialTheme.typography.labelMedium,
        color = dotColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun MotorcycleCard(
  bike: MotorcycleWithDetails,
  language: AppLanguage,
  strings: AppStrings,
  isFavorite: Boolean,
  isInCompare: Boolean,
  onClick: () -> Unit,
  onToggleFavorite: () -> Unit,
  onToggleCompare: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val displayName = if (language == AppLanguage.BN) bike.model.nameBn else bike.model.name
  val brandName =
    if (language == AppLanguage.BN) bike.brand?.nameBn ?: "" else bike.brand?.name ?: ""
  val ccText =
    when (val cc = bike.model.cc) {
      null -> strings.unavailable
      0 -> "EV"
      else -> "${formatSimpleNumber(cc, language)} cc"
    }

  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val pressScale by animateFloatAsState(
    targetValue = if (pressed) 0.975f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "bike_card_press",
  )
  val pressTilt by animateFloatAsState(
    targetValue = if (pressed) -2.2f else 0f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "bike_card_depth",
  )

  Card(
    modifier =
      modifier
        .fillMaxWidth()
        .animateContentSize()
        .graphicsLayer {
          scaleX = pressScale
          scaleY = pressScale
          rotationX = pressTilt
          cameraDistance = 18f * density
          translationY = if (pressed) 3f else 0f
        }
        .testTag("bike_card_${bike.model.slug}")
        .clickable(interactionSource = interactionSource, indication = LocalIndication.current, onClick = onClick),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f)),
    border = BorderStroke(
      1.dp,
      Brush.linearGradient(
        listOf(
          MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
          MaterialTheme.colorScheme.outline.copy(alpha = 0.42f),
          MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
        )
      )
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 7.dp, pressedElevation = 13.dp),) {
    Column(modifier = Modifier.padding(12.dp)) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(196.dp)
            .clip(RoundedCornerShape(14.dp))
      ) {
        BikeImageBox(
          imageUrl = bike.primaryImage?.imageUrl,
          contentDescription = displayName,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.10f), Color.Transparent, Color.Black.copy(alpha = 0.22f)))
          ),
        )
        StatusBadge(
          status = bike.model.availabilityStatus,
          strings = strings,
          modifier =
            Modifier
              .align(Alignment.TopStart)
              .padding(8.dp),
        )
        Surface(
          modifier =
            Modifier
              .align(Alignment.TopEnd)
              .padding(8.dp),
          shape = RoundedCornerShape(8.dp),
          color = Color.Black.copy(alpha = 0.72f),
        ) {
          Text(
            text = ccText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      bike.primaryImage?.let { image ->
        if (image.isDisplayable) {
          Text(
            text = "Image: ${image.creditName ?: image.sourceName} · ${image.contentLicense ?: "License details"}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .fillMaxWidth()
              .clickable { openSafeHttpsUrl(context, image.sourceUrl) },
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "$brandName • ${bike.model.category}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (bike.model.verificationStatus == "verified") {
          Icon(
            imageVector = Icons.Filled.Verified,
            contentDescription = strings.verifiedDate,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(2.dp))

      Text(
        text = displayName,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = formatBdt(bike.startingPriceBdt, language),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = if (bike.startingPriceBdt != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (bike.variants.size > 1) {
            Text(
              text =
                if (language == AppLanguage.BN) "${bike.variants.size}টি ভ্যারিয়েন্ট"
                else "${bike.variants.size} variants",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onToggleCompare,
            modifier = Modifier.testTag("compare_btn_${bike.model.slug}"),
          ) {
            Icon(
              imageVector =
                if (isInCompare) Icons.AutoMirrored.Filled.CompareArrows
                else Icons.AutoMirrored.Outlined.CompareArrows,
              contentDescription = strings.addToCompare,
              tint = if (isInCompare) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.testTag("favorite_btn_${bike.model.slug}"),
          ) {
            Icon(
              imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
              contentDescription = strings.favorites,
              tint = if (isFavorite) AlertRose else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
fun SpecRow(
  label: String,
  value: String?,
  unavailableLabel: String,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.weight(0.45f),
      )
      Spacer(modifier = Modifier.width(12.dp))
      val displayValue = value?.takeIf { it.isNotBlank() }
      val isNumericValue = displayValue?.firstOrNull()?.isDigit() == true
      Text(
        text = displayValue ?: unavailableLabel,
        style = MaterialTheme.typography.bodyMedium.copy(
          fontWeight = FontWeight.Medium,
          fontFamily = if (isNumericValue) JetBrainsMonoFontFamily else MaterialTheme.typography.bodyMedium.fontFamily,
        ),
        color = if (displayValue == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(0.55f),
      )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), thickness = 0.6.dp)
  }
}

@Composable
fun PriceHistoryChart(
  entries: List<PriceHistoryEntity>,
  language: AppLanguage,
  modifier: Modifier = Modifier,
) {
  if (entries.isEmpty()) return
  val sorted = entries.sortedBy { it.recordedAt }
  val prices = sorted.map { it.priceBdt.toFloat() }
  val minPrice = (prices.minOrNull() ?: 0f) * 0.95f
  val maxPrice = (prices.maxOrNull() ?: 1f) * 1.03f
  val range = (maxPrice - minPrice).coerceAtLeast(1f)
  val chartOutline = MaterialTheme.colorScheme.outline
  val chartPrimary = MaterialTheme.colorScheme.primary
  val chartOnSurface = MaterialTheme.colorScheme.onSurface

  Column(modifier = modifier.fillMaxWidth()) {
    Canvas(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(140.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .padding(16.dp)
    ) {
      val stepX = if (sorted.size > 1) size.width / (sorted.size - 1) else size.width
      val points =
        sorted.mapIndexed { idx, entry ->
          val x = if (sorted.size == 1) size.width / 2f else idx * stepX
          val yNorm = (entry.priceBdt - minPrice) / range
          val y = size.height - (yNorm * size.height)
          Offset(x, y)
        }

      // Subtle grid lines
      for (i in 0..2) {
        val gy = size.height * i / 2f
        drawLine(
          color = chartOutline,
          start = Offset(0f, gy),
          end = Offset(size.width, gy),
          strokeWidth = 1f,
        )
      }

      if (points.size > 1) {
        val linePath =
          Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
          }
        val fillPath =
          Path().apply {
            addPath(linePath)
            lineTo(points.last().x, size.height)
            lineTo(points.first().x, size.height)
            close()
          }
        drawPath(
          path = fillPath,
          brush =
            Brush.verticalGradient(
              colors = listOf(chartPrimary.copy(alpha = 0.25f), Color.Transparent)
            ),
        )
        drawPath(
          path = linePath,
          color = chartPrimary,
          style = Stroke(width = 4f, cap = StrokeCap.Round),
        )
      }

      points.forEach { pt ->
        drawCircle(color = chartOnSurface, radius = 7f, center = pt)
        drawCircle(color = chartPrimary, radius = 4f, center = pt)
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    sorted.reversed().forEach { entry ->
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = entry.recordedAt.take(10),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (!entry.changeReason.isNullOrBlank()) {
            Text(
              text = entry.changeReason,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Text(
          text = formatBdt(entry.priceBdt, language),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

fun openSafeHttpsUrl(context: Context, rawUrl: String?) {
  if (rawUrl.isNullOrBlank()) return
  val trimmed = rawUrl.trim()
  if (!trimmed.startsWith("https://")) return
  val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed))
  runCatching { context.startActivity(intent) }
}
