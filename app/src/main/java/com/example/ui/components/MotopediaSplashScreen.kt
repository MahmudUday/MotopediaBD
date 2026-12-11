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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SoraFontFamily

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
          fontFamily = SoraFontFamily,
          color = Color(0xFFF4F6F8),
          fontSize = 27.sp,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = 2.2.sp,
        )
        Spacer(Modifier.width(7.dp))
        Text(
          text = "BD",
          fontFamily = SoraFontFamily,
          color = Color(0xFF58D7E8),
          fontSize = 27.sp,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = 1.5.sp,
        )
      }
      Spacer(Modifier.height(8.dp))
      Text(
        text = "YOUR RIDE. YOUR GUIDE.",
        fontFamily = SoraFontFamily,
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
        val centerY = size.height * 0.68f
        fun point(dx: Float, dy: Float) = Offset(x + dx.dp.toPx(), centerY + dy.dp.toPx())
        val metal = Color(0xFFE9F0F4)
        val accent = Color(0xFF58D7E8)
        val darkMetal = Color(0xFF89939C)
        val rear = point(22f, 0f)
        val front = point(94f, 0f)
        val seatFront = point(48f, -31f)
        val seatRear = point(30f, -31f)
        val steering = point(77f, -29f)
        val engine = point(59f, -9f)

        // Soft motion trail
        drawLine(accent.copy(alpha = 0.18f), point(-25f, -5f), point(-7f, -5f), 2.dp.toPx(), StrokeCap.Round)
        drawLine(accent.copy(alpha = 0.10f), point(-45f, -5f), point(-32f, -5f), 2.dp.toPx(), StrokeCap.Round)

        // Wheels and hubs
        drawCircle(metal, wheelRadius, rear, style = Stroke(width = 3.dp.toPx()))
        drawCircle(metal, wheelRadius, front, style = Stroke(width = 3.dp.toPx()))
        drawCircle(accent, 2.5.dp.toPx(), rear)
        drawCircle(accent, 2.5.dp.toPx(), front)

        // Rear swingarm, chassis and front fork
        drawLine(darkMetal, rear, point(48f, -5f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(metal, rear, seatRear, 3.dp.toPx(), StrokeCap.Round)
        drawLine(metal, seatRear, engine, 3.dp.toPx(), StrokeCap.Round)
        drawLine(accent, engine, point(72f, -7f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(metal, point(72f, -7f), steering, 3.dp.toPx(), StrokeCap.Round)
        drawLine(metal, steering, front, 3.dp.toPx(), StrokeCap.Round)
        drawLine(darkMetal, point(39f, -25f), point(31f, -5f), 2.dp.toPx(), StrokeCap.Round)

        // Seat
        drawLine(metal, seatRear, seatFront, 4.dp.toPx(), StrokeCap.Round)
        drawLine(darkMetal, point(27f, -34f), point(50f, -34f), 2.dp.toPx(), StrokeCap.Round)

        // Fuel tank — unmistakable motorcycle silhouette
        val tank = Path().apply {
          moveTo(point(49f, -32f).x, point(49f, -32f).y)
          quadraticTo(point(56f, -44f).x, point(56f, -44f).y, point(69f, -37f).x, point(69f, -37f).y)
          lineTo(point(80f, -29f).x, point(80f, -29f).y)
          lineTo(point(74f, -19f).x, point(74f, -19f).y)
          lineTo(point(57f, -19f).x, point(57f, -19f).y)
          close()
        }
        drawPath(tank, accent)

        // Engine block, exhaust and rear suspension
        drawRoundRect(
          color = darkMetal,
          topLeft = Offset(engine.x - 8.dp.toPx(), engine.y - 2.dp.toPx()),
          size = Size(19.dp.toPx(), 15.dp.toPx()),
          cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()),
        )
        drawLine(metal, point(45f, -2f), point(77f, 5f), 2.5.dp.toPx(), StrokeCap.Round)
        drawLine(accent, point(35f, -27f), point(28f, -7f), 2.dp.toPx(), StrokeCap.Round)

        // Handlebar, headlight and front mudguard
        drawLine(metal, steering, point(83f, -39f), 2.5.dp.toPx(), StrokeCap.Round)
        drawLine(metal, point(83f, -39f), point(91f, -38f), 2.5.dp.toPx(), StrokeCap.Round)
        drawCircle(accent, 4.dp.toPx(), point(87f, -25f))
        drawLine(darkMetal, point(84f, -9f), point(104f, -9f), 2.dp.toPx(), StrokeCap.Round)
      }
      Spacer(Modifier.height(6.dp))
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
        fontFamily = SoraFontFamily,
        color = Color(0xFF89939C),
        fontSize = 9.sp,
        letterSpacing = 2.2.sp,
      )
    }
  }
}
