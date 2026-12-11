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
        val x = -150.dp.toPx() + travel * progress
        val cy = size.height * 0.72f
        fun p(dx: Float, dy: Float) = Offset(x + dx.dp.toPx(), cy + dy.dp.toPx())
        val white = Color(0xFFF2F4F6)
        val silver = Color(0xFFB8C1C8)
        val dark = Color(0xFF343D44)
        val accent = Color(0xFF58D7E8)
        val rear = p(25f, 0f)
        val front = p(143f, 0f)

        drawLine(accent.copy(alpha = 0.22f), p(-25f, -4f), p(-8f, -4f), 2.dp.toPx(), StrokeCap.Round)
        drawLine(white.copy(alpha = 0.12f), p(-44f, -11f), p(-30f, -11f), 1.5.dp.toPx(), StrokeCap.Round)

        drawCircle(dark, wheelRadius + 2.dp.toPx(), rear)
        drawCircle(dark, wheelRadius + 2.dp.toPx(), front)
        drawCircle(silver, wheelRadius, rear, style = Stroke(2.dp.toPx()))
        drawCircle(silver, wheelRadius, front, style = Stroke(2.dp.toPx()))
        drawCircle(white, 3.dp.toPx(), rear)
        drawCircle(white, 3.dp.toPx(), front)

        drawLine(silver, rear, p(65f, -8f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(dark, p(34f, -22f), p(29f, -4f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(silver, p(43f, -29f), p(57f, -7f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(silver, p(57f, -7f), p(91f, -7f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(silver, p(91f, -7f), p(119f, -30f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(white, p(119f, -30f), front, 3.dp.toPx(), StrokeCap.Round)

        val seat = Path().apply {
          moveTo(p(39f, -32f).x, p(39f, -32f).y)
          lineTo(p(65f, -37f).x, p(65f, -37f).y)
          lineTo(p(84f, -31f).x, p(84f, -31f).y)
          lineTo(p(78f, -25f).x, p(78f, -25f).y)
          lineTo(p(48f, -25f).x, p(48f, -25f).y)
          close()
        }
        drawPath(seat, dark)
        drawLine(white, p(42f, -37f), p(68f, -39f), 3.dp.toPx(), StrokeCap.Round)

        val tank = Path().apply {
          moveTo(p(70f, -37f).x, p(70f, -37f).y)
          quadraticTo(p(82f, -52f).x, p(82f, -52f).y, p(103f, -43f).x, p(103f, -43f).y)
          lineTo(p(119f, -32f).x, p(119f, -32f).y)
          lineTo(p(111f, -19f).x, p(111f, -19f).y)
          lineTo(p(83f, -20f).x, p(83f, -20f).y)
          lineTo(p(70f, -28f).x, p(70f, -28f).y)
          close()
        }
        drawPath(tank, white)
        val tankShade = Path().apply {
          moveTo(p(84f, -43f).x, p(84f, -43f).y)
          quadraticTo(p(99f, -48f).x, p(99f, -48f).y, p(112f, -34f).x, p(112f, -34f).y)
          lineTo(p(96f, -30f).x, p(96f, -30f).y)
          close()
        }
        drawPath(tankShade, silver)
        drawLine(dark, p(76f, -25f), p(107f, -23f), 2.dp.toPx(), StrokeCap.Round)

        drawRoundRect(dark, p(76f, -13f), Size(30.dp.toPx(), 19.dp.toPx()), CornerRadius(5.dp.toPx()))
        drawRoundRect(silver, p(83f, -10f), Size(17.dp.toPx(), 12.dp.toPx()), CornerRadius(3.dp.toPx()))
        drawLine(white, p(45f, 1f), p(107f, 8f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(silver, p(55f, 9f), p(78f, 9f), 2.dp.toPx(), StrokeCap.Round)

        drawLine(white, p(119f, -30f), p(132f, -5f), 4.dp.toPx(), StrokeCap.Round)
        drawLine(silver, p(125f, -31f), p(139f, -5f), 2.dp.toPx(), StrokeCap.Round)
        drawLine(white, p(119f, -30f), p(116f, -49f), 3.dp.toPx(), StrokeCap.Round)
        drawLine(silver, p(116f, -49f), p(136f, -51f), 2.dp.toPx(), StrokeCap.Round)
        drawLine(silver, p(120f, -45f), p(112f, -64f), 1.8.dp.toPx(), StrokeCap.Round)
        drawLine(silver, p(112f, -64f), p(105f, -67f), 1.8.dp.toPx(), StrokeCap.Round)
        drawCircle(white, 4.dp.toPx(), p(126f, -33f))
        drawLine(accent, p(128f, -17f), p(137f, -13f), 2.dp.toPx(), StrokeCap.Round)
        drawLine(dark, p(130f, -2f), p(154f, -2f), 2.dp.toPx(), StrokeCap.Round)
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
