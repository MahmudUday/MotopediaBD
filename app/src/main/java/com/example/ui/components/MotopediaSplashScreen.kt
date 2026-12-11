package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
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
    progress.animateTo(1f, tween(3200, easing = FastOutSlowInEasing))
    kotlinx.coroutines.delay(220)
    onFinished()
  }

  Box(
    modifier = Modifier.fillMaxSize().background(
      Brush.verticalGradient(
        0f to Color(0xFF111B25),
        .48f to Color(0xFF070D13),
        1f to Color(0xFF020406),
      )
    ),
    contentAlignment = Alignment.Center,
  ) {
    // Static ambient lighting gives depth without expensive blur effects.
    Canvas(Modifier.fillMaxSize()) {
      val c = Offset(size.width * .5f, size.height * .43f)
      drawCircle(
        brush = Brush.radialGradient(
          listOf(Color(0xFF164B5A).copy(alpha = .24f), Color.Transparent),
          center = c,
          radius = size.minDimension * .62f,
        ),
        radius = size.minDimension * .62f,
        center = c,
      )
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
    ) {
      Text(
        text = buildAnnotatedString {
          withStyle(SpanStyle(color = Color(0xFFF5F8FA), fontWeight = FontWeight.ExtraBold)) { append("Motopedia") }
          withStyle(SpanStyle(color = Color(0xFF66EAF4), fontWeight = FontWeight.ExtraBold)) { append("BD") }
        },
        fontFamily = SpaceGroteskFontFamily,
        fontSize = 30.sp,
        letterSpacing = .1.sp,
      )
      Spacer(Modifier.height(8.dp))
      Text(
        "YOUR RIDE. YOUR GUIDE.",
        fontFamily = SpaceGroteskFontFamily,
        color = Color(0xFF9BAEB8),
        fontSize = 10.sp,
        letterSpacing = 3.2.sp,
      )
      Spacer(Modifier.height(34.dp))

      Box(Modifier.size(304.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
          val c = Offset(size.width * .5f, size.height * .5f)
          val r = size.minDimension * .405f
          val ringTopLeft = Offset(c.x - r, c.y - r)
          val ringSize = Size(r * 2f, r * 2f)

          // Deep floating shadow and machined outer bezel.
          drawCircle(Color.Black.copy(alpha = .72f), r * 1.20f, c + Offset(0f, 8.dp.toPx()))
          drawCircle(
            brush = Brush.linearGradient(
              listOf(Color(0xFF536875), Color(0xFF172630), Color(0xFF8296A0), Color(0xFF17232C))
            ),
            radius = r * 1.16f,
            center = c,
          )
          drawCircle(Color(0xFF0A1118), r * 1.105f, c)
          drawCircle(
            brush = Brush.radialGradient(
              listOf(Color(0xFF1C2D39), Color(0xFF0B1219), Color(0xFF05090E)),
              center = Offset(c.x - r * .30f, c.y - r * .42f),
              radius = r * 1.55f,
            ),
            radius = r * 1.075f,
            center = c,
          )
          drawCircle(
            Color(0xFF9DB4BF).copy(alpha = .22f),
            r * 1.045f,
            c,
            style = Stroke(width = 1.dp.toPx()),
          )
          drawCircle(
            Color(0xFF020609),
            r * .94f,
            c,
          )

          // Precision outer scale and brushed-metal inner rim.
          drawArc(
            Brush.sweepGradient(
              listOf(Color(0xFF203744), Color(0xFFB4D0D8), Color(0xFF263D49), Color(0xFF0D1A22))
            ),
            135f, 270f, false, ringTopLeft, ringSize,
            style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round),
          )
          drawArc(
            Color(0xFF070D12),
            135f, 270f, false,
            Offset(c.x - r * .955f, c.y - r * .955f),
            Size(r * 1.91f, r * 1.91f),
            style = Stroke(width = 3.dp.toPx()),
          )
          drawArc(
            Color.White.copy(alpha = .12f),
            135f, 270f, false,
            Offset(c.x - r * .91f, c.y - r * .91f),
            Size(r * 1.82f, r * 1.82f),
            style = Stroke(width = 1.dp.toPx()),
          )

          // 31 precision dial marks, with major 10 km/h divisions.
          for (i in 0..30) {
            val angle = Math.toRadians(135.0 + i * 9.0)
            val major = i % 5 == 0
            val outer = r * .91f
            val inner = if (major) r * .77f else r * .83f
            val p1 = Offset(c.x + cos(angle).toFloat() * inner, c.y + sin(angle).toFloat() * inner)
            val p2 = Offset(c.x + cos(angle).toFloat() * outer, c.y + sin(angle).toFloat() * outer)
            drawLine(
              if (major) Color(0xFFD8F2F5) else Color(0xFF8FAAB5).copy(alpha = .62f),
              p1, p2,
              if (major) 2.4.dp.toPx() else 1.15.dp.toPx(),
              StrokeCap.Round,
            )
          }

          // Illuminated speed sweep.
          drawArc(
            Color(0xFF6CECF5).copy(alpha = .12f),
            135f, 270f, false,
            Offset(c.x - r * .72f, c.y - r * .72f),
            Size(r * 1.44f, r * 1.44f),
            style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
          )
          drawArc(
            Brush.sweepGradient(
              listOf(Color(0xFF176D7D), Color(0xFF48D5E3), Color(0xFFB7FBFF))
            ),
            135f, 270f * progress.value, false,
            Offset(c.x - r * .72f, c.y - r * .72f),
            Size(r * 1.44f, r * 1.44f),
            style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
          )

          // Needle with a dark drop layer and metallic center pin.
          val needleAngle = Math.toRadians(135.0 + 270.0 * progress.value)
          val tip = Offset(
            c.x + cos(needleAngle).toFloat() * r * .69f,
            c.y + sin(needleAngle).toFloat() * r * .69f,
          )
          val tail = Offset(
            c.x - cos(needleAngle).toFloat() * r * .15f,
            c.y - sin(needleAngle).toFloat() * r * .15f,
          )
          drawLine(Color.Black.copy(alpha = .7f), c + Offset(0f, 3.dp.toPx()), tip + Offset(0f, 3.dp.toPx()), 9.dp.toPx(), StrokeCap.Round)
          drawLine(Color(0xFF143D4A), tail, tip, 7.dp.toPx(), StrokeCap.Round)
          drawLine(
            Brush.linearGradient(listOf(Color(0xFFE9FFFF), Color(0xFF66EAF4), Color(0xFFB5F8FC))),
            tail, tip, 3.6.dp.toPx(), StrokeCap.Round,
          )
          drawCircle(
            brush = Brush.linearGradient(listOf(Color(0xFFE6F8FA), Color(0xFF2B8290), Color(0xFF10212A))),
            radius = 10.dp.toPx(),
            center = c,
          )
          drawCircle(Color(0xFF071016), 4.dp.toPx(), c)
          drawCircle(Color(0xFFBDFBFF), 1.7.dp.toPx(), c)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            progress.value.times(100).roundToInt().toString(),
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFF4FDFF),
            fontSize = 48.sp,
            letterSpacing = (-1.5).sp,
          )
          Text(
            "KM/H",
            fontFamily = SpaceGroteskFontFamily,
            color = Color(0xFF70EAF2),
            fontSize = 10.sp,
            letterSpacing = 3.4.sp,
          )
        }
      }

      Spacer(Modifier.height(16.dp))
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 38.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("0", color = Color(0xFF8298A3), fontSize = 10.sp, fontFamily = SpaceGroteskFontFamily)
        Text("100", color = Color(0xFF8298A3), fontSize = 10.sp, fontFamily = SpaceGroteskFontFamily)
      }
      Spacer(Modifier.height(20.dp))
      Text(
        if (progress.value >= 1f) "READY TO RIDE" else "ENGINE STARTING",
        fontFamily = SpaceGroteskFontFamily,
        color = Color(0xFF9DB3BD),
        fontSize = 9.sp,
        letterSpacing = 2.6.sp,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(12.dp))
      Box(
        Modifier.fillMaxWidth(.38f).height(2.dp)
          .background(Color(0xFF1A2C35))
      ) {
        Box(
          Modifier.fillMaxWidth(progress.value.coerceIn(0f, 1f)).height(2.dp)
            .background(Brush.horizontalGradient(listOf(Color(0xFF1C7785), Color(0xFF8AF5FB))))
        )
      }
    }
  }
}
