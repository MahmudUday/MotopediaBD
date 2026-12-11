package com.example.ui.components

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Ink = Color(0xFF090B0D)
private val SoftWhite = Color(0xFFE9ECEE)
private val Muted = Color(0xFF858D93)
private val Accent = Color(0xFFB9DCE0)

@Composable
fun MotopediaSplashScreen(onFinished: () -> Unit) {
  LaunchedEffect(Unit) {
    delay(1550)
    onFinished()
  }
  Box(Modifier.fillMaxSize().background(Ink), contentAlignment = Alignment.Center) {
    Canvas(Modifier.fillMaxSize()) {
      val line = Color(0xFF252B30)
      drawLine(line.copy(alpha = .55f), Offset(0f, size.height * .23f), Offset(size.width, size.height * .23f), 1.dp.toPx())
      drawLine(line.copy(alpha = .35f), Offset(0f, size.height * .78f), Offset(size.width, size.height * .78f), 1.dp.toPx())
      drawCircle(Color(0xFF152126).copy(alpha = .45f), size.minDimension * .34f, Offset(size.width / 2f, size.height * .43f))
    }
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.fillMaxSize().padding(horizontal = 30.dp),
    ) {
      Canvas(Modifier.size(width = 230.dp, height = 112.dp)) {
        val w = size.width
        val h = size.height
        val left = Offset(w * .22f, h * .69f)
        val right = Offset(w * .78f, h * .69f)
        val radius = h * .245f
        val stroke = 2.6.dp.toPx()
        val frame = Accent
        val detail = SoftWhite.copy(alpha = .86f)
        drawCircle(Muted, radius, left, style = Stroke(width = stroke))
        drawCircle(Muted, radius, right, style = Stroke(width = stroke))
        drawCircle(Muted.copy(alpha = .45f), radius * .72f, left, style = Stroke(width = 1.dp.toPx()))
        drawCircle(Muted.copy(alpha = .45f), radius * .72f, right, style = Stroke(width = 1.dp.toPx()))
        val swing = Offset(w * .43f, h * .40f)
        val crank = Offset(w * .49f, h * .69f)
        val head = Offset(w * .68f, h * .34f)
        val seat = Offset(w * .36f, h * .31f)
        val tankTop = Offset(w * .56f, h * .30f)
        val tankBottom = Offset(w * .61f, h * .49f)
        drawLine(frame, left, swing, stroke, StrokeCap.Round)
        drawLine(frame, swing, crank, stroke, StrokeCap.Round)
        drawLine(frame, crank, left, stroke, StrokeCap.Round)
        drawLine(frame, crank, tankBottom, stroke, StrokeCap.Round)
        drawLine(frame, tankBottom, head, stroke, StrokeCap.Round)
        drawLine(frame, head, right, stroke, StrokeCap.Round)
        drawLine(detail, seat, Offset(w * .47f, h * .31f), 4.dp.toPx(), StrokeCap.Round)
        drawLine(detail, Offset(w * .51f, h * .30f), tankTop, 3.dp.toPx(), StrokeCap.Round)
        drawLine(frame, tankTop, tankBottom, stroke, StrokeCap.Round)
        drawLine(frame, head, Offset(w * .73f, h * .20f), stroke, StrokeCap.Round)
        drawLine(detail, Offset(w * .70f, h * .20f), Offset(w * .79f, h * .20f), stroke, StrokeCap.Round)
        drawLine(Muted, Offset(w * .27f, h * .49f), Offset(w * .37f, h * .43f), 2.dp.toPx(), StrokeCap.Round)
        drawLine(Muted, Offset(w * .37f, h * .43f), Offset(w * .44f, h * .43f), 2.dp.toPx(), StrokeCap.Round)
      }
      Spacer(Modifier.height(34.dp))
      Text("MOTOPEDIA", color = SoftWhite, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 29.sp, letterSpacing = 4.2.sp, textAlign = TextAlign.Center)
      Spacer(Modifier.height(9.dp))
      Text("BANGLADESH  •  MOTORCYCLE GUIDE", color = Muted, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 9.sp, letterSpacing = 1.65.sp, textAlign = TextAlign.Center)
      Spacer(Modifier.height(42.dp))
      Text("Know your ride.", color = Accent, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 13.sp, letterSpacing = .45.sp)
    }
  }
}
