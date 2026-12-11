package com.example.ui.components

import androidx.compose.animation.core.Animatable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun MotopediaSplashScreen(onFinished: () -> Unit) {
  val rideProgress = remember { Animatable(0f) }

  LaunchedEffect(Unit) {
    rideProgress.animateTo(1f, animationSpec = tween(durationMillis = 2400, easing = LinearEasing))
    onFinished()
  }

  val progress = rideProgress.value
  Box(Modifier.fillMaxSize().background(Color(0xFF050607)), contentAlignment = Alignment.Center) {
    Column(
      Modifier.fillMaxWidth().padding(horizontal = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text("MOTOPEDIA", fontFamily = SpaceGroteskFontFamily, color = Color(0xFFF4F6F8), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp)
        Spacer(Modifier.width(7.dp))
        Text("BD", fontFamily = SpaceGroteskFontFamily, color = Color(0xFF58D7E8), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
      }
      Spacer(Modifier.height(8.dp))
      Text("YOUR RIDE. YOUR GUIDE.", fontFamily = SpaceGroteskFontFamily, color = Color(0xFF89939C), fontSize = 10.sp, letterSpacing = 2.6.sp, textAlign = TextAlign.Center)
      Spacer(Modifier.height(32.dp))

      Canvas(Modifier.fillMaxWidth().height(148.dp)) {
        val wheelRadius = 17.dp.toPx()
        val travel = size.width + 190.dp.toPx()
        val x = -160.dp.toPx() + travel * progress
        val cy = size.height * 0.72f
        fun p(dx: Float, dy: Float) = Offset(x + dx.dp.toPx(), cy + dy.dp.toPx())
        val white = Color(0xFFF4F6F8)
        val silver = Color(0xFFB8C1C8)
        val graphite = Color(0xFF303941)
        val accent = Color(0xFF58D7E8)
        val rear = p(28f, 0f)
        val front = p(142f, 0f)

        // Sports-bike wheels and hubs
        listOf(rear, front).forEach { wheel ->
          drawCircle(Color(0xFF101519), wheelRadius + 2.dp.toPx(), wheel)
          drawCircle(silver, wheelRadius, wheel, style = Stroke(2.2.dp.toPx()))
          drawCircle(white, 3.2.dp.toPx(), wheel)
          drawLine(silver.copy(alpha = 0.55f), Offset(wheel.x - 10.dp.toPx(), wheel.y), Offset(wheel.x + 10.dp.toPx(), wheel.y), 1.dp.toPx())
          drawLine(silver.copy(alpha = 0.55f), Offset(wheel.x, wheel.y - 10.dp.toPx()), Offset(wheel.x, wheel.y + 10.dp.toPx()), 1.dp.toPx())
        }

        // Rear swingarm, frame, engine and exhaust
        drawLine(silver, rear, p(76f, -10f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(graphite, p(58f, -27f), p(92f, -12f), 4.dp.toPx(), StrokeCap.Round)
        drawLine(silver, p(92f, -12f), p(126f, -30f), 3.dp.toPx(), StrokeCap.Round)
        drawRoundRect(graphite, p(75f, -16f), Size(28.dp.toPx(), 19.dp.toPx()), CornerRadius(5.dp.toPx()))
        drawRoundRect(silver, p(81f, -13f), Size(15.dp.toPx(), 12.dp.toPx()), CornerRadius(3.dp.toPx()))
        drawLine(silver, p(54f, -5f), p(102f, 5f), 2.5.dp.toPx(), StrokeCap.Round)

        // Sharp tail and low racing seat
        val tail = Path().apply {
          moveTo(p(38f, -30f).x, p(38f, -30f).y)
          lineTo(p(49f, -43f).x, p(49f, -43f).y)
          lineTo(p(69f, -40f).x, p(69f, -40f).y)
          lineTo(p(83f, -31f).x, p(83f, -31f).y)
          lineTo(p(71f, -26f).x, p(71f, -26f).y)
          lineTo(p(48f, -26f).x, p(48f, -26f).y)
          close()
        }
        drawPath(tail, white)
        drawLine(graphite, p(48f, -29f), p(78f, -29f), 3.dp.toPx(), StrokeCap.Round)

        // Angular fuel tank and full sports fairing
        val tank = Path().apply {
          moveTo(p(69f, -37f).x, p(69f, -37f).y)
          lineTo(p(84f, -48f).x, p(84f, -48f).y)
          lineTo(p(105f, -43f).x, p(105f, -43f).y)
          lineTo(p(119f, -31f).x, p(119f, -31f).y)
          lineTo(p(107f, -22f).x, p(107f, -22f).y)
          lineTo(p(82f, -22f).x, p(82f, -22f).y)
          lineTo(p(68f, -29f).x, p(68f, -29f).y)
          close()
        }
        drawPath(tank, white)
        val fairing = Path().apply {
          moveTo(p(105f, -40f).x, p(105f, -40f).y)
          lineTo(p(124f, -36f).x, p(124f, -36f).y)
          lineTo(p(139f, -19f).x, p(139f, -19f).y)
          lineTo(p(132f, -7f).x, p(132f, -7f).y)
          lineTo(p(116f, -12f).x, p(116f, -12f).y)
          lineTo(p(105f, -23f).x, p(105f, -23f).y)
          lineTo(p(113f, -31f).x, p(113f, -31f).y)
          close()
        }
        drawPath(fairing, silver)
        drawLine(accent, p(119f, -22f), p(135f, -16f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(graphite, p(114f, -34f), p(126f, -46f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(white, p(126f, -46f), p(136f, -44f), 2.dp.toPx(), StrokeCap.Round)

        // Front fork, handlebar and racing mirrors
        drawLine(white, p(129f, -8f), front, 4.dp.toPx(), StrokeCap.Round)
        drawLine(silver, p(134f, -9f), p(139f, -35f), 2.dp.toPx(), StrokeCap.Round)
        drawLine(silver, p(128f, -38f), p(140f, -39f), 2.dp.toPx(), StrokeCap.Round)
        drawCircle(accent, 3.dp.toPx(), p(139f, -17f))
      }
      Spacer(Modifier.height(3.dp))
      Canvas(Modifier.fillMaxWidth(0.58f).height(2.dp)) {
        drawLine(Color(0xFF26343A), Offset.Zero, Offset(size.width, 0f), size.height)
        drawLine(Color(0xFF58D7E8), Offset.Zero, Offset(size.width * progress, 0f), size.height)
      }
      Spacer(Modifier.height(14.dp))
      Text("GETTING THINGS READY", fontFamily = SpaceGroteskFontFamily, color = Color(0xFF89939C), fontSize = 9.sp, letterSpacing = 2.sp)
    }
  }
}
