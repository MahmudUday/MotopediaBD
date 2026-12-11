package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun MotopediaSplashScreen(onFinished: () -> Unit) {
  val progress = remember { Animatable(0f) }
  val reveal = remember { Animatable(0f) }

  LaunchedEffect(Unit) {
    reveal.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
    progress.animateTo(1f, tween(1900, easing = FastOutSlowInEasing))
    onFinished()
  }

  Box(
    modifier = Modifier.fillMaxSize().background(Color(0xFF050708)),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(Modifier.fillMaxSize()) {
      val center = Offset(size.width * 0.5f, size.height * 0.37f)
      val radius = size.minDimension * 0.31f
      drawCircle(Color.White.copy(alpha = 0.035f), radius, center, style = Stroke(width = 1.dp.toPx()))
      drawArc(
        color = Color(0xFF5BD8E8).copy(alpha = 0.12f),
        startAngle = 210f,
        sweepAngle = 120f,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
      )
      drawCircle(Color(0xFF5BD8E8).copy(alpha = 0.07f), radius * 0.62f, center, style = Stroke(width = 1.dp.toPx()))
    }

    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Text(
        text = "MOTOPEDIA",
        fontFamily = SpaceGroteskFontFamily,
        color = Color(0xFFF5F7F8),
        fontSize = 30.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 2.2.sp,
      )
      Text(
        text = "BD",
        fontFamily = SpaceGroteskFontFamily,
        color = Color(0xFF5BD8E8),
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 5.sp,
      )
      Spacer(Modifier.height(12.dp))
      Text(
        text = "YOUR RIDE. YOUR GUIDE.",
        fontFamily = SpaceGroteskFontFamily,
        color = Color(0xFF9AA6AD),
        fontSize = 10.sp,
        letterSpacing = 2.8.sp,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(54.dp))
      Canvas(Modifier.fillMaxWidth().height(4.dp)) {
        val track = Color.White.copy(alpha = 0.10f)
        drawLine(track, Offset.Zero, Offset(size.width, 0f), size.height, StrokeCap.Round)
        drawLine(Color(0xFF5BD8E8), Offset.Zero, Offset(size.width * progress.value, 0f), size.height, StrokeCap.Round)
      }
      Spacer(Modifier.height(14.dp))
      Text(
        text = "GETTING THINGS READY",
        fontFamily = SpaceGroteskFontFamily,
        color = Color(0xFF7F8C94),
        fontSize = 9.sp,
        letterSpacing = 2.1.sp,
      )
    }
  }
}
