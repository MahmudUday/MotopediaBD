package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MotopediaSplashScreen(onFinished: () -> Unit) {
  val rideProgress = remember { Animatable(0f) }

  LaunchedEffect(Unit) {
    rideProgress.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 2200, easing = LinearEasing),
    )
    onFinished()
  }

  val rideProgressValue = rideProgress.value

  Box(
    modifier = Modifier.fillMaxSize().background(Color(0xFF050607)),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 30.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = "MOTOPEDIA",
          color = Color(0xFFF4F6F8),
          fontSize = 27.sp,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = 2.2.sp,
        )
        Spacer(Modifier.width(7.dp))
        Text(
          text = "BD",
          color = Color(0xFF58D7E8),
          fontSize = 27.sp,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = 1.5.sp,
        )
      }
      Spacer(Modifier.height(8.dp))
      Text(
        text = "YOUR RIDE. YOUR GUIDE.",
        color = Color(0xFF89939C),
        fontSize = 10.sp,
        letterSpacing = 3.sp,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(42.dp))

      Canvas(modifier = Modifier.fillMaxWidth().height(112.dp)) {
        val wheelRadius = 12.dp.toPx()
        val travelWidth = size.width + 220.dp.toPx()
        val x = -110.dp.toPx() + travelWidth * rideProgressValue
        val centerY = size.height * 0.62f
        fun point(dx: Float, dy: Float) = Offset(x + dx.dp.toPx(), centerY + dy.dp.toPx())
        val white = Color(0xFFE9F0F4)
        val accent = Color(0xFF58D7E8)
        val rear = point(20f, 0f)
        val front = point(82f, 0f)
        val seat = point(39f, -25f)
        val crank = point(49f, -1f)
        val steering = point(68f, -24f)

        drawLine(accent.copy(alpha = 0.18f), point(-28f, -4f), point(-7f, -4f), 2.dp.toPx())
        drawLine(accent.copy(alpha = 0.10f), point(-48f, -4f), point(-34f, -4f), 2.dp.toPx())

        drawCircle(white, wheelRadius, rear, style = Stroke(width = 3.dp.toPx()))
        drawCircle(white, wheelRadius, front, style = Stroke(width = 3.dp.toPx()))
        drawCircle(accent, 2.dp.toPx(), rear)
        drawCircle(accent, 2.dp.toPx(), front)

        drawLine(white, rear, seat, 3.dp.toPx())
        drawLine(white, seat, crank, 3.dp.toPx())
        drawLine(accent, crank, rear, 3.dp.toPx())
        drawLine(white, crank, steering, 3.dp.toPx())
        drawLine(white, steering, front, 3.dp.toPx())
        drawLine(accent, seat, steering, 3.dp.toPx())
        drawLine(white, point(35f, -28f), point(49f, -28f), 3.dp.toPx())
        drawLine(white, steering, point(74f, -34f), 2.5.dp.toPx())
        drawLine(white, point(74f, -34f), point(80f, -33f), 2.5.dp.toPx())
        drawLine(white, point(63f, -22f), point(68f, -8f), 2.dp.toPx())
        drawLine(accent, point(43f, -1f), point(55f, -1f), 3.dp.toPx())
        drawCircle(accent.copy(alpha = 0.9f), 3.dp.toPx(), point(49f, -1f))
      }

      Spacer(Modifier.height(24.dp))
      Canvas(modifier = Modifier.fillMaxWidth(0.58f).height(2.dp)) {
        drawLine(
          color = Color(0xFF26343A),
          start = Offset.Zero,
          end = Offset(size.width, 0f),
          strokeWidth = size.height,
        )
        drawLine(
          color = Color(0xFF58D7E8),
          start = Offset.Zero,
          end = Offset(size.width * rideProgressValue, 0f),
          strokeWidth = size.height,
        )
      }
      Spacer(Modifier.height(16.dp))
      Text(
        text = "GETTING THINGS READY",
        color = Color(0xFF89939C),
        fontSize = 9.sp,
        letterSpacing = 2.2.sp,
      )
    }
  }
}
