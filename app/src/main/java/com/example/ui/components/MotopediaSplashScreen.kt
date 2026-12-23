package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppLanguage
import com.example.data.local.AppThemeMode
import kotlinx.coroutines.delay

@Composable
fun MotopediaSplashScreen(
  language: AppLanguage,
  themeMode: AppThemeMode,
  onFinished: () -> Unit,
) {
  val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
  val dark = when (themeMode) {
    AppThemeMode.SYSTEM -> systemDark
    AppThemeMode.DARK -> true
    AppThemeMode.LIGHT -> false
  }
  val background = if (dark) Color(0xFF050608) else Color(0xFFF6F7F9)
  val foreground = if (dark) Color(0xFFF5F6F8) else Color(0xFF17191D)
  val muted = if (dark) Color(0xFF9299A3) else Color(0xFF68717D)
  val accent = Color(0xFFE53935)
  val transition = rememberInfiniteTransition(label = "motopedia_intro")
  val pulse by transition.animateFloat(
    initialValue = 0.94f,
    targetValue = 1.035f,
    animationSpec = infiniteRepeatable(tween(1350, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "logo_pulse",
  )
  val reveal by animateFloatAsState(
    targetValue = 1f,
    animationSpec = tween(720, easing = FastOutSlowInEasing),
    label = "intro_reveal",
  )

  LaunchedEffect(Unit) {
    delay(2050)
    onFinished()
  }

  Box(
    modifier = Modifier.fillMaxSize().background(
      Brush.verticalGradient(
        listOf(
          background,
          if (dark) Color(0xFF101216) else Color(0xFFFFFFFF),
          background,
        )
      )
    ),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(Modifier.fillMaxSize()) {
      val grid = if (dark) Color.White.copy(alpha = 0.045f) else Color.Black.copy(alpha = 0.045f)
      val gap = 42.dp.toPx()
      var x = 0f
      while (x < size.width) {
        drawLine(grid, Offset(x, 0f), Offset(x, size.height), 0.6.dp.toPx())
        x += gap
      }
      var y = 0f
      while (y < size.height) {
        drawLine(grid, Offset(0f, y), Offset(size.width, y), 0.6.dp.toPx())
        y += gap
      }
      drawCircle(accent.copy(alpha = if (dark) 0.075f else 0.055f), size.minDimension * 0.34f, Offset(size.width * .5f, size.height * .43f))
      drawLine(
        Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(alpha = .65f), Color.Transparent)),
        Offset(size.width * .12f, size.height * .69f),
        Offset(size.width * .88f, size.height * .69f),
        1.2.dp.toPx(),
      )
    }

    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Canvas(Modifier.size(width = 250.dp, height = 132.dp)) {
        val w = size.width
        val h = size.height
        val rear = Offset(w * .20f, h * .72f)
        val front = Offset(w * .80f, h * .72f)
        val wheelRadius = h * .205f
        val stroke = 3.2.dp.toPx()
        val body = accent
        val detail = foreground.copy(alpha = .92f)
        val soft = muted.copy(alpha = .72f)

        // Motorcycle wheels, hubs and brake discs.
        listOf(rear, front).forEach { wheel ->
          drawCircle(body, wheelRadius, wheel, style = Stroke(width = stroke))
          drawCircle(soft.copy(alpha = .65f), wheelRadius * .72f, wheel, style = Stroke(width = 1.2.dp.toPx()))
          drawCircle(detail, wheelRadius * .18f, wheel)
          drawCircle(soft, wheelRadius * .34f, wheel, style = Stroke(width = 1.dp.toPx()))
        }

        // Rear swingarm, frame and compact engine block.
        val engine = Offset(w * .51f, h * .62f)
        drawLine(detail, rear, engine, stroke, StrokeCap.Round)
        drawLine(body, engine, Offset(w * .63f, h * .51f), stroke, StrokeCap.Round)
        drawLine(body, Offset(w * .37f, h * .40f), engine, stroke, StrokeCap.Round)
        drawCircle(soft, h * .105f, engine, style = Stroke(width = 2.dp.toPx()))
        drawLine(soft, Offset(w * .45f, h * .62f), Offset(w * .58f, h * .62f), 2.dp.toPx(), StrokeCap.Round)

        // Sport seat, rear cowl and fuel tank silhouette.
        drawLine(detail, Offset(w * .29f, h * .36f), Offset(w * .47f, h * .36f), 5.dp.toPx(), StrokeCap.Round)
        drawLine(body, Offset(w * .29f, h * .36f), Offset(w * .20f, h * .46f), stroke, StrokeCap.Round)
        drawLine(body, Offset(w * .20f, h * .46f), Offset(w * .34f, h * .49f), stroke, StrokeCap.Round)
        drawLine(body, Offset(w * .43f, h * .35f), Offset(w * .58f, h * .31f), stroke, StrokeCap.Round)
        drawLine(body, Offset(w * .58f, h * .31f), Offset(w * .67f, h * .43f), stroke, StrokeCap.Round)
        drawLine(body, Offset(w * .67f, h * .43f), Offset(w * .63f, h * .53f), stroke, StrokeCap.Round)
        drawLine(body, Offset(w * .63f, h * .53f), Offset(w * .49f, h * .53f), stroke, StrokeCap.Round)
        drawLine(body, Offset(w * .49f, h * .53f), Offset(w * .43f, h * .35f), stroke, StrokeCap.Round)

        // Front fairing, fork, fender, handlebar and headlamp.
        drawLine(body, Offset(w * .66f, h * .42f), Offset(w * .75f, h * .43f), 5.dp.toPx(), StrokeCap.Round)
        drawLine(body, Offset(w * .75f, h * .43f), Offset(w * .80f, h * .72f), stroke, StrokeCap.Round)
        drawLine(soft, Offset(w * .73f, h * .43f), Offset(w * .78f, h * .70f), 1.5.dp.toPx(), StrokeCap.Round)
        drawLine(detail, Offset(w * .70f, h * .29f), Offset(w * .82f, h * .28f), stroke, StrokeCap.Round)
        drawLine(body, Offset(w * .74f, h * .29f), Offset(w * .71f, h * .39f), stroke, StrokeCap.Round)
        drawLine(detail, Offset(w * .74f, h * .39f), Offset(w * .80f, h * .39f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(soft, Offset(w * .72f, h * .66f), Offset(w * .88f, h * .66f), 2.dp.toPx(), StrokeCap.Round)

        // Rear shock and exhaust give it a clear motorbike profile.
        drawLine(soft, Offset(w * .36f, h * .48f), Offset(w * .44f, h * .65f), 2.dp.toPx(), StrokeCap.Round)
        drawLine(detail, Offset(w * .35f, h * .68f), Offset(w * .57f, h * .72f), 4.dp.toPx(), StrokeCap.Round)
        drawLine(soft, Offset(w * .57f, h * .72f), Offset(w * .62f, h * .69f), 2.dp.toPx(), StrokeCap.Round)
      }
      Spacer(Modifier.height(26.dp))
      Text(
        "MOTOPEDIA",
        color = foreground,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 31.sp,
        letterSpacing = 4.5.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.graphicsLayerCompat(reveal, pulse),
      )
      Spacer(Modifier.height(8.dp))
      Text(
        if (language == AppLanguage.BN) "বাংলাদেশের মোটরসাইকেল জগৎ" else "BANGLADESH MOTORCYCLE ENCYCLOPEDIA",
        color = muted,
        fontWeight = FontWeight.SemiBold,
        fontSize = 9.sp,
        letterSpacing = 1.5.sp,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(24.dp))
      Text(
        if (language == AppLanguage.BN) "বাইকের তথ্য, তুলনা ও আপডেট—এক জায়গায়।" else "Explore. Compare. Ride smarter.",
        color = accent,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        letterSpacing = .25.sp,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(38.dp))
      Canvas(Modifier.size(width = 76.dp, height = 3.dp)) {
        drawRoundRect(
          color = muted.copy(alpha = .22f),
          style = Stroke(width = size.height),
        )
        drawRoundRect(
          color = accent.copy(alpha = reveal),
          size = androidx.compose.ui.geometry.Size(size.width * reveal, size.height),
        )
      }
    }
  }
}

private fun Modifier.graphicsLayerCompat(reveal: Float, pulse: Float): Modifier =
  this.then(
    Modifier.graphicsLayer {
      alpha = reveal
      scaleX = pulse
      scaleY = pulse
      translationY = (1f - reveal) * 14.dp.toPx()
    }
  )
