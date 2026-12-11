package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AppLanguage

private val DisplayFontFamily = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
val SpaceGroteskFontFamily = DisplayFontFamily
private val SectionFontFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
private val BodyFontFamily = FontFamily(Font(R.font.sora, FontWeight.Normal))
val JetBrainsMonoFontFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))

val HindSiliguriFontFamily = FontFamily(
  Font(R.font.hind_siliguri_regular, FontWeight.Normal),
  Font(R.font.hind_siliguri_medium, FontWeight.Medium),
  Font(R.font.hind_siliguri_semibold, FontWeight.SemiBold),
  Font(R.font.hind_siliguri_bold, FontWeight.Bold),
)

fun buildMotopediaTypography(language: AppLanguage): Typography {
  val isBn = language == AppLanguage.BN
  val display = if (isBn) HindSiliguriFontFamily else DisplayFontFamily
  val section = if (isBn) HindSiliguriFontFamily else SectionFontFamily
  val body = if (isBn) HindSiliguriFontFamily else BodyFontFamily

  return Typography(
    displayLarge = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 41.sp, letterSpacing = (-0.7).sp),
    displayMedium = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 37.sp, letterSpacing = (-0.5).sp),
    displaySmall = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 27.sp, lineHeight = 34.sp, letterSpacing = (-0.35).sp),
    headlineLarge = TextStyle(fontFamily = section, fontWeight = FontWeight.Bold, fontSize = 25.sp, lineHeight = 32.sp, letterSpacing = (-0.25).sp),
    headlineMedium = TextStyle(fontFamily = section, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 29.sp),
    headlineSmall = TextStyle(fontFamily = section, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 26.sp),
    titleLarge = TextStyle(fontFamily = section, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontFamily = section, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 21.sp),
    titleSmall = TextStyle(fontFamily = section, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
    bodyLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.15.sp),
    labelSmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 14.sp),
  )
}
