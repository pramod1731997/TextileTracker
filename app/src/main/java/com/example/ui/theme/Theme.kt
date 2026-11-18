package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Immutable
data class LoomFlowColors(
    val isDark: Boolean,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val success: Color,
    val warning: Color,
    val info: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroAccent: Color,
    val heroOnDark: Color
)

@Immutable
data class LoomFlowShapes(
    val extraSmall: Shape = RoundedCornerShape(8.dp),
    val small: Shape = RoundedCornerShape(12.dp),
    val medium: Shape = RoundedCornerShape(18.dp),
    val large: Shape = RoundedCornerShape(22.dp),
    val extraLarge: Shape = RoundedCornerShape(28.dp)
)

private val LightLoomFlowColors = LoomFlowColors(
    isDark = false,
    primary = LoomLightPrimary,
    onPrimary = LoomLightOnPrimary,
    primaryContainer = LoomLightPrimaryContainer,
    onPrimaryContainer = LoomLightOnPrimaryContainer,
    secondary = LoomLightSecondary,
    onSecondary = LoomLightOnSecondary,
    secondaryContainer = LoomLightSecondaryContainer,
    onSecondaryContainer = LoomLightOnSecondaryContainer,
    tertiary = LoomLightTertiary,
    onTertiary = LoomLightOnTertiary,
    tertiaryContainer = LoomLightTertiaryContainer,
    onTertiaryContainer = LoomLightOnTertiaryContainer,
    background = LoomLightBackground,
    onBackground = LoomLightOnBackground,
    surface = LoomLightSurface,
    surfaceElevated = LoomLightSurfaceElevated,
    onSurface = LoomLightOnSurface,
    surfaceVariant = LoomLightSurfaceVariant,
    onSurfaceVariant = LoomLightOnSurfaceVariant,
    outline = LoomLightOutline,
    outlineVariant = LoomLightOutlineVariant,
    error = LoomLightError,
    onError = LoomLightOnError,
    errorContainer = LoomLightErrorContainer,
    onErrorContainer = LoomLightOnErrorContainer,
    success = LoomLightSuccess,
    warning = LoomLightWarning,
    info = LoomLightInfo,
    heroStart = LoomHeroStartLight,
    heroEnd = LoomHeroEndLight,
    heroAccent = LoomHeroAccent,
    heroOnDark = LoomHeroOnDark
)

private val DarkLoomFlowColors = LoomFlowColors(
    isDark = true,
    primary = LoomDarkPrimary,
    onPrimary = LoomDarkOnPrimary,
    primaryContainer = LoomDarkPrimaryContainer,
    onPrimaryContainer = LoomDarkOnPrimaryContainer,
    secondary = LoomDarkSecondary,
    onSecondary = LoomDarkOnSecondary,
    secondaryContainer = LoomDarkSecondaryContainer,
    onSecondaryContainer = LoomDarkOnSecondaryContainer,
    tertiary = LoomDarkTertiary,
    onTertiary = LoomDarkOnTertiary,
    tertiaryContainer = LoomDarkTertiaryContainer,
    onTertiaryContainer = LoomDarkOnTertiaryContainer,
    background = LoomDarkBackground,
    onBackground = LoomDarkOnBackground,
    surface = LoomDarkSurface,
    surfaceElevated = LoomDarkSurfaceElevated,
    onSurface = LoomDarkOnSurface,
    surfaceVariant = LoomDarkSurfaceVariant,
    onSurfaceVariant = LoomDarkOnSurfaceVariant,
    outline = LoomDarkOutline,
    outlineVariant = LoomDarkOutlineVariant,
    error = LoomDarkError,
    onError = LoomDarkOnError,
    errorContainer = LoomDarkErrorContainer,
    onErrorContainer = LoomDarkOnErrorContainer,
    success = LoomDarkSuccess,
    warning = LoomDarkWarning,
    info = LoomDarkInfo,
    heroStart = LoomHeroStartDark,
    heroEnd = LoomHeroEndDark,
    heroAccent = LoomHeroAccent,
    heroOnDark = LoomHeroOnDark
)

val DefaultLoomFlowShapes = LoomFlowShapes()

val LocalLoomFlowColors = staticCompositionLocalOf { LightLoomFlowColors }
val LocalLoomFlowTypography = staticCompositionLocalOf { DefaultLoomFlowTypography }
val LocalLoomFlowShapes = staticCompositionLocalOf { DefaultLoomFlowShapes }

object LoomFlowTheme {
    val colors: LoomFlowColors
        @Composable
        @ReadOnlyComposable
        get() = LocalLoomFlowColors.current

    val typography: LoomFlowTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalLoomFlowTypography.current

    val shapes: LoomFlowShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalLoomFlowShapes.current
}

private fun LoomFlowColors.toBridgedColorScheme() = if (isDark) {
    darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        outline = outline,
        outlineVariant = outlineVariant,
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer
    )
} else {
    lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        outline = outline,
        outlineVariant = outlineVariant,
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer
    )
}

private fun LoomFlowTypography.toBridgedTypography() = Typography(
    displayLarge = displayLarge,
    displayMedium = displayMedium,
    displaySmall = displaySmall,
    headlineLarge = headlineLarge,
    headlineMedium = headlineMedium,
    headlineSmall = headlineSmall,
    titleLarge = titleLarge,
    titleMedium = titleMedium,
    titleSmall = titleSmall,
    bodyLarge = bodyLarge,
    bodyMedium = bodyMedium,
    bodySmall = bodySmall,
    labelLarge = labelLarge,
    labelMedium = labelMedium,
    labelSmall = labelSmall
)

private val BridgedShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LoomFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkLoomFlowColors else LightLoomFlowColors
    val typography = DefaultLoomFlowTypography
    val shapes = DefaultLoomFlowShapes

    CompositionLocalProvider(
        LocalLoomFlowColors provides colors,
        LocalLoomFlowTypography provides typography,
        LocalLoomFlowShapes provides shapes
    ) {
        // Bridge custom tokens into root widget defaults so inputs/dialogs never revert to Material purple
        MaterialTheme(
            colorScheme = colors.toBridgedColorScheme(),
            typography = typography.toBridgedTypography(),
            shapes = BridgedShapes,
            content = content
        )
    }
}
