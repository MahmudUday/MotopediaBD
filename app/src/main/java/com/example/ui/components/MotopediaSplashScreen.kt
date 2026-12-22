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
        val left = Offset(w * .20f, h * .70f)
        val right = Offset(w * .80f, h * .70f)
        val radius = h * .235f
        val stroke = 3.dp.toPx()
        val frame = accent
        val detail = foreground.copy(alpha = .88f)
        drawCircle(frame.copy(alpha = .95f), radius, left, style = Stroke(width = stroke))
        drawCircle(frame.copy(alpha = .95f), radius, right, style = Stroke(width = stroke))
        drawCircle(muted.copy(alpha = .5f), radius * .68f, left, style = Stroke(width = 1.dp.toPx()))
        drawCircle(muted.copy(alpha = .5f), radius * .68f, right, style = Stroke(width = 1.dp.toPx()))
        val crank = Offset(w * .49f, h * .70f)
        val seat = Offset(w * .34f, h * .34f)
        val tankTop = Offset(w * .57f, h * .32f)
        val tankBottom = Offset(w * .62f, h * .52f)
        val head = Offset(w * .70f, h * .38f)
        drawLine(frame, left, seat, stroke, StrokeCap.Round)
        drawLine(frame, seat, crank, stroke, StrokeCap.Round)
        drawLine(frame, crank, left, stroke, StrokeCap.Round)
        drawLine(frame, crank, tankBottom, stroke, StrokeCap.Round)
        drawLine(frame, tankBottom, head, stroke, StrokeCap.Round)
        drawLine(frame, head, right, stroke, StrokeCap.Round)
        drawLine(detail, seat, Offset(w * .46f, h * .34f), 4.dp.toPx(), StrokeCap.Round)
        drawLine(frame, tankTop, tankBottom, stroke, StrokeCap.Round)
        drawLine(frame, tankTop, Offset(w * .52f, h * .36f), stroke, StrokeCap.Round)
        drawLine(frame, head, Offset(w * .75f, h * .20f), stroke, StrokeCap.Round)
        drawLine(detail, Offset(w * .72f, h * .20f), Offset(w * .82f, h * .20f), stroke, StrokeCap.Round)
        drawLine(muted, Offset(w * .25f, h * .50f), Offset(w * .35f, h * .44f), 2.dp.toPx(), StrokeCap.Round)
        drawLine(muted, Offset(w * .35f, h * .44f), Offset(w * .44f, h * .44f), 2.dp.toPx(), StrokeCap.Round)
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
