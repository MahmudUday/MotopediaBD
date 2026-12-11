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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun MotopediaSplashScreen(onFinished: () -> Unit) {
  val progress = remember { Animatable(0f) }

  LaunchedEffect(Unit) {
    progress.animateTo(1f, tween(2800, easing = FastOutSlowInEasing))
    kotlinx.coroutines.delay(180)
    onFinished()
  }

  Box(
    modifier = Modifier.fillMaxSize().background(
      Brush.verticalGradient(listOf(Color(0xFF111923), Color(0xFF05080C), Color(0xFF000000)))
    ),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
    ) {
      Text(
        text = buildAnnotatedString {
          withStyle(SpanStyle(color = Color(0xFFF5F7F8), fontWeight = FontWeight.ExtraBold)) { append("Motopedia") }
          withStyle(SpanStyle(color = Color(0xFF63E8F2), fontWeight = FontWeight.ExtraBold)) { append("BD") }
        },
        fontFamily = SpaceGroteskFontFamily,
        fontSize = 29.sp,
        letterSpacing = .2.sp,
      )
      Spacer(Modifier.height(7.dp))
      Text(
        "YOUR RIDE. YOUR GUIDE.",
        fontFamily = SpaceGroteskFontFamily,
        color = Color(0xFF9AA6AD),
        fontSize = 10.sp,
        letterSpacing = 2.8.sp,
      )
      Spacer(Modifier.height(30.dp))
      Box(Modifier.size(280.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
          val c = Offset(size.width * .5f, size.height * .5f)
          val r = size.minDimension * .43f
          drawCircle(Color(0xFF14232C), r * 1.16f, c)
          drawCircle(Color(0xFF243743).copy(alpha = .7f), r * 1.08f, c, style = Stroke(2.dp.toPx()))
          drawCircle(Color(0xFF05090D), r, c)
          drawArc(
            Color.White.copy(alpha = .10f), 135f, 270f, false,
            Offset(c.x-r, c.y-r), Size(r*2, r*2),
            style = Stroke(width = 13.dp.toPx(), cap = StrokeCap.Round)
          )
          drawArc(
            Brush.sweepGradient(listOf(Color(0xFF1C7280), Color(0xFF63E8F2), Color(0xFFB6FBFF))),
            135f, 270f * progress.value, false,
            Offset(c.x-r, c.y-r), Size(r*2, r*2),
            style = Stroke(width = 13.dp.toPx(), cap = StrokeCap.Round)
          )
          for (i in 0..20) {
            val a = Math.toRadians(135.0 + i * 13.5)
            val outer = r * .84f
            val inner = if (i % 5 == 0) r * .70f else r * .76f
            val p1 = Offset(c.x + cos(a).toFloat()*inner, c.y + sin(a).toFloat()*inner)
            val p2 = Offset(c.x + cos(a).toFloat()*outer, c.y + sin(a).toFloat()*outer)
            drawLine(
              Color(0xFFB7D6DC).copy(alpha = if (i % 5 == 0) .95f else .48f),
              p1, p2, if (i % 5 == 0) 2.2.dp.toPx() else 1.dp.toPx(), StrokeCap.Round
            )
          }
          val needleAngle = Math.toRadians(135.0 + 270.0 * progress.value)
          val needleEnd = Offset(c.x + cos(needleAngle).toFloat()*r*.66f, c.y + sin(needleAngle).toFloat()*r*.66f)
          drawLine(Color(0xFF5DE4F0).copy(alpha = .22f), c + Offset(0f, 3.dp.toPx()), needleEnd + Offset(0f, 3.dp.toPx()), 8.dp.toPx(), StrokeCap.Round)
          drawLine(Color(0xFFE8FCFF), c, needleEnd, 4.dp.toPx(), StrokeCap.Round)
          drawCircle(Color(0xFF5DE4F0), 8.dp.toPx(), c)
          drawCircle(Color(0xFF14252D), 3.dp.toPx(), c)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            progress.value.times(100).roundToInt().toString(),
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFF4FDFF),
            fontSize = 42.sp,
          )
          Text(
            "KM/H",
            fontFamily = SpaceGroteskFontFamily,
            color = Color(0xFF63E8F2),
            fontSize = 10.sp,
            letterSpacing = 3.sp,
          )
        }
      }
      Spacer(Modifier.height(24.dp))
      Text(
        if (progress.value >= 1f) "READY TO RIDE" else "ENGINE STARTING",
        fontFamily = SpaceGroteskFontFamily,
        color = Color(0xFF84949D),
        fontSize = 9.sp,
        letterSpacing = 2.2.sp,
        textAlign = TextAlign.Center,
      )
    }
  }
}
