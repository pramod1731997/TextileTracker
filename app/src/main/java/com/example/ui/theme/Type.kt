package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * One native Android-friendly typeface rather than competing display,
 * geometric and monospace fonts. Respects Android's font scale.
 */
val DisplayFontFamily: FontFamily = FontFamily.SansSerif
val BodyFontFamily: FontFamily = FontFamily.SansSerif
val MonoFontFamily: FontFamily = FontFamily.SansSerif

@Immutable
data class LoomFlowTypography(
    val displayLarge: TextStyle = TextStyle(fontFamily=DisplayFontFamily,fontWeight=FontWeight.Bold,fontSize=32.sp,lineHeight=39.sp),
    val displayMedium: TextStyle = TextStyle(fontFamily=DisplayFontFamily,fontWeight=FontWeight.Bold,fontSize=28.sp,lineHeight=35.sp),
    val displaySmall: TextStyle = TextStyle(fontFamily=DisplayFontFamily,fontWeight=FontWeight.SemiBold,fontSize=26.sp,lineHeight=33.sp),
    val headlineLarge: TextStyle = TextStyle(fontFamily=DisplayFontFamily,fontWeight=FontWeight.SemiBold,fontSize=24.sp,lineHeight=31.sp),
    val headlineMedium: TextStyle = TextStyle(fontFamily=DisplayFontFamily,fontWeight=FontWeight.SemiBold,fontSize=22.sp,lineHeight=29.sp),
    val headlineSmall: TextStyle = TextStyle(fontFamily=DisplayFontFamily,fontWeight=FontWeight.SemiBold,fontSize=20.sp,lineHeight=27.sp),
    val titleLarge: TextStyle = TextStyle(fontFamily=DisplayFontFamily,fontWeight=FontWeight.SemiBold,fontSize=20.sp,lineHeight=26.sp),
    val titleMedium: TextStyle = TextStyle(fontFamily=DisplayFontFamily,fontWeight=FontWeight.SemiBold,fontSize=17.sp,lineHeight=23.sp),
    val titleSmall: TextStyle = TextStyle(fontFamily=DisplayFontFamily,fontWeight=FontWeight.Medium,fontSize=15.sp,lineHeight=21.sp),
    val bodyLarge: TextStyle = TextStyle(fontFamily=BodyFontFamily,fontWeight=FontWeight.Normal,fontSize=16.sp,lineHeight=24.sp),
    val bodyMedium: TextStyle = TextStyle(fontFamily=BodyFontFamily,fontWeight=FontWeight.Normal,fontSize=14.sp,lineHeight=21.sp),
    val bodySmall: TextStyle = TextStyle(fontFamily=BodyFontFamily,fontWeight=FontWeight.Normal,fontSize=13.sp,lineHeight=19.sp),
    val labelLarge: TextStyle = TextStyle(fontFamily=BodyFontFamily,fontWeight=FontWeight.SemiBold,fontSize=14.sp,lineHeight=20.sp),
    val labelMedium: TextStyle = TextStyle(fontFamily=BodyFontFamily,fontWeight=FontWeight.Medium,fontSize=13.sp,lineHeight=19.sp),
    val labelSmall: TextStyle = TextStyle(fontFamily=BodyFontFamily,fontWeight=FontWeight.Medium,fontSize=12.sp,lineHeight=17.sp)
)
val DefaultLoomFlowTypography = LoomFlowTypography()
